package com.dinnersorted.app.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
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
import androidx.compose.ui.draw.clip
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import com.dinnersorted.app.data.weekLabel
import com.dinnersorted.app.data.weekRange

/** Round tick, accent filled when done. */
@Composable
private fun Tick(done: Boolean) {
    val cs = MaterialTheme.colorScheme
    Box(
        Modifier.size(24.dp).clip(CircleShape)
            .then(if (done) Modifier.background(cs.primary) else Modifier.border(2.dp, cs.outline, CircleShape)),
        contentAlignment = Alignment.Center,
    ) { if (done) Icon(Icons.Rounded.Check, null, Modifier.size(16.dp), tint = cs.onPrimary) }
}

@Composable
private fun ShopRow(name: String, sub: String?, amount: String?, done: Boolean, onToggle: () -> Unit, trailing: @Composable () -> Unit) {
    val cs = MaterialTheme.colorScheme
    Row(
        Modifier.fillMaxWidth().clickable(onClick = onToggle).padding(horizontal = 20.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Tick(done)
        Column(Modifier.weight(1f)) {
            Text(
                name, fontSize = 15.sp, fontWeight = FontWeight.Medium,
                color = if (done) cs.onSurfaceVariant else cs.onSurface,
                textDecoration = if (done) TextDecoration.LineThrough else null,
            )
            if (!sub.isNullOrEmpty()) Meta(sub)
        }
        if (amount != null) Text(amount, fontSize = 14.sp, color = cs.onSurfaceVariant)
        trailing()
    }
}

@Suppress("UNUSED_PARAMETER")
@Composable
fun ShoppingScreen(vm: AppViewModel, onOpen: (String) -> Unit) {
    val items = vm.shopping()
    val uri = LocalUriHandler.current
    val clip = LocalClipboardManager.current
    var newItem by remember { mutableStateOf("") }
    val remaining = items.count { !vm.isTicked(it.key) } + vm.extras.count { !it.done }

    Page("Shopping", actions = {
        PillButton("Copy", {
            val text = buildString {
                AISLES.forEach { a ->
                    val g = items.filter { it.aisle == a && !vm.isTicked(it.key) }
                    if (g.isNotEmpty()) {
                        appendLine(AISLE_NAMES[a]); g.forEach { appendLine("- ${it.name}: ${it.amount}") }; appendLine()
                    }
                }
                val ex = vm.extras.filter { !it.done }
                if (ex.isNotEmpty()) { appendLine("Extras"); ex.forEach { appendLine("- ${it.name}") } }
            }
            clip.setText(AnnotatedString(text.trim()))
        })
        PillButton("Untick all", { vm.untickAll() })
    }) {
        LazyColumn(Modifier.weight(1f), contentPadding = PaddingValues(bottom = 16.dp)) {
            item {
                Column(Modifier.padding(horizontal = 20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(vm.futureWeeks.toList()) { i -> FilterPill(weekLabel(i), vm.shopWeek == i) { vm.shopWeek = i } }
                    }
                    Meta(weekRange(vm.weekDates(vm.shopWeek)) + "  •  " +
                        if (items.isEmpty() && vm.extras.isEmpty()) "Plan some meals and the list fills itself in." else "$remaining to get")
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
                        AppTextField(newItem, { newItem = it }, "Add something else", Modifier.weight(1f))
                        PrimaryButton("Add", { vm.addExtra(newItem); newItem = "" }, small = true, enabled = newItem.isNotBlank())
                    }
                }
            }
            AISLES.forEach { a ->
                val group = items.filter { it.aisle == a }
                if (group.isNotEmpty()) {
                    item(key = "h$a") { Heading(AISLE_NAMES[a] ?: a, Modifier.padding(horizontal = 20.dp)) }
                    items(group.size, key = { group[it].key }) { i ->
                        val it = group[i]
                        ShopRow(it.name, it.meals.joinToString(", "), it.amount, vm.isTicked(it.key), { vm.toggleTicked(it.key) }) {
                            vm.findUrl(it.name)?.let { url -> PillButton("Find", { uri.openUri(url) }) }
                        }
                    }
                }
            }
            if (vm.extras.isNotEmpty()) {
                item(key = "hx") { Heading("Your extras", Modifier.padding(horizontal = 20.dp)) }
                items(vm.extras.size, key = { "x$it" }) { i ->
                    val e = vm.extras[i]
                    ShopRow(e.name, null, null, e.done, { vm.toggleExtra(i) }) {
                        vm.findUrl(e.name)?.let { url -> PillButton("Find", { uri.openUri(url) }) }
                        RoundIcon(Icons.Rounded.Close, "Remove ${e.name}", { vm.removeExtra(i) }, size = 32.dp, tint = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
        }
    }
}
