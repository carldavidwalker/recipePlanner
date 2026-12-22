package com.dinnersorted.app.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.ui.draw.rotate
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.dinnersorted.app.data.AppViewModel
import com.dinnersorted.app.data.Recipe
import com.dinnersorted.app.data.TAG_LABELS

val isDark @Composable get() = MaterialTheme.colorScheme.background.red < 0.3f

/** Screen with a big bold title and a soft accent glow behind the header. */
@Composable
fun Page(
    title: String,
    onBack: (() -> Unit)? = null,
    actions: @Composable RowScope.() -> Unit = {},
    glowColour: Color = MaterialTheme.colorScheme.primary,
    glowHeight: Dp = 240.dp,
    content: @Composable ColumnScope.() -> Unit,
) {
    val glow = glowColour.copy(alpha = if (isDark) 0.32f else 0.14f)
    Box(Modifier.fillMaxSize()) {
        Box(
            Modifier.fillMaxWidth().height(glowHeight)
                .background(Brush.verticalGradient(listOf(glow, Color.Transparent))),
        )
        Column(Modifier.fillMaxSize().statusBarsPadding()) {
            Row(
                Modifier.fillMaxWidth().padding(start = if (onBack == null) 20.dp else 4.dp, end = 12.dp, top = 12.dp, bottom = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                if (onBack != null) IconButton(onClick = onBack) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back")
                }
                Text(
                    title, fontSize = if (onBack == null) 30.sp else 22.sp, fontWeight = FontWeight.Black,
                    letterSpacing = (-0.5).sp, maxLines = 1, overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) { actions() }
            }
            content()
        }
    }
}

/** Grey secondary text used for meta lines. */
@Composable
fun Meta(text: String, modifier: Modifier = Modifier, color: Color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines: Int = 1) =
    Text(text, modifier, fontSize = 13.sp, color = color, maxLines = maxLines, overflow = TextOverflow.Ellipsis)

/** Section heading. */
@Composable
fun Heading(t: String, modifier: Modifier = Modifier) =
    Text(t, modifier.padding(top = 20.dp, bottom = 8.dp), fontSize = 20.sp, fontWeight = FontWeight.Bold, letterSpacing = (-0.3).sp)

/** One line of labels for a meal, e.g. "30 min • Quick • Veggie". */
fun metaLine(vm: AppViewModel, r: Recipe, withMinutes: Boolean = true) = buildList {
    if (withMinutes) add("${r.minutes} min")
    if (r.own) add("My meal")
    r.tags.sorted().forEach { t -> TAG_LABELS[t]?.let { add(it) } }
    if (r.hasMeat && r.vegAlt != null) add("Veggie alternative")
    if (r.hasMeat && r.noAlt) add("Meat, no alternative")
    if (!r.hasMeat) add("Veggie")
}.joinToString("  •  ")

/** Filled, pill-shaped main action. */
@Composable
fun PrimaryButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    wide: Boolean = false,
    small: Boolean = false,
) {
    val cs = MaterialTheme.colorScheme
    Box(
        modifier.then(if (wide) Modifier.fillMaxWidth() else Modifier)
            .clip(CircleShape)
            .background(if (enabled) cs.primary else cs.surfaceVariant)
            .clickable(enabled = enabled, onClick = onClick)
            .padding(vertical = if (small) 8.dp else 14.dp, horizontal = if (small) 16.dp else 28.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text, fontWeight = FontWeight.Bold, fontSize = if (small) 14.sp else 16.sp,
            color = if (enabled) cs.onPrimary else cs.onSurfaceVariant,
        )
    }
}

/** Outlined pill for secondary actions. */
@Composable
fun PillButton(text: String, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val cs = MaterialTheme.colorScheme
    Box(
        modifier.clip(CircleShape)
            .border(1.dp, cs.outline, CircleShape)
            .clickable(onClick = onClick)
            .padding(vertical = 7.dp, horizontal = 14.dp),
        contentAlignment = Alignment.Center,
    ) { Text(text, fontWeight = FontWeight.Bold, fontSize = 13.sp, color = cs.onSurface) }
}

/** Round icon button: filled with the accent, or quiet. */
@Composable
fun RoundIcon(
    icon: ImageVector,
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    filled: Boolean = false,
    outlined: Boolean = false,
    size: Dp = 40.dp,
    tint: Color? = null,
) {
    val cs = MaterialTheme.colorScheme
    Box(
        modifier.size(size).clip(CircleShape)
            .background(if (filled) cs.primary else Color.Transparent)
            .then(if (outlined) Modifier.border(1.5.dp, cs.outline, CircleShape) else Modifier)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Icon(icon, label, Modifier.size(size * 0.55f), tint = tint ?: if (filled) cs.onPrimary else cs.onSurface)
    }
}

