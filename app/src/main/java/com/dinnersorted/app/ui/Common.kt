package com.dinnersorted.app.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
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
                title, fontSize = 24.sp, fontWeight = FontWeight.ExtraBold,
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

// ---------- chunky, friendly look ----------

fun Color.darken(f: Float = 0.22f) = Color(red * (1 - f), green * (1 - f), blue * (1 - f), alpha)

/** A big rounded button with a thick bottom edge. */
@Composable
fun ChunkyButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    color: Color = MaterialTheme.colorScheme.primary,
    textColor: Color = MaterialTheme.colorScheme.onPrimary,
    enabled: Boolean = true,
    wide: Boolean = false,
    small: Boolean = false,
) {
    val face = if (enabled) color else MaterialTheme.colorScheme.outline.copy(alpha = 0.35f)
    val shape = RoundedCornerShape(if (small) 12.dp else 16.dp)
    Box(
        modifier.then(if (wide) Modifier.fillMaxWidth() else Modifier)
            .clip(shape).background(face.darken()).padding(bottom = if (small) 3.dp else 4.dp),
    ) {
        Box(
            Modifier.then(if (wide) Modifier.fillMaxWidth() else Modifier)
                .clip(shape).background(face)
                .clickable(enabled = enabled, onClick = onClick)
                .padding(vertical = if (small) 6.dp else 12.dp, horizontal = if (small) 12.dp else 20.dp),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                if (small) text else text.uppercase(), color = textColor, fontWeight = FontWeight.ExtraBold,
                fontSize = if (small) 14.sp else 15.sp, letterSpacing = if (small) 0.sp else 0.8.sp,
            )
        }
    }
}

/** Outlined button in the same style (white face, coloured text). */
@Composable
fun SoftButton(text: String, onClick: () -> Unit, modifier: Modifier = Modifier, small: Boolean = true) =
    ChunkyButton(
        text, onClick, modifier,
        color = MaterialTheme.colorScheme.surfaceVariant,
        textColor = MaterialTheme.colorScheme.primary.darken(0.15f).let { if (MaterialTheme.colorScheme.background.red < 0.3f) MaterialTheme.colorScheme.primary else it },
        small = small,
    )

/** Card with a rounded outline. */
@Composable
fun FunCard(modifier: Modifier = Modifier, onClick: (() -> Unit)? = null, content: @Composable () -> Unit) {
    val shape = RoundedCornerShape(20.dp)
    val edge = MaterialTheme.colorScheme.outline.copy(alpha = 0.35f)
    Box(modifier.clip(shape).background(edge).padding(bottom = 3.dp)) {
        Box(
            Modifier.fillMaxWidth().clip(shape).background(MaterialTheme.colorScheme.background)
                .border(2.dp, edge, shape)
                .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier),
        ) { content() }
    }
}

private val TILE_COLOURS = listOf(0xFFFFE0B2, 0xFFBDE7FF, 0xFFE9D2FF, 0xFFFFD0EA, 0xFFD7FFB8, 0xFFFFF0A8)

fun emojiFor(name: String): String {
    val n = name.lowercase()
    val map = listOf(
        "pizza" to "🍕", "burger" to "🍔", "steak" to "🥩", "gammon" to "🥓", "fry-up" to "🍳", "frittata" to "🍳",
        "shakshuka" to "🍳", "egg" to "🍳", "salmon" to "🐟", "fish" to "🐟", "soup" to "🥣", "chowder" to "🥣",
        "stew" to "🍲", "casserole" to "🍲", "hotpot" to "🍲", "tagine" to "🍲", "curry" to "🍛", "korma" to "🍛",
        "dahl" to "🍛", "biryani" to "🍛", "keema" to "🍛", "katsu" to "🍛", "spaghetti" to "🍝", "pasta" to "🍝",
        "noodle" to "🍜", "macaroni" to "🧀", "lasagne" to "🍝", "cannelloni" to "🍝", "tortellini" to "🍝", "gnocchi" to "🍝",
        "orzo" to "🍝", "carbonara" to "🍝", "risotto" to "🍚", "rice" to "🍚", "paella" to "🥘", "jambalaya" to "🥘",
        "taco" to "🌮", "nacho" to "🌮", "wrap" to "🌯", "burrito" to "🌯", "fajita" to "🌯", "quesadilla" to "🌯",
        "enchilada" to "🌯", "chilli" to "🌶️", "chilli" to "🌶️", "pie" to "🥧", "quiche" to "🥧", "pasties" to "🥧",
        "sausage" to "🌭", "hot dog" to "🌭", "chicken" to "🍗", "drumstick" to "🍗", "lamb" to "🍖", "pork" to "🍖",
        "kebab" to "🍢", "jacket" to "🥔", "potato" to "🥔", "pitta" to "🥙", "koftas" to "🥙", "stir-fry" to "🥡",
        "bolognese" to "🍝", "meatball" to "🍝", "bean" to "🫘", "veg" to "🥗", "pepper" to "🫑", "fritter" to "🥞",
    )
    return map.firstOrNull { n.contains(it.first) }?.second ?: "🍽️"
}

/** Square coloured tile with a food emoji. */
@Composable
fun MealTile(name: String, id: String, size: Dp = 64.dp) {
    val c = Color(TILE_COLOURS[(id.hashCode() and 0x7fffffff) % TILE_COLOURS.size])
    Box(
        Modifier.size(size).clip(RoundedCornerShape(18.dp)).background(c),
        contentAlignment = Alignment.Center,
    ) { Text(emojiFor(name), fontSize = (size.value * 0.5f).sp) }
}

/** Chunky progress bar, 0f to 1f. */
@Composable
fun ChunkyProgress(fraction: Float, modifier: Modifier = Modifier) {
    val track = MaterialTheme.colorScheme.outline.copy(alpha = 0.25f)
    Box(modifier.fillMaxWidth().height(16.dp).clip(RoundedCornerShape(99.dp)).background(track)) {
        if (fraction > 0f) Box(
            Modifier.fillMaxWidth(fraction.coerceIn(0.06f, 1f)).height(16.dp)
                .clip(RoundedCornerShape(99.dp)).background(MaterialTheme.colorScheme.primary),
        )
    }
}

val DAY_COLOURS = listOf(0xFFFF6B4A, 0xFF1CB0F6, 0xFFFFC800, 0xFFFF86D0, 0xFFFF9600, 0xFFCE82FF, 0xFF58CC02)
