package com.dinnersorted.app.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.dinnersorted.app.data.AppViewModel
import com.dinnersorted.app.data.Recipe
import com.dinnersorted.app.data.mediumDay
import com.dinnersorted.app.data.recipeAmount
import com.dinnersorted.app.data.weekLabel
import com.dinnersorted.app.data.weekRange
import java.time.LocalDate
import java.time.format.TextStyle
import java.util.Locale

@Composable
fun DetailScreen(vm: AppViewModel, id: String, onBack: () -> Unit, onEdit: (String) -> Unit) {
    val r = vm.recipe(id)
    if (r == null) {
        Page("Recipe", onBack = onBack) { Text("This meal can't be found.", Modifier.padding(20.dp)) }
        return
    }
    val cs = MaterialTheme.colorScheme
    val firstDay = vm.weekDates(0).first()
    val plannedOn = vm.plan.filter { it.value.recipeId == id && it.key >= firstDay.toString() }.keys.sorted().map { LocalDate.parse(it) }
    var servings by remember(id) { mutableIntStateOf(plannedOn.firstOrNull()?.let { vm.plan[it.toString()]?.servings } ?: 4) }
    var planSheet by remember { mutableStateOf(false) }
    val factor = servings / 4.0
    val isFav = id in vm.favourites
    val stepMinutes = r.steps.sumOf { it.minutes }

    Page(
        "", onBack = onBack,
        glowColour = artColours(r.id).first, glowHeight = 420.dp,
        actions = {
            RoundIcon(
                if (isFav) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                if (isFav) "Remove from favourites" else "Add to favourites",
                { vm.toggleFavourite(id) },
                tint = if (isFav) cs.primary else cs.onSurface,
            )
        },
    ) {
        LazyColumn(Modifier.weight(1f), contentPadding = PaddingValues(start = 20.dp, end = 20.dp, bottom = 24.dp)) {
            item {
                Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Box(Modifier.fillMaxWidth().padding(vertical = 8.dp), contentAlignment = Alignment.Center) { MealTile(r.name, r.id, 200.dp) }
                    Text(r.name, fontSize = 26.sp, fontWeight = FontWeight.Black, letterSpacing = (-0.5).sp, lineHeight = 30.sp)
                    Meta(metaLine(vm, r))
                }
            }
            item {
                Row(
                    Modifier.fillMaxWidth().padding(top = 16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Text("Serves", fontSize = 15.sp, color = cs.onSurfaceVariant)
                    PillButton("−", { servings = (servings - 1).coerceAtLeast(1) })
                    Text("$servings", fontWeight = FontWeight.Bold, fontSize = 17.sp)
                    PillButton("+", { servings = (servings + 1).coerceAtMost(12) })
                    Spacer(Modifier.weight(1f))
                    if (plannedOn.isEmpty()) PrimaryButton("Add to plan", { planSheet = true }, small = true)
                    else PillButton("✓ On plan · ${plannedOn.size}", { planSheet = true })
                }
                if (plannedOn.isNotEmpty()) Meta(
                    "On your plan: " + plannedOn.joinToString(", ") { mediumDay(it) },
                    Modifier.padding(top = 10.dp), maxLines = 2,
                )
            }
            if (r.vegAlt != null) item {
                Text(
                    "Veggie alternative: ${r.vegAlt}",
                    Modifier.padding(top = 16.dp), fontSize = 15.sp, color = cs.onSurfaceVariant,
                )
            } else if (r.hasMeat && !r.noAlt) item {
                Meta("Contains meat. No veggie alternative noted.", Modifier.padding(top = 16.dp))
            }
            item {
                SectionHeader("Ingredients", "${r.ingredients.size} items", vm.showIngredients) { vm.showIngredients = !vm.showIngredients }
            }
            if (vm.showIngredients) items(r.ingredients) { g ->
                Row(Modifier.fillMaxWidth().padding(vertical = 7.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text(g.name + if (g.alt) "  (veggie alternative)" else "", Modifier.weight(1f), fontSize = 15.sp)
                    Text(recipeAmount(g.unit, g.qty * factor), color = cs.onSurfaceVariant, fontSize = 15.sp)
                }
            }
            item {
                SectionHeader(
                    "Method",
                    "${r.steps.size} steps" + if (stepMinutes > 0) "  •  about $stepMinutes min" else "",
                    vm.showMethod,
                ) { vm.showMethod = !vm.showMethod }
            }
            if (vm.showMethod) items(r.steps.size) { i ->
                val s = r.steps[i]
                Row(Modifier.padding(vertical = 8.dp)) {
                    Text("${i + 1}", Modifier.width(32.dp), fontWeight = FontWeight.Black, fontSize = 18.sp, color = cs.primary)
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(s.text, fontSize = 15.sp, lineHeight = 21.sp)
                        if (s.minutes > 0) Meta("about ${s.minutes} min")
                    }
                }
            }
            if (r.own) item {
                PillButton("Edit my meal", { onEdit(r.id) }, Modifier.padding(top = 16.dp))
            }
        }
    }

    if (planSheet) PlanSheet(vm, r, servings) { planSheet = false }
}