/** Selectable chip: grey when off, accent when on. */
@Composable
fun FilterPill(text: String, selected: Boolean, onClick: () -> Unit) {
    val cs = MaterialTheme.colorScheme
    Box(
        Modifier.clip(CircleShape)
            .background(if (selected) cs.primary else cs.surfaceVariant)
            .clickable(onClick = onClick)
            .padding(vertical = 8.dp, horizontal = 14.dp),
    ) {
        Text(text, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = if (selected) cs.onPrimary else cs.onSurface)
    }
}

/** Plain row on the page background: art, title, meta, trailing content. Spotify track-list style. */
@Composable
fun ListRow(
    title: String,
    meta: String?,
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
    leading: @Composable () -> Unit = {},
    titleColor: Color = MaterialTheme.colorScheme.onSurface,
    overline: String? = null,
    trailing: @Composable RowScope.() -> Unit = {},
) {
    Row(
        modifier.fillMaxWidth()
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)
            .padding(horizontal = 20.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        leading()
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            if (overline != null) Text(
                overline.uppercase(), fontSize = 11.sp, fontWeight = FontWeight.Bold,
                letterSpacing = 1.sp, color = MaterialTheme.colorScheme.primary,
            )
            Text(title, fontSize = 16.sp, fontWeight = FontWeight.SemiBold, color = titleColor, maxLines = 1, overflow = TextOverflow.Ellipsis)
            if (!meta.isNullOrEmpty()) Meta(meta)
        }
        trailing()
    }
}

