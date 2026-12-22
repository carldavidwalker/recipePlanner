package com.dinnersorted.app.ui

import androidx.compose.animation.core.animate
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.draggable
import androidx.compose.foundation.gestures.rememberDraggableState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.dinnersorted.app.data.AppViewModel
import com.dinnersorted.app.data.MAX_WEEKS_AHEAD
import com.dinnersorted.app.data.PlanDay
import com.dinnersorted.app.data.longDay
import com.dinnersorted.app.data.shortDay
import com.dinnersorted.app.data.weekLabel
import com.dinnersorted.app.data.weekRange
import kotlinx.coroutines.launch
import java.time.LocalDate
import kotlin.math.roundToInt

/**
 * Weeks as collapsible bars: this week, next week and any added weeks, then an "Add a week" button,
 * then previous weeks (read only). A week moves into Previous weeks by itself when it ends.
 */
@Composable
fun PlanScreen(vm: AppViewModel, onOpen: (String) -> Unit, onPick: (day: String, search: Boolean) -> Unit, onShop: (Int) -> Unit) {
    val snack = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    val today = LocalDate.now()
    val past = vm.pastWeeks()

    fun undoable(message: String, removed: Map<String, PlanDay>, undo: (Map<String, PlanDay>) -> Unit) {
        scope.launch {
            snack.currentSnackbarData?.dismiss()
            if (snack.showSnackbar(message, "Undo", duration = SnackbarDuration.Long) == SnackbarResult.ActionPerformed) undo(removed)
        }
    }

    Box(Modifier.fillMaxSize()) {
        Page("Plan") {
            LazyColumn(Modifier.weight(1f), contentPadding = PaddingValues(bottom = 16.dp)) {
                for (off in vm.futureWeeks) {
                    val dates = vm.weekDates(off, today)
                    val open = off in vm.openWeeks
                    item(key = "week$off") {
                        WeekBar(vm, off, dates, today, open, onToggle = { vm.toggleWeek(off) }) {
                            val recipes = dates.map { vm.recipe(vm.plan[it.toString()]?.recipeId) }
                            val canFill = dates.indices.any { recipes[it] == null && !dates[it].isBefore(today) }
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                                if (canFill) PrimaryButton("Populate week", { vm.populateWeek(off) }, small = true)
                                if (recipes.any { it != null }) PillButton("Clear week", {
                                    val removed = vm.clearWeek(off)
                                    if (removed.isNotEmpty()) undoable("${weekLabel(off)} cleared", removed) { vm.restore(it) }
                                })
                                if (off >= 2 && off == vm.weeksAhead) PillButton("Remove week", {
                                    val removed = vm.removeLastWeek()
                                    undoable("Week removed", removed) { vm.restoreWeek(it) }
                                })
                            }
                            Meta("Tip: swipe a day to the right for a different meal.", maxLines = 2)
                        }
                    }
                    if (open) {
                        items(dates, key = { it.toString() }) { d ->
                            SwipeToSwap({ vm.swapMeal(d.toString()) }) { DayRow(vm, d, d == today, dates, onOpen, onPick) }
                        }
                        item(key = "shop$off") {
                            PrimaryButton("Shopping list", { onShop(off) }, Modifier.padding(horizontal = 20.dp, vertical = 12.dp), wide = true)
                        }
                    }
                }
                if (vm.weeksAhead < MAX_WEEKS_AHEAD) item(key = "add") {
                    Box(Modifier.fillMaxWidth().padding(vertical = 8.dp), contentAlignment = Alignment.Center) {
                        PillButton("+  Add a week", { vm.addWeek() })
                    }
                }
                if (past.isNotEmpty()) {
                    item(key = "pastHeader") {
                        Row(
                            Modifier.fillMaxWidth().clickable { vm.showPast = !vm.showPast }.padding(horizontal = 20.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column(Modifier.weight(1f)) {
                                Text("Previous weeks", fontSize = 20.sp, fontWeight = FontWeight.Bold, letterSpacing = (-0.3).sp)
                                Meta("${past.size} week${if (past.size == 1) "" else "s"} to look back on")
                            }
                            Chevron(vm.showPast, "Previous weeks")
                        }
                    }
                    if (vm.showPast) for (off in past) {
                        val dates = vm.weekDates(off, today)
                        val open = off in vm.openWeeks
                        item(key = "week$off") { WeekBar(vm, off, dates, today, open, onToggle = { vm.toggleWeek(off) }) }
                        if (open) items(dates.filter { vm.recipe(vm.plan[it.toString()]?.recipeId) != null }, key = { it.toString() }) { d ->
                            val r = vm.recipe(vm.plan[d.toString()]?.recipeId)!!
                            ListRow(r.name, "${r.minutes} min", overline = longDay(d), onClick = { onOpen(r.id) }, leading = { MealTile(r.name, r.id) })
                        }
                    }
                }
            }
        }
        SnackbarHost(snack, Modifier.align(Alignment.BottomCenter).padding(16.dp))
    }
}

