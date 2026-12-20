package com.dinnersorted.app.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.dinnersorted.app.data.AppViewModel
import com.dinnersorted.app.data.SUPERMARKETS

@Composable
private fun Heading(t: String) =
    Text(t, fontSize = 18.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(top = 20.dp, bottom = 4.dp))

@Composable
private fun SwitchRow(title: String, sub: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    Row(Modifier.fillMaxWidth().padding(vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
        androidx.compose.foundation.layout.Column(Modifier.weight(1f)) {
            Text(title)
            Text(sub, fontSize = 12.sp, color = MaterialTheme.colorScheme.outline)
        }
        Switch(checked = checked, onCheckedChange = onChange)
    }
}

@Composable
fun SettingsScreen(vm: AppViewModel) {
    Page("Settings") {
        LazyColumn(Modifier.weight(1f), contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp)) {
            item {
                Heading("Colour theme")
                LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    items(PALETTES) { p ->
                        Row(
                            Modifier.clickable { vm.chooseTheme(p.name) }.padding(4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Box(Modifier.size(28.dp).clip(CircleShape).background(p.swatch))
                            Text(p.name, fontWeight = if (vm.theme == p.name) FontWeight.Bold else FontWeight.Normal)
                            if (vm.theme == p.name) Text("✓")
                        }
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(top = 8.dp)) {
                    MODES.forEach { m ->
                        FilterChip(selected = vm.mode == m, onClick = { vm.chooseMode(m) }, label = { Text(m) })
                    }
                }

                Heading("Supermarket")
                Text(
                    "Pick your supermarket to get a Find button next to each shopping item. It opens a search on their website.",
                    fontSize = 13.sp, color = MaterialTheme.colorScheme.outline,
                )
                SwitchRow("Show Find buttons", if (vm.supermarket.isEmpty()) "Pick a supermarket first" else "Searching ${vm.supermarket}", vm.findButtons) { vm.chooseFindButtons(it) }
                (listOf("None") + SUPERMARKETS.map { it.name }).forEach { name ->
                    val value = if (name == "None") "" else name
                    Row(
                        Modifier.fillMaxWidth().clickable { vm.chooseSupermarket(value) },
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        RadioButton(selected = vm.supermarket == value, onClick = { vm.chooseSupermarket(value) })
                        Text(name)
                    }
                }

                Heading("Shopping list")
                SwitchRow("Include veggie alternatives", "Adds the Quorn, tofu, beans etc. to the list", vm.shopForAlts) { vm.chooseShopForAlts(it) }

                Heading("AI helper")
                SwitchRow("Use AI ideas", "Coming later. Switching this on does nothing yet.", vm.aiOn) { vm.chooseAi(it) }

                Heading("About")
                Text("Dinner Sorted 0.1.0 (stage 1)", fontSize = 14.sp)
                Text(
                    "Everything stays on this phone. Nothing is sent anywhere.",
                    fontSize = 13.sp, color = MaterialTheme.colorScheme.outline,
                )
            }
        }
    }
}
