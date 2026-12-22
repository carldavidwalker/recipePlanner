package com.dinnersorted.app.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.dinnersorted.app.data.AppViewModel
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import com.dinnersorted.app.data.mediumDay
import java.time.LocalDate
import com.dinnersorted.app.data.Recipe
import com.dinnersorted.app.data.CUISINES
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.ui.Alignment
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

private val FILTERS = listOf(
    "Favourites", "Quick", "Reheats well", "Family dinner", "Veggie (no meat)",
    "Has veggie alternative", "Meat, no alternative", "Salmon", "My meals",
)

private fun matches(r: Recipe, f: String, favs: Set<String>) = when (f) {
    "Favourites" -> r.id in favs
    "Quick" -> "q" in r.tags
    "Reheats well" -> "r" in r.tags
    "Family dinner" -> "f" in r.tags
    "Veggie (no meat)" -> !r.hasMeat
    "Has veggie alternative" -> r.hasMeat && r.vegAlt != null
    "Meat, no alternative" -> r.hasMeat && r.vegAlt == null
    "Salmon" -> r.salmon
    "My meals" -> r.own
    else -> true
}

/** Browse/search all meals. In pick mode (pickDay set) tapping a meal puts it on that day. */
@Composable
fun RecipesScreen(
    vm: AppViewModel,
    pickDay: String?,
    onOpen: (String) -> Unit,
    onNewOwn: () -> Unit,
    onBack: () -> Unit,
    focusSearch: Boolean = false,
) {
    var query by rememberSaveable { mutableStateOf("") }
    val searchFocus = remember { FocusRequester() }
    LaunchedEffect(focusSearch) { if (focusSearch) searchFocus.requestFocus() }
    var active by remember { mutableStateOf(setOf<String>()) }
    val q = query.trim().lowercase()
    val list = vm.all.filter { r ->
        active.all { matches(r, it, vm.favourites) } &&
            (q.isEmpty() || r.name.lowercase().contains(q) || r.ingredients.any { it.name.lowercase().contains(q) })
    }.sortedBy { it.name }

    Page(
        if (pickDay == null) "Recipes" else "Pick for " + (runCatching { mediumDay(LocalDate.parse(pickDay)) }.getOrDefault(pickDay)),
        onBack = if (pickDay == null) null else onBack,
        actions = { PillButton("+ My meal", onNewOwn) },
    ) {
        AppTextField(
            query, { query = it }, "Search meals or ingredients",
            Modifier.padding(horizontal = 20.dp), leading = Icons.Rounded.Search,
            fieldModifier = Modifier.focusRequester(searchFocus),
        )
        LazyRow(
            contentPadding = PaddingValues(horizontal = 20.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            items(FILTERS) { f ->
                FilterPill(f, f in active) { active = if (f in active) active - f else active + f }
            }
        }
        Row(
            Modifier.fillMaxWidth().padding(start = 20.dp, end = 20.dp, bottom = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Meta("${list.size} meals", Modifier.weight(1f))
            FilterPill("A–Z", !vm.groupByCuisine) { vm.chooseGroupByCuisine(false) }
            FilterPill("By cuisine", vm.groupByCuisine) { vm.chooseGroupByCuisine(true) }
        }
        val row: @Composable (Recipe) -> Unit = { r ->
            ListRow(
                title = r.name,
                meta = metaLine(vm, r),
                onClick = { onOpen(r.id) },
                leading = { MealTile(r.name, r.id) },
            ) {
                if (r.id in vm.favourites) Icon(Icons.Rounded.Favorite, "Favourite", tint = MaterialTheme.colorScheme.primary)
            }
        }
        LazyColumn(Modifier.weight(1f), contentPadding = PaddingValues(bottom = 16.dp)) {
            if (!vm.groupByCuisine) {
                items(list, key = { it.id }) { row(it) }
            } else {
                // Searching or filtering opens every group with a match and hides the empty ones.
                val narrowed = q.isNotEmpty() || active.isNotEmpty()
                val groups = (listOf("" to "My meals") + CUISINES).map { (code, label) ->
                    Triple(code, label, list.filter { if (code.isEmpty()) it.own || it.cuisine.isEmpty() else !it.own && it.cuisine == code })
                }.filter { it.third.isNotEmpty() }
                groups.forEach { (code, label, meals) ->
                    val open = narrowed || code in vm.openCuisines
                    item(key = "cuisine-$code") {
                        CuisineBar(label, meals, open, enabled = !narrowed) { vm.toggleCuisine(code) }
                    }
                    if (open) items(meals, key = { it.id }) { row(it) }
                }
            }
        }
    }
}

/** A cuisine heading on the Recipes page: tap to open or close it. Closed, it shows a taste of what's inside. */
@Composable
private fun CuisineBar(label: String, meals: List<Recipe>, open: Boolean, enabled: Boolean, onToggle: () -> Unit) {
    val cs = MaterialTheme.colorScheme
    Column(
        Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 6.dp)
            .clip(RoundedCornerShape(14.dp)).background(cs.surfaceVariant)
            .clickable(enabled = enabled, onClick = onToggle)
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(label, fontSize = 20.sp, fontWeight = FontWeight.Bold, letterSpacing = (-0.3).sp)
                Meta(if (meals.size == 1) "1 meal" else "${meals.size} meals")
            }
            if (enabled) Chevron(open, label)
        }
        if (!open) Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            meals.take(6).forEach { MealTile(it.name, it.id, 36.dp) }
        }
    }
}