/** A week's bar. Tap to open or close. Closed, it shows a tile per day; open, it shows [actions]. */
@Composable
private fun WeekBar(
    vm: AppViewModel,
    off: Int,
    dates: List<LocalDate>,
    today: LocalDate,
    expanded: Boolean,
    onToggle: () -> Unit,
    actions: (@Composable () -> Unit)? = null,
) {
    val cs = MaterialTheme.colorScheme
    val recipes = dates.map { vm.recipe(vm.plan[it.toString()]?.recipeId) }
    val planned = recipes.count { it != null }
    val isPast = dates.last().isBefore(today)

    Column(
        Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 6.dp)
            .clip(RoundedCornerShape(14.dp)).background(cs.surfaceVariant)
            .clickable(onClick = onToggle)
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(weekLabel(off), fontSize = 20.sp, fontWeight = FontWeight.Bold, letterSpacing = (-0.3).sp)
                Meta(weekRange(dates))
            }
            Chevron(expanded, weekLabel(off))
        }
        if (!isPast) {
            Meta(if (planned == 7) "Week sorted 🎉" else "$planned of 7 dinners planned")
            SlimProgress(planned / 7f)
        }
        if (expanded && actions != null) actions()
        if (!expanded) Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            recipes.forEach { r -> if (r != null) MealTile(r.name, r.id, 36.dp) else EmptyTile(36.dp) }
        }
    }
}

/** Drag a row to the right past the line and let go to swap its meal. */
@Composable
private fun SwipeToSwap(onSwap: () -> Unit, content: @Composable () -> Unit) {
    val cs = MaterialTheme.colorScheme
    val haptic = LocalHapticFeedback.current
    val density = LocalDensity.current
    val max = with(density) { 180.dp.toPx() }
    val trigger = with(density) { 110.dp.toPx() }
    var dx by remember { mutableFloatStateOf(0f) }
    val armed = dx >= trigger

    Box(Modifier.fillMaxWidth()) {
        if (dx > 0f) Row(
            Modifier.matchParentSize().background(if (armed) cs.primary else cs.surfaceVariant).padding(horizontal = 24.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            val tint = if (armed) cs.onPrimary else cs.onSurface
            Icon(Icons.Rounded.Refresh, null, tint = tint)
            Text("Swap", color = tint, fontWeight = FontWeight.Bold)
        }
        Box(
            Modifier.offset { IntOffset(dx.roundToInt(), 0) }
                .then(if (dx > 0f) Modifier.background(cs.background) else Modifier)
                .draggable(
                    rememberDraggableState { d ->
                        val was = dx >= trigger
                        dx = (dx + d).coerceIn(0f, max)
                        if (!was && dx >= trigger) haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                    },
                    Orientation.Horizontal,
                    onDragStopped = {
                        if (dx >= trigger) onSwap()
                        animate(dx, 0f) { v, _ -> dx = v }
                    },
                ),
        ) { content() }
    }
}

@Composable
private fun DayRow(
    vm: AppViewModel,
    date: LocalDate,
    isToday: Boolean,
    week: List<LocalDate>,
    onOpen: (String) -> Unit,
    onPick: (day: String, search: Boolean) -> Unit,
) {
    val day = date.toString()
    val label = longDay(date) + if (isToday) "  •  Today" else ""
    val pd = vm.plan[day]
    val r = vm.recipe(pd?.recipeId)
    val cs = MaterialTheme.colorScheme
    if (r == null || pd == null) {
        ListRow(
            title = "Nothing planned",
            meta = "Tap to choose a meal",
            overline = label,
            titleColor = cs.onSurfaceVariant,
            onClick = { onPick(day, false) },
            leading = { EmptyTile() },
        ) { RoundIcon(Icons.Rounded.Add, "Choose a meal for ${longDay(date)}", { onPick(day, false) }, outlined = true, size = 36.dp, tint = cs.onSurfaceVariant) }
        return
    }
    val salmonToo = if (r.salmon) week.filter { it != date && vm.recipe(vm.plan[it.toString()]?.recipeId)?.salmon == true } else emptyList()
    var menu by remember { mutableStateOf(false) }
    ListRow(
        title = r.name,
        meta = "${r.minutes} min  •  Serves ${pd.servings}" +
            if (salmonToo.isNotEmpty()) "  •  Salmon also ${salmonToo.joinToString(", ") { shortDay(it) }}" else "",
        overline = label,
        onClick = { onOpen(r.id) },
        leading = { MealTile(r.name, r.id) },
    ) {
        Box {
            RoundIcon(Icons.Rounded.MoreVert, "Options for ${longDay(date)}", { menu = true }, tint = cs.onSurfaceVariant)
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
                    text = { Text("Swap for a random meal") },
                    leadingIcon = { Icon(Icons.Rounded.Refresh, null) },
                    onClick = { menu = false; vm.swapMeal(day) },
                )
                DropdownMenuItem(
                    text = { Text("Search for a meal") },
                    leadingIcon = { Icon(Icons.Rounded.Search, null) },
                    onClick = { menu = false; onPick(day, true) },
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