/** Tappable section title with a count and an open/close arrow. */
@Composable
private fun SectionHeader(title: String, meta: String, open: Boolean, onToggle: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().padding(top = 12.dp).clip(RoundedCornerShape(8.dp)).clickable(onClick = onToggle).padding(vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Text(title, fontSize = 20.sp, fontWeight = FontWeight.Bold, letterSpacing = (-0.3).sp)
            Meta(meta)
        }
        Chevron(open, title)
    }
}

/** Bottom sheet: one row of 7 days per week. Tap a day to put this meal on it, tap again to take it off. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun PlanSheet(vm: AppViewModel, r: Recipe, servings: Int, onClose: () -> Unit) {
    val cs = MaterialTheme.colorScheme
    val today = LocalDate.now()
    ModalBottomSheet(
        onDismissRequest = onClose,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = cs.surfaceContainer,
    ) {
        Column(
            Modifier.verticalScroll(rememberScrollState()).padding(horizontal = 20.dp).padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Text("Add to the plan", fontSize = 20.sp, fontWeight = FontWeight.Bold)
            Meta("Tap a day to add ${r.name}. Tap it again to take it off. A dot means another meal is already on that day.", maxLines = 3)
            for (off in vm.futureWeeks) {
                val dates = vm.weekDates(off, today)
                Meta(weekLabel(off) + "  •  " + weekRange(dates), Modifier.padding(top = 6.dp))
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    dates.forEach { date ->
                        val key = date.toString()
                        val current = vm.plan[key]?.recipeId
                        DayCell(
                            Modifier.weight(1f), date,
                            on = current == r.id,
                            taken = current != null && current != r.id && vm.recipe(current) != null,
                            past = date.isBefore(today),
                        ) { vm.toggleMealOn(key, r.id, servings) }
                    }
                }
            }
            PrimaryButton("Done", onClose, Modifier.padding(top = 10.dp), wide = true)
        }
    }
}

@Composable
private fun DayCell(modifier: Modifier, date: LocalDate, on: Boolean, taken: Boolean, past: Boolean, onClick: () -> Unit) {
    val cs = MaterialTheme.colorScheme
    val fg = if (on) cs.onPrimary else cs.onSurface
    Column(
        modifier.alpha(if (past && !on) 0.45f else 1f)
            .clip(RoundedCornerShape(10.dp)).background(if (on) cs.primary else cs.surfaceVariant)
            .clickable(onClick = onClick).padding(vertical = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        Text(date.dayOfWeek.getDisplayName(TextStyle.SHORT, Locale.UK), fontSize = 11.sp, color = fg)
        Text("${date.dayOfMonth}", fontSize = 17.sp, fontWeight = FontWeight.Bold, color = fg)
        Box(Modifier.size(5.dp).clip(CircleShape).background(if (taken) cs.onSurfaceVariant else Color.Transparent))
    }
}
