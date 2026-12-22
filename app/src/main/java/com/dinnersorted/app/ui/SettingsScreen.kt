package com.dinnersorted.app.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.dinnersorted.app.data.AppViewModel
import com.dinnersorted.app.data.DAYS
import com.dinnersorted.app.data.SUPERMARKETS

@Composable
private fun SwitchRow(title: String, sub: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    val cs = MaterialTheme.colorScheme
    Row(
        Modifier.fillMaxWidth().clickable { onChange(!checked) }.padding(vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(title, fontSize = 16.sp, fontWeight = FontWeight.Medium)
            Meta(sub)
        }
        Switch(
            checked = checked, onCheckedChange = onChange,
            colors = SwitchDefaults.colors(
                checkedTrackColor = cs.primary, checkedThumbColor = cs.onPrimary,
                uncheckedTrackColor = cs.surfaceVariant, uncheckedBorderColor = cs.outline, uncheckedThumbColor = cs.outline,
            ),
        )
    }
}

@Composable
private fun ChoiceRow(label: String, selected: Boolean, onClick: () -> Unit) {
    val cs = MaterialTheme.colorScheme
    Row(
        Modifier.fillMaxWidth().clickable(onClick = onClick).padding(vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(label, Modifier.weight(1f), fontSize = 16.sp, color = if (selected) cs.primary else cs.onSurface, fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal)
        if (selected) Icon(Icons.Rounded.Check, null, tint = cs.primary)
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SettingsScreen(vm: AppViewModel) {
    val cs = MaterialTheme.colorScheme
    Page("Settings") {
        LazyColumn(Modifier.weight(1f), contentPadding = PaddingValues(start = 20.dp, end = 20.dp, bottom = 24.dp)) {
            item {
                Heading("Appearance")
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    MODES.forEach { m -> FilterPill(m, vm.mode == m) { vm.chooseMode(m) } }
                }
                Meta("Accent colour", Modifier.padding(top = 18.dp, bottom = 10.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                    PALETTES.forEach { p ->
                        val on = vm.theme == p.name || (p == PALETTES.first() && PALETTES.none { it.name == vm.theme })
                        Column(
                            Modifier.clickable { vm.chooseTheme(p.name) },
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Box(
                                Modifier.size(44.dp)
                                    .then(if (on) Modifier.border(2.dp, cs.onSurface, CircleShape) else Modifier)
                                    .padding(4.dp).clip(CircleShape).background(p.swatch),
                            )
                            Text(p.name, fontSize = 12.sp, color = if (on) cs.onSurface else cs.onSurfaceVariant)
                        }
                    }
                }

                Heading("Planner")
                Meta("Week starts on", Modifier.padding(bottom = 10.dp))
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    DAYS.forEach { d -> FilterPill(d, vm.weekStart == d) { vm.chooseWeekStart(d) } }
                }
                Meta("Tip: start the week on the day you do your big shop.", Modifier.padding(top = 10.dp), maxLines = 2)

                Heading("Supermarket")
                Meta("Adds a Find button to each shopping item that searches their website.", maxLines = 3)
                SwitchRow(
                    "Show Find buttons",
                    when {
                        !vm.findButtons -> "Off"
                        vm.supermarket.isEmpty() -> "Pick your supermarket below"
                        else -> "Searching ${vm.supermarket}"
                    },
                    vm.findButtons,
                ) { vm.chooseFindButtons(it) }
                // The supermarket list only matters when Find buttons are on, so it stays hidden otherwise
                if (vm.findButtons) SUPERMARKETS.forEach { s ->
                    ChoiceRow(s.name, vm.supermarket == s.name) { vm.chooseSupermarket(s.name) }
                }

                Heading("Shopping list")
                SwitchRow("Include veggie alternatives", "Adds the Quorn, tofu, beans etc. to the list", vm.shopForAlts) { vm.chooseShopForAlts(it) }

                Heading("AI helper")
                SwitchRow("Use AI ideas", "Coming later. Switching this on does nothing yet.", vm.aiOn) { vm.chooseAi(it) }

                Heading("About")
                Text("Dinner Sorted 0.1.0 (stage 1)", fontSize = 15.sp)
                Meta("Everything stays on this phone. Nothing is sent anywhere.")
            }
        }
    }
}
