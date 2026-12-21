package com.dinnersorted.app.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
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

@Composable
fun PlanScreen(vm: AppViewModel, onOpen: (String) -> Unit, onPick: (String) -> Unit) {
    val planned = DAYS.count { vm.recipe(vm.plan[it]?.recipeId) != null }
    Page("This week", actions = { PillButton("New week", { vm.newWeek() }) }) {
        LazyColumn(Modifier.weight(1f), contentPadding = PaddingValues(bottom = 16.dp)) {
            item {
                Column(Modifier.padding(horizontal = 20.dp).padding(bottom = 12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Meta(if (planned == 7) "Week sorted 🎉" else "$planned of 7 dinners planned")
                    SlimProgress(planned / 7f)
                }
            }
            items(DAYS) { day -> DayRow(vm, day, onOpen, onPick) }
        }
    }
}

@Composable
private fun DayRow(vm: AppViewModel, day: String, onOpen: (String) -> Unit, onPick: (String) -> Unit) {
    val pd = vm.plan[day]
    val r = vm.recipe(pd?.recipeId)
    val cs = MaterialTheme.colorScheme
    if (r == null || pd == null) {
        ListRow(
            title = "Nothing planned",
            meta = "Tap to choose a meal",
            overline = DAY_NAMES[day] ?: day,
            titleColor = cs.onSurfaceVariant,
            onClick = { onPick(day) },
            leading = { EmptyTile() },
        ) { RoundIcon(Icons.Rounded.Add, "Choose a meal for ${DAY_NAMES[day]}", { onPick(day) }, outlined = true, size = 36.dp, tint = cs.onSurfaceVariant) }
        return
    }
    val salmonToo = if (r.salmon) DAYS.filter { it != day && vm.recipe(vm.plan[it]?.recipeId)?.salmon == true } else emptyList()
    var menu by remember { mutableStateOf(false) }
    ListRow(
        title = r.name,
        meta = "${r.minutes} min  •  Serves ${pd.servings}" + if (salmonToo.isNotEmpty()) "  •  Salmon also ${salmonToo.joinToString(", ")}" else "",
        overline = DAY_NAMES[day] ?: day,
        onClick = { onOpen(r.id) },
        leading = { MealTile(r.name, r.id) },
    ) {
        Box {
            RoundIcon(Icons.Rounded.MoreVert, "Options for ${DAY_NAMES[day]}", { menu = true }, tint = cs.onSurfaceVariant)
            DropdownMenu(expanded = menu, onDismissRequest = { menu = false }, containerColor = cs.surfaceVariant) {
                Row(
                    Modifier.padding(horizontal = 16.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Text("Serves", fontSize = 15.sp)
                    PillButton("−", { vm.setServings(day, pd.servings - 1) })
                    Text("${pd.servings}", fontWeight = FontWeight.Bold, fontSize = 16.sp)
                    PillButton("+", { vm.setServings(day, pd.servings + 1) })
                }
                HorizontalDivider(color = cs.outlineVariant)
                DropdownMenuItem(
                    text = { Text("Change meal") },
                    leadingIcon = { Icon(Icons.Rounded.Refresh, null) },
                    onClick = { menu = false; onPick(day) },
                )
                DropdownMenuItem(
                    text = { Text("Remove") },
                    leadingIcon = { Icon(Icons.Rounded.Delete, null) },
                    onClick = { menu = false; vm.clearMeal(day) },
                )
            }
        }
    }
}
