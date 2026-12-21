package com.dinnersorted.app.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.dinnersorted.app.data.AppViewModel
import com.dinnersorted.app.data.Ingredient
import com.dinnersorted.app.data.Recipe
import com.dinnersorted.app.data.Step
import com.dinnersorted.app.data.parseIngredientLine

private fun ingredientText(g: Ingredient): String {
    val q = if (g.qty == g.qty.toLong().toDouble()) g.qty.toLong().toString() else g.qty.toString()
    return listOf(q, g.unit, g.name).filter { it.isNotEmpty() }.joinToString(" ")
}

@Composable
private fun CheckRow(label: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    val cs = MaterialTheme.colorScheme
    Row(Modifier.fillMaxWidth().clickable { onChange(!checked) }, verticalAlignment = Alignment.CenterVertically) {
        Checkbox(
            checked, onChange,
            colors = CheckboxDefaults.colors(checkedColor = cs.primary, checkmarkColor = cs.onPrimary, uncheckedColor = cs.outline),
        )
        Text(label, fontSize = 15.sp)
    }
}

/** Add or edit your own meal. id = "new" for a new one. */
@Composable
fun OwnMealScreen(vm: AppViewModel, id: String, onDone: () -> Unit) {
    val existing = vm.own.firstOrNull { it.id == id }
    var name by remember { mutableStateOf(existing?.name ?: "") }
    var minutes by remember { mutableStateOf(existing?.minutes?.toString() ?: "30") }
    var ingredients by remember { mutableStateOf(existing?.ingredients?.filter { !it.alt }?.joinToString("\n") { ingredientText(it) } ?: "") }
    var method by remember { mutableStateOf(existing?.steps?.joinToString("\n") { it.text } ?: "") }
    var hasMeat by remember { mutableStateOf(existing?.hasMeat ?: false) }
    var noAlt by remember { mutableStateOf(existing?.noAlt ?: false) }
    var vegAlt by remember { mutableStateOf(existing?.vegAlt ?: "") }
    var quick by remember { mutableStateOf(existing?.tags?.contains("q") ?: false) }

    Page(if (existing == null) "Add your own meal" else "Edit my meal", onBack = onDone) {
        Column(
            Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(horizontal = 20.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            AppTextField(name, { name = it }, "e.g. Chicken fajitas", label = "Meal name")
            AppTextField(
                minutes, { minutes = it.filter(Char::isDigit) }, "30", label = "Minutes",
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            )
            AppTextField(
                ingredients, { ingredients = it }, "300 g beef mince\n2 onions\n1 tin chopped tomatoes",
                label = "Ingredients for 4, one per line", singleLine = false, minLines = 5,
            )
            AppTextField(method, { method = it }, "One step per line", label = "Method", singleLine = false, minLines = 5)
            Column {
                CheckRow("Quick meal", quick) { quick = it }
                CheckRow("Contains meat", hasMeat) { hasMeat = it }
                if (hasMeat) CheckRow("Meat on purpose, no veggie alternative", noAlt) { noAlt = it }
            }
            if (hasMeat && !noAlt) AppTextField(vegAlt, { vegAlt = it }, "e.g. Quorn mince", label = "Veggie alternative (optional)")
            Row(
                Modifier.padding(top = 8.dp, bottom = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                PrimaryButton(
                    "Save",
                    enabled = name.isNotBlank(),
                    onClick = {
                        val ing = ingredients.lines().mapNotNull { parseIngredientLine(it, vm::guessAisle) }
                        val steps = method.lines().map { it.trim() }.filter { it.isNotEmpty() }.map { Step(it, 0) }
                        vm.saveOwn(
                            Recipe(
                                id = existing?.id ?: vm.newOwnId(),
                                name = name.trim(),
                                minutes = minutes.toIntOrNull() ?: 0,
                                tags = if (quick) setOf("q") else emptySet(),
                                vegAlt = if (hasMeat && !noAlt) vegAlt.trim().ifBlank { null } else null,
                                hasMeat = hasMeat, noAlt = hasMeat && noAlt,
                                salmon = ing.any { it.name.contains("salmon", ignoreCase = true) },
                                ingredients = ing, steps = steps, own = true,
                            ),
                        )
                        onDone()
                    },
                )
                if (existing != null) PillButton("Delete", { vm.deleteOwn(existing.id); onDone() })
            }
        }
    }
}
