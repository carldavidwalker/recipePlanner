package com.dinnersorted.app.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.material3.MaterialTheme
import androidx.compose.ui.Alignment
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Card
import androidx.compose.material3.FilterChip
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.dinnersorted.app.data.AppViewModel
import com.dinnersorted.app.data.DAY_NAMES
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
) {
    var query by rememberSaveable { mutableStateOf("") }
    var active by remember { mutableStateOf(setOf<String>()) }
    val q = query.trim().lowercase()
    val list = vm.all.filter { r ->
        active.all { matches(r, it, vm.favourites) } &&
            (q.isEmpty() || r.name.lowercase().contains(q) || r.ingredients.any { it.name.lowercase().contains(q) })
    }.sortedBy { it.name }

    Page(
        if (pickDay == null) "Recipes" else "Pick for ${DAY_NAMES[pickDay]}",
        onBack = if (pickDay == null) null else onBack,
        actions = { SoftButton("+ My meal", onNewOwn, Modifier.padding(end = 8.dp)) },
    ) {
        OutlinedTextField(
            value = query, onValueChange = { query = it },
            label = { Text("Search meals or ingredients") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
        )
        LazyRow(
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            items(FILTERS) { f ->
                FilterChip(
                    selected = f in active,
                    onClick = { active = if (f in active) active - f else active + f },
                    label = { Text(f) },
                )
            }
        }
        Text("${list.size} meals", Modifier.padding(horizontal = 16.dp), fontSize = 13.sp)
        LazyColumn(
            Modifier.weight(1f),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            items(list, key = { it.id }) { r ->
                FunCard(Modifier.fillMaxWidth(), onClick = { onOpen(r.id) }) {
                    Row(Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        MealTile(r.name, r.id, 60.dp)
                        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(r.name, fontWeight = FontWeight.ExtraBold, fontSize = 16.sp)
                            Text("${r.minutes} min", fontSize = 13.sp, color = MaterialTheme.colorScheme.outline)
                            Badges(vm, r)
                        }
                    }
                }
            }
        }
    }
}
