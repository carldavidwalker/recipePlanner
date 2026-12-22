package com.dinnersorted.app.data

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject
import kotlin.math.ceil
import kotlin.math.max
import kotlin.math.roundToInt

data class Ingredient(
    val name: String,
    val qty: Double,
    val unit: String,
    val aisle: String,
    val alt: Boolean = false, // only needed for the vegetarian alternative
)

data class Step(val text: String, val minutes: Int)

data class Recipe(
    val id: String,
    val name: String,
    val minutes: Int,
    val tags: Set<String>, // r = reheats well, q = quick, f = family dinner
    val vegAlt: String?, // text describing the vegetarian alternative, if any
    val hasMeat: Boolean,
    val noAlt: Boolean, // meat on purpose, no alternative wanted
    val salmon: Boolean,
    val ingredients: List<Ingredient>,
    val steps: List<Step>,
    val own: Boolean = false,
    val cuisine: String = "", // code from CUISINES; blank for the user's own meals
)

/** Cuisine groups for the Recipes page, in display order. */
val CUISINES = listOf(
    "br" to "British & Irish", "it" to "Italian", "in" to "Indian", "ea" to "East & South-East Asian",
    "mx" to "Mexican", "me" to "Mediterranean & Middle East", "eu" to "French & European",
    "am" to "American", "wo" to "Caribbean & African",
)

val TAG_LABELS = mapOf("q" to "Quick", "r" to "Reheats well", "f" to "Family dinner")

val AISLES = listOf("v", "m", "f", "c", "b", "t", "z", "l", "o", "s")
val AISLE_NAMES = mapOf(
    "v" to "Fruit & veg", "m" to "Meat", "f" to "Fish", "c" to "Fridge", "b" to "Bread & wraps",
    "t" to "Cupboard", "z" to "Freezer", "l" to "Lunchbox & snacks", "o" to "Other",
    "s" to "Cupboard check (staples)",
)

val DAYS = listOf("Mon", "Tue", "Wed", "Thu", "Fri", "Sat", "Sun")
val DAY_NAMES = mapOf(
    "Mon" to "Monday", "Tue" to "Tuesday", "Wed" to "Wednesday", "Thu" to "Thursday", "Fri" to "Friday", "Sat" to "Saturday", "Sun" to "Sunday",
)

data class PlanDay(val recipeId: String, val servings: Int)

/** "This week", "Next week", "In 3 weeks", "Last week", "3 weeks ago". */
fun weekLabel(off: Int) = when {
    off == 0 -> "This week"
    off == 1 -> "Next week"
    off > 1 -> "In $off weeks"
    off == -1 -> "Last week"
    else -> "${-off} weeks ago"
}

/** "Mon".."Sun" to java.time.DayOfWeek (DAYS is in the same order). */
fun dayOfWeek(code: String): java.time.DayOfWeek = java.time.DayOfWeek.entries[DAYS.indexOf(code).coerceAtLeast(0)]

private fun fmt(d: java.time.LocalDate, p: String) = d.format(java.time.format.DateTimeFormatter.ofPattern(p, java.util.Locale.UK))

/** "Tuesday 22 Dec" */
fun longDay(d: java.time.LocalDate) = fmt(d, "EEEE d MMM")

/** "Tue 22" */
fun shortDay(d: java.time.LocalDate) = fmt(d, "EEE d")

/** "Tue 22 Dec" */
fun mediumDay(d: java.time.LocalDate) = fmt(d, "EEE d MMM")

/** "21–27 Dec" or "29 Dec – 4 Jan" */
fun weekRange(ds: List<java.time.LocalDate>): String {
    val a = ds.first(); val b = ds.last()
    return if (a.month == b.month) "${a.dayOfMonth}–${fmt(b, "d MMM")}" else "${fmt(a, "d MMM")} – ${fmt(b, "d MMM")}"
}

data class ShopItem(val key: String, val name: String, val amount: String, val aisle: String, val meals: List<String>)

data class Supermarket(val name: String, val searchUrl: String)

val SUPERMARKETS = listOf(
    Supermarket("Tesco", "https://www.tesco.com/groceries/en-GB/search?query="),
    Supermarket("Sainsbury's", "https://www.sainsburys.co.uk/gol-ui/SearchResults/"),
    Supermarket("Asda", "https://groceries.asda.com/search/"),
    Supermarket("Morrisons", "https://groceries.morrisons.com/search?entry="),
    Supermarket("Waitrose", "https://www.waitrose.com/ecom/shop/search?searchTerm="),
    Supermarket("Ocado", "https://www.ocado.com/search?entry="),
)

