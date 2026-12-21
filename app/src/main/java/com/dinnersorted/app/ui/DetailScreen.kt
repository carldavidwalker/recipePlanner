package com.dinnersorted.app.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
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
        Page("Recipe", onBack = onBack) { Text("This meal can't be found.", Modifier.padding(20.dp)) }
        return
    }
    val cs = MaterialTheme.colorScheme
    val planned = vm.plan.entries.firstOrNull { it.value.recipeId == id }
    var servings by remember(id) { mutableIntStateOf(planned?.value?.servings ?: 4) }
    val factor = servings / 4.0
    val isFav = id in vm.favourites

    Page(
        "", onBack = onBack,
        glowColour = artColours(r.id).first, glowHeight = 420.dp,
        actions = {
            RoundIcon(
                if (isFav) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                if (isFav) "Remove from favourites" else "Add to favourites",
                { vm.toggleFavourite(id) },
                tint = if (isFav) cs.primary else cs.onSurface,
            )
        },
    ) {
        LazyColumn(Modifier.weight(1f), contentPadding = PaddingValues(start = 20.dp, end = 20.dp, bottom = 24.dp)) {
            item {
                Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Box(Modifier.fillMaxWidth().padding(vertical = 8.dp), contentAlignment = Alignment.Center) { MealTile(r.name, r.id, 200.dp) }
                    Text(r.name, fontSize = 26.sp, fontWeight = FontWeight.Black, letterSpacing = (-0.5).sp, lineHeight = 30.sp)
                    Meta(metaLine(vm, r))
                }
            }
            item {
                Row(
                    Modifier.fillMaxWidth().padding(top = 16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Text("Serves", fontSize = 15.sp, color = cs.onSurfaceVariant)
                    PillButton("−", { servings = (servings - 1).coerceAtLeast(1) })
                    Text("$servings", fontWeight = FontWeight.Bold, fontSize = 17.sp)
                    PillButton("+", { servings = (servings + 1).coerceAtMost(12) })
                }
            }
            if (r.vegAlt != null) item {
                Text(
                    "Veggie alternative: ${r.vegAlt}",
                    Modifier.padding(top = 16.dp), fontSize = 15.sp, color = cs.onSurfaceVariant,
                )
            } else if (r.hasMeat && !r.noAlt) item {
                Meta("Contains meat. No veggie alternative noted.", Modifier.padding(top = 16.dp))
            }
            item { Heading("Add to this week") }
            item {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(DAYS) { d ->
                        val on = vm.plan[d]?.recipeId == id
                        FilterPill(if (on) "✓ ${DAY_NAMES[d]}" else DAY_NAMES[d] ?: d, on) {
                            vm.setMeal(d, id); vm.setServings(d, servings)
                        }
                    }
                }
            }
            item { Heading("Ingredients") }
            items(r.ingredients) { g ->
                Row(Modifier.fillMaxWidth().padding(vertical = 7.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text(g.name + if (g.alt) "  (veggie alternative)" else "", Modifier.weight(1f), fontSize = 15.sp)
                    Text(recipeAmount(g.unit, g.qty * factor), color = cs.onSurfaceVariant, fontSize = 15.sp)
                }
            }
            item { Heading("Method") }
            items(r.steps.size) { i ->
                val s = r.steps[i]
                Row(Modifier.padding(vertical = 8.dp)) {
                    Text("${i + 1}", Modifier.width(32.dp), fontWeight = FontWeight.Black, fontSize = 18.sp, color = cs.primary)
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(s.text, fontSize = 15.sp, lineHeight = 21.sp)
                        if (s.minutes > 0) Meta("about ${s.minutes} min")
                    }
                }
            }
            if (r.own) item {
                PillButton("Edit my meal", { onEdit(r.id) }, Modifier.padding(top = 16.dp))
            }
        }
    }
}
