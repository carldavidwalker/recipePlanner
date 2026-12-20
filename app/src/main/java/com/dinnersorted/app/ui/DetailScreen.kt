package com.dinnersorted.app.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Card
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.dinnersorted.app.data.AppViewModel
import com.dinnersorted.app.data.DAYS
import com.dinnersorted.app.data.DAY_NAMES
import com.dinnersorted.app.data.recipeAmount

@Composable
fun DetailScreen(vm: AppViewModel, id: String, onBack: () -> Unit, onEdit: (String) -> Unit) {
    val r = vm.recipe(id)
    if (r == null) {
        Page("Recipe", onBack = onBack) { Text("This meal can't be found.", Modifier.padding(16.dp)) }
        return
    }
    val planned = vm.plan.entries.firstOrNull { it.value.recipeId == id }
    var servings by remember(id) { mutableIntStateOf(planned?.value?.servings ?: 4) }
    val factor = servings / 4.0
    val isFav = id in vm.favourites

    Page(r.name, onBack = onBack, actions = {
        SoftButton(if (isFav) "♥ Favourite" else "♡ Favourite", { vm.toggleFavourite(id) }, Modifier.padding(end = 8.dp))
    }) {
        LazyColumn(
            Modifier.weight(1f),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item {
                Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) { MealTile(r.name, r.id, 120.dp) }
            }
            item {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Ready in ${r.minutes} min", fontSize = 16.sp)
                    Badges(vm, r)
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("Cooking for", fontSize = 14.sp)
                        SoftButton("−", { servings = (servings - 1).coerceAtLeast(1) }, Modifier.padding(start = 8.dp))
                        Text("$servings", Modifier.padding(horizontal = 10.dp), fontWeight = FontWeight.Bold)
                        SoftButton("+", { servings = (servings + 1).coerceAtMost(12) })
                    }
                }
            }
            if (r.vegAlt != null) item {
                Card(Modifier.fillMaxWidth()) {
                    Text("Veggie alternative: ${r.vegAlt}", Modifier.padding(14.dp), fontSize = 15.sp)
                }
            } else if (r.hasMeat && !r.noAlt) item {
                Text("Contains meat. No veggie alternative noted for this meal.", color = MaterialTheme.colorScheme.outline, fontSize = 14.sp)
            }
            item { Text("Add to this week", fontWeight = FontWeight.ExtraBold) }
            item {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(DAYS) { d ->
                        AssistChip(
                            onClick = { vm.setMeal(d, id); vm.setServings(d, servings) },
                            label = { Text(if (vm.plan[d]?.recipeId == id) "✓ ${DAY_NAMES[d]}" else DAY_NAMES[d] ?: d) },
                        )
                    }
                }
            }
            item { Text("Ingredients for $servings", fontSize = 18.sp, fontWeight = FontWeight.Bold) }
            items(r.ingredients) { g ->
                Column {
                    Row(Modifier.fillMaxWidth().padding(vertical = 6.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text(g.name + if (g.alt) "  (veggie alternative)" else "", Modifier.weight(1f))
                        Text(recipeAmount(g.unit, g.qty * factor), color = MaterialTheme.colorScheme.outline)
                    }
                    HorizontalDivider()
                }
            }
            item { Text("Method", fontSize = 18.sp, fontWeight = FontWeight.Bold) }
            items(r.steps.size) { i ->
                val s = r.steps[i]
                Row(Modifier.padding(vertical = 4.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("${i + 1}", fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                    Column(Modifier.weight(1f)) {
                        Text(s.text)
                        if (s.minutes > 0) Text("about ${s.minutes} min", fontSize = 12.sp, color = MaterialTheme.colorScheme.outline)
                    }
                }
            }
            if (r.own) item {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    SoftButton("Edit my meal", { onEdit(r.id) }, small = false)
                }
            }
        }
    }
}
