package com.dinnersorted.app.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.dinnersorted.app.data.AISLES
import com.dinnersorted.app.data.AISLE_NAMES
import com.dinnersorted.app.data.AppViewModel

@Suppress("UNUSED_PARAMETER")
@Composable
fun ShoppingScreen(vm: AppViewModel, onOpen: (String) -> Unit) {
    val items = vm.shopping()
    val uri = LocalUriHandler.current
    val clip = LocalClipboardManager.current
    var newItem by remember { mutableStateOf("") }
    val remaining = items.count { it.key !in vm.ticked } + vm.extras.count { !it.done }

    Page("Shopping list", actions = {
        TextButton(onClick = { vm.untickAll() }) { Text("Untick all") }
    }) {
        LazyColumn(
            Modifier.weight(1f),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            item {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        if (items.isEmpty() && vm.extras.isEmpty()) "Plan some meals and the list fills itself in." else "$remaining to get",
                        color = MaterialTheme.colorScheme.outline,
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                        OutlinedTextField(
                            value = newItem, onValueChange = { newItem = it },
                            label = { Text("Add something else") }, singleLine = true,
                            modifier = Modifier.weight(1f),
                        )
                        Button(onClick = { vm.addExtra(newItem); newItem = "" }) { Text("Add") }
                    }
                    TextButton(onClick = {
                        val text = buildString {
                            AISLES.forEach { a ->
                                val g = items.filter { it.aisle == a && it.key !in vm.ticked }
                                if (g.isNotEmpty()) {
                                    appendLine(AISLE_NAMES[a]); g.forEach { appendLine("- ${it.name}: ${it.amount}") }; appendLine()
                                }
                            }
                            val ex = vm.extras.filter { !it.done }
                            if (ex.isNotEmpty()) { appendLine("Extras"); ex.forEach { appendLine("- ${it.name}") } }
                        }
                        clip.setText(AnnotatedString(text.trim()))
                    }) { Text("Copy list") }
                }
            }
            AISLES.forEach { a ->
                val group = items.filter { it.aisle == a }
                if (group.isNotEmpty()) {
                    item(key = "h$a") {
                        Text(AISLE_NAMES[a] ?: a, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary, modifier = Modifier.padding(top = 14.dp, bottom = 2.dp))
                    }
                    items(group.size, key = { group[it].key }) { i ->
                        val it = group[i]
                        val done = it.key in vm.ticked
                        Row(
                            Modifier.fillMaxWidth().clickable { vm.toggleTicked(it.key) },
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Checkbox(checked = done, onCheckedChange = { _ -> vm.toggleTicked(it.key) })
                            Column(Modifier.weight(1f)) {
                                Text(it.name, textDecoration = if (done) TextDecoration.LineThrough else null)
                                Text(it.meals.joinToString(", "), fontSize = 12.sp, color = MaterialTheme.colorScheme.outline)
                            }
                            Text(it.amount, fontWeight = FontWeight.SemiBold)
                            vm.findUrl(it.name)?.let { url -> TextButton(onClick = { uri.openUri(url) }) { Text("Find") } }
                        }
                    }
                }
            }
            if (vm.extras.isNotEmpty()) {
                item(key = "hx") {
                    Text("Your extras", fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary, modifier = Modifier.padding(top = 14.dp, bottom = 2.dp))
                }
                items(vm.extras.size, key = { "x$it" }) { i ->
                    val e = vm.extras[i]
                    Row(Modifier.fillMaxWidth().clickable { vm.toggleExtra(i) }, verticalAlignment = Alignment.CenterVertically) {
                        Checkbox(checked = e.done, onCheckedChange = { _ -> vm.toggleExtra(i) })
                        Text(e.name, Modifier.weight(1f), textDecoration = if (e.done) TextDecoration.LineThrough else null)
                        vm.findUrl(e.name)?.let { url -> TextButton(onClick = { uri.openUri(url) }) { Text("Find") } }
                        TextButton(onClick = { vm.removeExtra(i) }) { Text("✕") }
                    }
                }
            }
        }
    }
}
