package com.dinnersorted.app.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.dinnersorted.app.data.AppViewModel
import com.dinnersorted.app.data.Recipe
import com.dinnersorted.app.data.TAG_LABELS

@Composable
fun Page(
    title: String,
    onBack: (() -> Unit)? = null,
    actions: @Composable RowScope.() -> Unit = {},
    content: @Composable ColumnScope.() -> Unit,
) {
    Column(Modifier.fillMaxSize().statusBarsPadding()) {
        Row(
            Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (onBack != null) TextButton(onClick = onBack) { Text("←  Back") } else Text("", Modifier.padding(start = 8.dp))
            Text(
                title, fontSize = 22.sp, fontWeight = FontWeight.Bold,
                modifier = Modifier.weight(1f).padding(start = if (onBack == null) 8.dp else 0.dp),
                maxLines = 1,
            )
            actions()
        }
        content()
    }
}

@Composable
fun Pill(text: String, modifier: Modifier = Modifier) {
    Surface(
        shape = RoundedCornerShape(99.dp),
        color = MaterialTheme.colorScheme.primaryContainer,
        modifier = modifier,
    ) {
        Text(text, Modifier.padding(horizontal = 9.dp, vertical = 2.dp), fontSize = 12.sp, color = MaterialTheme.colorScheme.onPrimaryContainer)
    }
}

/** Little labels shown under a meal name. */
@Composable
fun Badges(vm: AppViewModel, r: Recipe) {
    val labels = buildList {
        if (r.id in vm.favourites) add("♥ Favourite")
        if (r.own) add("My meal")
        r.tags.sorted().forEach { t -> TAG_LABELS[t]?.let { add(it) } }
        if (r.hasMeat && r.vegAlt != null) add("Veggie alternative")
        if (r.hasMeat && r.vegAlt == null && !r.noAlt) add("Contains meat")
        if (r.hasMeat && r.noAlt) add("Meat, no alternative")
        if (!r.hasMeat) add("Veggie")
    }
    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) { items(labels) { Pill(it) } }
}