object Repo {
    fun parse(o: JSONObject): Recipe {
        val ing = o.getJSONArray("ingredients")
        val st = o.getJSONArray("steps")
        val tg = o.optJSONArray("tags") ?: JSONArray()
        return Recipe(
            id = o.getString("id"),
            name = o.getString("name"),
            minutes = o.optInt("minutes", 0),
            tags = (0 until tg.length()).map { tg.getString(it) }.toSet(),
            vegAlt = if (o.isNull("vegAlt")) null else o.optString("vegAlt").ifBlank { null },
            hasMeat = o.optBoolean("hasMeat", false),
            noAlt = o.optBoolean("noAlt", false),
            salmon = o.optBoolean("salmon", false),
            ingredients = (0 until ing.length()).map {
                val g = ing.getJSONObject(it)
                Ingredient(g.getString("name"), g.optDouble("qty", 1.0), g.optString("unit", ""), g.optString("aisle", "o"), g.optBoolean("alt", false))
            },
            steps = (0 until st.length()).map {
                val s = st.getJSONObject(it)
                Step(s.getString("text"), s.optInt("minutes", 0))
            },
            own = o.optBoolean("own", false),
            cuisine = o.optString("cuisine", ""),
        )
    }

    fun toJson(r: Recipe): JSONObject = JSONObject().apply {
        put("id", r.id); put("name", r.name); put("minutes", r.minutes)
        put("tags", JSONArray(r.tags.toList()))
        put("vegAlt", r.vegAlt ?: JSONObject.NULL)
        put("hasMeat", r.hasMeat); put("noAlt", r.noAlt); put("salmon", r.salmon); put("own", r.own); put("cuisine", r.cuisine)
        put("ingredients", JSONArray(r.ingredients.map {
            JSONObject().put("name", it.name).put("qty", it.qty).put("unit", it.unit).put("aisle", it.aisle).put("alt", it.alt)
        }))
        put("steps", JSONArray(r.steps.map { JSONObject().put("text", it.text).put("minutes", it.minutes) }))
    }

    fun loadBundled(c: Context): List<Recipe> {
        val text = c.assets.open("recipes.json").bufferedReader().use { it.readText() }
        val a = JSONArray(text)
        return (0 until a.length()).map { parse(a.getJSONObject(it)) }
    }
}

/** Turns "300 g beef mince" or "2 onions" into an ingredient. Aisle is guessed from the bundled recipes. */
private val LINE = Regex("^(\\d+(?:\\.\\d+)?)\\s*(?:(g|kg|ml|l|tins?|jars?|packs?|bunch|tubs?|bags?|punnets?|bottles?)\\b)?\\s*(.*)$", RegexOption.IGNORE_CASE)

fun parseIngredientLine(line: String, aisleGuess: (String) -> String): Ingredient? {
    val t = line.trim()
    if (t.isEmpty()) return null
    val m = LINE.matchEntire(t)
    return if (m != null && m.groupValues[3].isNotBlank()) {
        var unit = m.groupValues[2].lowercase()
        if (unit.length > 2 && unit.endsWith("s")) unit = unit.dropLast(1)
        val name = m.groupValues[3].trim().replaceFirstChar { it.uppercase() }
        Ingredient(name, m.groupValues[1].toDouble(), unit, aisleGuess(name))
    } else {
        val name = t.replaceFirstChar { it.uppercase() }
        Ingredient(name, 1.0, "", aisleGuess(name))
    }
}

private val PLURALS = mapOf(
    "tin" to "tins", "jar" to "jars", "pack" to "packs", "bunch" to "bunches", "tube" to "tubes", "tub" to "tubs",
    "bag" to "bags", "punnet" to "punnets", "sachet" to "sachets", "bottle" to "bottles", "multipack" to "multipacks",
)

private fun trimNum(d: Double): String = if (d == d.toLong().toDouble()) d.toLong().toString() else "%.1f".format(d).trimEnd('0').trimEnd('.')

/** Shopping-list amount: whole packs, grams and ml rounded up to the nearest 25. */
fun shopAmount(unit: String, q: Double): String {
    if (unit == "g" || unit == "ml") {
        val v = (ceil(q / 25 - 1e-9) * 25).toInt()
        return if (v >= 1000) trimNum(v / 1000.0) + (if (unit == "g") " kg" else " litres") else "$v $unit"
    }
    val v = max(1, ceil(q - 1e-9).toInt())
    return if (unit.isEmpty()) "$v" else "$v ${if (v > 1) PLURALS[unit] ?: (unit + "s") else unit}"
}

/** Recipe-screen amount, scaled: easy to read, e.g. ½ or 2. */
fun recipeAmount(unit: String, q: Double): String {
    if (unit == "g" || unit == "ml") {
        val v = (q / 5).roundToInt() * 5
        return if (v >= 1000) trimNum(v / 1000.0) + (if (unit == "g") " kg" else " litres") else "$v $unit"
    }
    val whole = q.toInt()
    val frac = q - whole
    val f = when {
        frac < 0.125 -> ""
        frac < 0.375 -> "¼"
        frac < 0.625 -> "½"
        frac < 0.875 -> "¾"
        else -> ""
    }
    val n = if (frac >= 0.875) whole + 1 else whole
    val num = when {
        n == 0 && f.isNotEmpty() -> f
        f.isNotEmpty() -> "$n$f"
        n == 0 -> "1"
        else -> "$n"
    }
    val shown = if (unit.isEmpty()) num else "$num ${if (q > 1.0) PLURALS[unit] ?: (unit + "s") else unit}"
    return shown
}
