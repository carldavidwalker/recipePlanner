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
        Meta("${list.size} meals", Modifier.padding(horizontal = 20.dp, vertical = 4.dp))
        LazyColumn(Modifier.weight(1f), contentPadding = PaddingValues(bottom = 16.dp)) {
            items(list, key = { it.id }) { r ->
                ListRow(
                    title = r.name,
                    meta = metaLine(vm, r),
                    onClick = { onOpen(r.id) },
                    leading = { MealTile(r.name, r.id) },
                ) {
                    if (r.id in vm.favourites) Icon(Icons.Rounded.Favorite, "Favourite", tint = MaterialTheme.colorScheme.primary)
                }
            }
        }
    }
}
