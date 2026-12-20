package com.dinnersorted.app.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.layout.Column
import androidx.compose.ui.unit.dp
import com.dinnersorted.app.data.AppViewModel
import com.dinnersorted.app.data.Ingredient
import com.dinnersorted.app.data.Recipe
import com.dinnersorted.app.data.Step
import com.dinnersorted.app.data.parseIngredientLine

private fun ingredientText(g: Ingredient): String {
    val q = if (g.qty == g.qty.toLong().toDouble()) g.qty.toLong().toString() else g.qty.toString()
    return listOf(q, g.unit, g.name).filter { it.isNotEmpty() }.joinToString(" ")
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
            Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            OutlinedTextField(name, { name = it }, label = { Text("Meal name") }, singleLine = true, modifier = Modifier.fillMaxWidth())
            OutlinedTextField(
                minutes, { minutes = it.filter(Char::isDigit) }, label = { Text("Minutes") }, singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), modifier = Modifier.fillMaxWidth(),
            )
            OutlinedTextField(
                ingredients, { ingredients = it },
                label = { Text("Ingredients for 4, one per line") },
                supportingText = { Text("e.g. 300 g beef mince, 2 onions, 1 tin chopped tomatoes") },
                minLines = 5, modifier = Modifier.fillMaxWidth(),
            )
            OutlinedTextField(
                method, { method = it },
                label = { Text("Method, one step per line") },
                minLines = 5, modifier = Modifier.fillMaxWidth(),
            )
            Row(verticalAlignment = Alignment.CenterVertically) {
                Checkbox(quick, { quick = it }); Text("Quick meal")
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                Checkbox(hasMeat, { hasMeat = it }); Text("Contains meat")
            }
            if (hasMeat) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Checkbox(noAlt, { noAlt = it }); Text("Meat on purpose, no veggie alternative")
                }
                if (!noAlt) {
                    OutlinedTextField(
                        vegAlt, { vegAlt = it }, label = { Text("Veggie alternative (optional)") },
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                ChunkyButton(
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
                if (existing != null) OutlinedButton(onClick = { vm.deleteOwn(existing.id); onDone() }) { Text("Delete") }
            }
        }
    }
}
