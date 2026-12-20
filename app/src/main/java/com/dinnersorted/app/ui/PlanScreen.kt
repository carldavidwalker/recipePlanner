package com.dinnersorted.app.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.dinnersorted.app.data.AppViewModel
import com.dinnersorted.app.data.DAYS
import com.dinnersorted.app.data.DAY_NAMES

@Composable
fun PlanScreen(vm: AppViewModel, onOpen: (String) -> Unit, onPick: (String) -> Unit) {
    val planned = DAYS.count { vm.recipe(vm.plan[it]?.recipeId) != null }
    Page("This week", actions = {
        SoftButton("New week", { vm.newWeek() }, Modifier.padding(end = 8.dp))
    }) {
        LazyColumn(
            Modifier.weight(1f),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        if (planned == 7) "Week sorted! 🎉" else "$planned of 7 dinners planned",
                        fontWeight = FontWeight.ExtraBold, fontSize = 16.sp,
                    )
                    ChunkyProgress(planned / 7f)
                }
            }
            itemsIndexed(DAYS) { idx, day ->
                val pd = vm.plan[day]
                val r = vm.recipe(pd?.recipeId)
                val dayColour = Color(DAY_COLOURS[idx % DAY_COLOURS.size])
                FunCard(Modifier.fillMaxWidth(), onClick = { if (r != null) onOpen(r.id) else onPick(day) }) {
                    Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            Box(
                                Modifier.size(52.dp).clip(CircleShape).background(dayColour),
                                contentAlignment = Alignment.Center,
                            ) { Text(day, fontWeight = FontWeight.ExtraBold, color = Color(0xFF1D1A16)) }
                            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text(DAY_NAMES[day] ?: day, fontSize = 13.sp, color = MaterialTheme.colorScheme.outline, fontWeight = FontWeight.Bold)
                                if (r == null) {
                                    Text("Nothing planned yet", fontSize = 17.sp, fontWeight = FontWeight.ExtraBold)
                                } else {
                                    Text(r.name, fontSize = 17.sp, fontWeight = FontWeight.ExtraBold)
                                    Text("${r.minutes} min", fontSize = 13.sp, color = MaterialTheme.colorScheme.outline)
                                }
                            }
                            if (r != null) MealTile(r.name, r.id, 60.dp)
                        }
                        if (r == null || pd == null) {
                            ChunkyButton("Choose a meal", { onPick(day) }, wide = true)
                        } else {
                            Badges(vm, r)
                            if (r.salmon) {
                                val others = DAYS.filter { it != day && vm.recipe(vm.plan[it]?.recipeId)?.salmon == true }
                                if (others.isNotEmpty()) Text("Salmon is also on ${others.joinToString(", ")}", fontSize = 13.sp)
                            }
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text("Cooking for", fontSize = 14.sp)
                                SoftButton("−", { vm.setServings(day, pd.servings - 1) })
                                Text("${pd.servings}", fontWeight = FontWeight.ExtraBold, fontSize = 16.sp)
                                SoftButton("+", { vm.setServings(day, pd.servings + 1) })
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                SoftButton("Change", { onPick(day) })
                                SoftButton("Remove", { vm.clearMeal(day) })
                            }
                        }
                    }
                }
            }
        }
    }
}