/** Filled text box with no underline, used for search and forms. */
@Composable
fun AppTextField(
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String,
    modifier: Modifier = Modifier,
    singleLine: Boolean = true,
    minLines: Int = 1,
    leading: ImageVector? = null,
    label: String? = null,
    help: String? = null,
    keyboardOptions: KeyboardOptions = KeyboardOptions.Default,
    fieldModifier: Modifier = Modifier,
) {
    val cs = MaterialTheme.colorScheme
    Column(modifier, verticalArrangement = Arrangement.spacedBy(6.dp)) {
        if (label != null) Text(label, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
        TextField(
            value, onValueChange,
            placeholder = { Text(placeholder, color = cs.onSurfaceVariant) },
            leadingIcon = leading?.let { { Icon(it, null, tint = cs.onSurfaceVariant) } },
            singleLine = singleLine, minLines = minLines,
            keyboardOptions = keyboardOptions,
            shape = RoundedCornerShape(10.dp),
            colors = TextFieldDefaults.colors(
                focusedContainerColor = cs.surfaceVariant, unfocusedContainerColor = cs.surfaceVariant,
                focusedIndicatorColor = Color.Transparent, unfocusedIndicatorColor = Color.Transparent,
            ),
            modifier = fieldModifier.fillMaxWidth(),
        )
        if (help != null) Meta(help, Modifier.padding(start = 4.dp), maxLines = 3)
    }
}

/** Open/close arrow for collapsible sections: points right when closed, up when open. */
@Composable
fun Chevron(open: Boolean, what: String) = Icon(
    Icons.Rounded.KeyboardArrowDown, if (open) "Close $what" else "Open $what",
    Modifier.rotate(if (open) 180f else -90f), tint = MaterialTheme.colorScheme.onSurfaceVariant,
)

/** Thin progress line, 0f to 1f. */
@Composable
fun SlimProgress(fraction: Float, modifier: Modifier = Modifier) {
    val cs = MaterialTheme.colorScheme
    Box(modifier.fillMaxWidth().height(4.dp).clip(CircleShape).background(cs.onSurface.copy(alpha = 0.15f))) {
        if (fraction > 0f) Box(Modifier.fillMaxWidth(fraction.coerceIn(0f, 1f)).height(4.dp).clip(CircleShape).background(cs.primary))
    }
}

fun emojiFor(name: String): String {
    val n = name.lowercase()
    val map = listOf(
        "prawn" to "🍤", "moules" to "🦪", "trout" to "🐟", "cod " to "🐟", "haddock" to "🐟", "mackerel" to "🐟",
        "kedgeree" to "🐟", "cullen skink" to "🥣", "tuna" to "🐟", "duck" to "🦆", "spring roll" to "🥟",
        "sandwich" to "🥪", "buns" to "🍔", "sloppy" to "🍔", "rarebit" to "🧀", "ploughman" to "🧀",
        "pancake" to "🥞", "okonomiyaki" to "🥞", "lettuce cup" to "🥬", "falafel" to "🧆",
        "wellington" to "🥧", "moussaka" to "🍆", "ribs" to "🍖", "roast beef" to "🥩", "polenta" to "🌽", "tapas" to "🥘", "sausage roll" to "🥐",
        "massaman" to "🍛", "saag" to "🍛", "rogan josh" to "🍛", "goulash" to "🍲", "bobotie" to "🍛", "meatloaf" to "🍖",
        "broth" to "🥣", "panzanella" to "🥗", "rigatoni" to "🍝", "stuffed butternut" to "🎃",
        "pizza" to "🍕", "burger" to "🍔", "steak" to "🥩", "gammon" to "🥓", "fry-up" to "🍳", "frittata" to "🍳",
        "shakshuka" to "🍳", "egg " to "🍳", "eggs" to "🍳", "salmon" to "🐟", "fish" to "🐟", "soup" to "🥣", "chowder" to "🥣",
        "stew" to "🍲", "casserole" to "🍲", "hotpot" to "🍲", "tagine" to "🍲", "curry" to "🍛", "korma" to "🍛",
        "dahl" to "🍛", "biryani" to "🍛", "keema" to "🍛", "katsu" to "🍛", "spaghetti" to "🍝", "pasta" to "🍝",
        "noodle" to "🍜", "macaroni" to "🧀", "lasagne" to "🍝", "cannelloni" to "🍝", "tortellini" to "🍝", "gnocchi" to "🍝",
        "orzo" to "🍝", "carbonara" to "🍝", "risotto" to "🍚", "rice" to "🍚", "paella" to "🥘", "jambalaya" to "🥘",
        "taco" to "🌮", "nacho" to "🌮", "wrap" to "🌯", "burrito" to "🌯", "fajita" to "🌯", "quesadilla" to "🌯",
        "enchilada" to "🌯", "chilli" to "🌶️", "pie" to "🥧", "quiche" to "🥧", "pasties" to "🥧",
        "sausage" to "🌭", "hot dog" to "🌭", "chicken" to "🍗", "drumstick" to "🍗", "lamb" to "🍖", "pork" to "🍖",
        "kebab" to "🍢", "jacket" to "🥔", "potato" to "🥔", "pitta" to "🥙", "koftas" to "🥙", "stir-fry" to "🥡",
        "bolognese" to "🍝", "meatball" to "🍝", "bean" to "🫘", "veg" to "🥗", "pepper" to "🫑", "fritter" to "🥞",
        "salad" to "🥗", "tart" to "🥧", "aubergine" to "🍆", "squash" to "🎃", "cauliflower" to "🥦",
        "broccoli" to "🥦", "mushroom" to "🍄", "gratin" to "🥔", "crumble" to "🥧",
    )
    return map.firstOrNull { n.contains(it.first) }?.second ?: "🍽️"
}

/** Two-tone colour for a meal, stable per id, like album artwork. */
fun artColours(id: String): Pair<Color, Color> {
    val hue = ((id.hashCode() and 0x7fffffff) % 360).toFloat()
    return Color.hsv(hue, 0.55f, 0.62f) to Color.hsv((hue + 40f) % 360f, 0.7f, 0.32f)
}

/** Square "album art" tile with a food emoji. */
@Composable
fun MealTile(name: String, id: String, size: Dp = 56.dp) {
    val (a, b) = artColours(id)
    Box(
        Modifier.size(size).clip(RoundedCornerShape(if (size > 80.dp) 10.dp else 6.dp))
            .background(Brush.linearGradient(listOf(a, b))),
        contentAlignment = Alignment.Center,
    ) { Text(emojiFor(name), fontSize = (size.value * 0.45f).sp) }
}

/** Empty placeholder tile: a faded plate on grey. */
@Composable
fun EmptyTile(size: Dp = 56.dp) {
    val cs = MaterialTheme.colorScheme
    Box(
        Modifier.size(size).clip(RoundedCornerShape(6.dp)).background(cs.surfaceVariant),
        contentAlignment = Alignment.Center,
    ) { Text("🍽️", Modifier.alpha(0.35f), fontSize = (size.value * 0.42f).sp) }
}
