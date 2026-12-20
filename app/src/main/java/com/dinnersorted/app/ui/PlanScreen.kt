package com.dinnersorted.app.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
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
    Page("This week's dinners", actions = {
        TextButton(onClick = { vm.newWeek() }) { Text("New week") }
    }) {
        LazyColumn(
            Modifier.weight(1f),
            contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            items(DAYS) { day ->
                val pd = vm.plan[day]
                val r = vm.recipe(pd?.recipeId)
                Card(Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(DAY_NAMES[day] ?: day, fontSize = 20.sp, fontWeight = FontWeight.Bold)
                        if (r == null || pd == null) {
                            Text("Nothing planned yet", color = MaterialTheme.colorScheme.outline)
                            Button(onClick = { onPick(day) }) { Text("Choose a meal") }
                        } else {
                            Text(
                                r.name, fontSize = 18.sp, fontWeight = FontWeight.SemiBold,
                                modifier = Modifier.clickable { onOpen(r.id) },
                            )
                            Text("${r.minutes} min", color = MaterialTheme.colorScheme.outline, fontSize = 13.sp)
                            Badges(vm, r)
                            if (r.salmon) {
                                val others = DAYS.filter { it != day && vm.recipe(vm.plan[it]?.recipeId)?.salmon == true }
                                if (others.isNotEmpty()) Text("Salmon is also on ${others.joinToString(", ")}", fontSize = 13.sp)
                            }
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text("Cooking for", fontSize = 14.sp)
                                OutlinedButton(onClick = { vm.setServings(day, pd.servings - 1) }, modifier = Modifier.padding(start = 8.dp)) { Text("−") }
                                Text("${pd.servings}", Modifier.padding(horizontal = 10.dp), fontWeight = FontWeight.Bold)
                                OutlinedButton(onClick = { vm.setServings(day, pd.servings + 1) }) { Text("+") }
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                OutlinedButton(onClick = { onOpen(r.id) }) { Text("Recipe") }
                                OutlinedButton(onClick = { onPick(day) }) { Text("Change") }
                                TextButton(onClick = { vm.clearMeal(day) }) { Text("Remove") }
                            }
                        }
                    }
                }
            }
        }
    }
}
