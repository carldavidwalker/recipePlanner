package com.dinnersorted.app.data

import android.app.Application
import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.AndroidViewModel
import org.json.JSONArray
import org.json.JSONObject
import java.time.LocalDate
import java.time.temporal.TemporalAdjusters
import kotlin.random.Random

data class Extra(val name: String, val done: Boolean)

/** Previous weeks kept for looking back. */
const val KEEP_WEEKS = 12
const val MAX_WEEKS_AHEAD = 8

/** All app state. Saved on this phone only (SharedPreferences, covered by Android Auto Backup). */
class AppViewModel(app: Application) : AndroidViewModel(app) {
    private val prefs = app.getSharedPreferences("dinner_sorted", Context.MODE_PRIVATE)
    val bundled: List<Recipe> = Repo.loadBundled(app)

    /** First day of the planning week, "Mon".."Sun". Declared before plan, which needs it to load. */
    var weekStart by mutableStateOf(prefs.getString("weekStart", "Mon") ?: "Mon"); private set

    var own by mutableStateOf(loadOwn()); private set
    var favourites by mutableStateOf(loadStrings("favs")); private set
    /** Planned meals keyed by ISO date, e.g. "2026-12-22". */
    var plan by mutableStateOf(loadPlan()); private set
    /** Ticked shopping items, keyed "<week start date>|<item key>" so each week has its own ticks. */
    var ticked by mutableStateOf(loadTicked()); private set
    var extras by mutableStateOf(loadExtras()); private set

    /** Which week the Shopping screen shows: 0 this week, 1 next week. Not saved. */
    var shopWeek by mutableIntStateOf(0)

    /** How many weeks after this one the planner shows (1 = just next week). */
    var weeksAhead by mutableIntStateOf(prefs.getInt("weeksAhead", 1).coerceIn(1, MAX_WEEKS_AHEAD)); private set

    /** Which week bars are open on the Plan screen (offsets; negative = previous weeks). Not saved. */
    var openWeeks by mutableStateOf(setOf(0))
    var showPast by mutableStateOf(false)

    /** Recipe page sections; the choice carries across recipes while the app is open. */
    var showIngredients by mutableStateOf(true)
    var showMethod by mutableStateOf(true)

    fun toggleWeek(off: Int) { openWeeks = if (off in openWeeks) openWeeks - off else openWeeks + off }

    /** Recipes page: A–Z list or grouped by cuisine, and which cuisine groups are open. Both saved. */
    var groupByCuisine by mutableStateOf(prefs.getBoolean("groupByCuisine", false)); private set
    var openCuisines by mutableStateOf(loadStrings("openCuisines")); private set
    fun chooseGroupByCuisine(v: Boolean) { groupByCuisine = v; prefs.edit().putBoolean("groupByCuisine", v).apply() }
    fun toggleCuisine(c: String) {
        openCuisines = if (c in openCuisines) openCuisines - c else openCuisines + c
        saveStrings("openCuisines", openCuisines)
    }

    // Settings
    var theme by mutableStateOf(prefs.getString("theme", "Blue") ?: "Blue"); private set
    var mode by mutableStateOf(prefs.getString("mode", "Dark") ?: "Dark"); private set
    var supermarket by mutableStateOf(prefs.getString("supermarket", "") ?: ""); private set
    var findButtons by mutableStateOf(prefs.getBoolean("findButtons", false)); private set
    var aiOn by mutableStateOf(prefs.getBoolean("aiOn", false)); private set
    var shopForAlts by mutableStateOf(prefs.getBoolean("shopForAlts", true)); private set

    val all: List<Recipe> get() = bundled + own
    fun recipe(id: String?): Recipe? = if (id == null) null else all.firstOrNull { it.id == id }

    // ---------- favourites ----------
    fun toggleFavourite(id: String) {
        favourites = if (id in favourites) favourites - id else favourites + id
        saveStrings("favs", favourites)
    }

    // ---------- weeks ----------
    /** The 7 dates of this week (offset 0) or next week (offset 1). */
    fun weekDates(offset: Int, today: LocalDate = LocalDate.now()): List<LocalDate> {
        val start = today.with(TemporalAdjusters.previousOrSame(dayOfWeek(weekStart))).plusWeeks(offset.toLong())
        return (0..6).map { start.plusDays(it.toLong()) }
    }

    /** Future weeks shown on the planner: 0 (this week) to weeksAhead. */
    val futureWeeks: IntRange get() = 0..weeksAhead

    /** Previous weeks that have at least one meal, newest first. */
    fun pastWeeks(): List<Int> = (-1 downTo -KEEP_WEEKS).filter { off -> weekDates(off).any { recipe(plan[it.toString()]?.recipeId) != null } }

    /** Meals planned from last week onwards, so random picks don't repeat recent dinners. */
    private fun recentIds(): MutableSet<String> =
        (-1..weeksAhead).flatMap { weekDates(it) }.mapNotNull { plan[it.toString()]?.recipeId }.toMutableSet()

    fun addWeek() {
        if (weeksAhead >= MAX_WEEKS_AHEAD) return
        weeksAhead++; prefs.edit().putInt("weeksAhead", weeksAhead).apply()
        openWeeks = openWeeks + weeksAhead
    }

    /** Removes the last added week (never this or next week) and its meals; returns the meals for undo. */
    fun removeLastWeek(): Map<String, PlanDay> {
        if (weeksAhead <= 1) return emptyMap()
        val removed = clearWeek(weeksAhead)
        openWeeks = openWeeks - weeksAhead
        weeksAhead--; prefs.edit().putInt("weeksAhead", weeksAhead).apply()
        if (shopWeek > weeksAhead) shopWeek = 0
        return removed
    }

    fun restoreWeek(days: Map<String, PlanDay>) { addWeek(); restore(days) }

    /** Puts a different random meal on a day (or fills an empty one), keeping its servings. */
    fun swapMeal(date: String) {
        val old = plan[date]
        val used = recentIds().apply { old?.let { add(it.recipeId) } }
        val pool = all.filter { it.id !in used }.ifEmpty { all.filter { it.id != old?.recipeId } }
        if (pool.isEmpty()) return
        plan = plan + (date to PlanDay(weightedPick(pool).id, old?.servings ?: 4)); savePlan()
    }

    /** Fills the empty days (today onwards) with random meals, favourites three times as likely. No repeats of recent meals. */
    fun populateWeek(offset: Int) {
        val today = LocalDate.now()
        val empty = weekDates(offset).filter { !it.isBefore(today) && recipe(plan[it.toString()]?.recipeId) == null }
        if (empty.isEmpty()) return
        val used = recentIds()
        var p = plan
        for (d in empty) {
            val pool = all.filter { it.id !in used }.ifEmpty { all }
            val r = weightedPick(pool)
            used += r.id
            p = p + (d.toString() to PlanDay(r.id, 4))
        }
        plan = p; savePlan()
    }

    private fun weightedPick(pool: List<Recipe>): Recipe {
        fun w(r: Recipe) = if (r.id in favourites) 3 else 1
        var x = Random.nextInt(pool.sumOf { w(it) })
        for (r in pool) { x -= w(r); if (x < 0) return r }
        return pool.last()
    }

    /** Empties a week and returns what was there, so it can be put back with [restore]. */
    fun clearWeek(offset: Int): Map<String, PlanDay> {
        val keys = weekDates(offset).map { it.toString() }.toSet()
        val removed = plan.filterKeys { it in keys }
        plan = plan - keys; savePlan()
        return removed
    }

    fun restore(days: Map<String, PlanDay>) { plan = plan + days; savePlan() }

    // ---------- plan ----------
    fun setMeal(day: String, id: String) {
        val old = plan[day]
        plan = plan + (day to PlanDay(id, old?.servings ?: 4))
        savePlan()
    }

    /** Puts a meal on a day, or takes it off if it's already there. */
    fun toggleMealOn(day: String, id: String, servings: Int) {
        if (plan[day]?.recipeId == id) { clearMeal(day); return }
        plan = plan + (day to PlanDay(id, servings.coerceIn(1, 12))); savePlan()
    }

    fun clearMeal(day: String) {
        plan = plan - day
        savePlan()
    }

    fun setServings(day: String, n: Int) {
        val d = plan[day] ?: return
        plan = plan + (day to d.copy(servings = n.coerceIn(1, 12)))
        savePlan()
    }

    // ---------- own meals ----------
    fun saveOwn(r: Recipe) {
        own = own.filter { it.id != r.id } + r
        prefs.edit().putString("own", JSONArray(own.map { Repo.toJson(it) }).toString()).apply()
    }

    fun deleteOwn(id: String) {
        own = own.filter { it.id != id }
        favourites = favourites - id
        plan = plan.filterValues { it.recipeId != id }
        prefs.edit().putString("own", JSONArray(own.map { Repo.toJson(it) }).toString()).apply()
        saveStrings("favs", favourites); savePlan()
    }

    private val aisleByName: Map<String, String> by lazy {
        bundled.flatMap { it.ingredients }.associate { it.name.lowercase() to it.aisle }
    }

    fun guessAisle(name: String): String {
        val n = name.lowercase()
        aisleByName[n]?.let { return it }
        aisleByName.entries.firstOrNull { n.contains(it.key) || it.key.contains(n) }?.let { return it.value }
        return "o"
    }

    fun newOwnId() = "own_" + System.currentTimeMillis()

    // ---------- shopping ----------
    fun shopping(): List<ShopItem> {
        data class Acc(var name: String, val unit: String, var qty: Double, val aisle: String, val meals: MutableList<String>)
        val acc = LinkedHashMap<String, Acc>()
        for (date in weekDates(shopWeek)) {
            val day = plan[date.toString()] ?: continue
            val r = recipe(day.recipeId) ?: continue
            val f = day.servings / 4.0
            for (g in r.ingredients) {
                if (g.alt && !shopForAlts) continue
                val key = g.name.lowercase() + "|" + g.unit
                val a = acc.getOrPut(key) { Acc(g.name, g.unit, 0.0, g.aisle, mutableListOf()) }
                a.qty += g.qty * f
                if (r.name !in a.meals) a.meals.add(r.name)
            }
        }
        return acc.map { (k, a) -> ShopItem(k, a.name, shopAmount(a.unit, a.qty), a.aisle, a.meals) }
            .sortedBy { it.name.lowercase() }
    }

    private fun tickPrefix() = "${weekDates(shopWeek).first()}|"

    fun isTicked(key: String) = tickPrefix() + key in ticked

    fun toggleTicked(key: String) {
        val k = tickPrefix() + key
        ticked = if (k in ticked) ticked - k else ticked + k
        saveStrings("ticked", ticked)
    }

    fun untickAll() {
        val p = tickPrefix()
        ticked = ticked.filterNot { it.startsWith(p) }.toSet(); saveStrings("ticked", ticked)
        extras = extras.map { it.copy(done = false) }; saveExtras()
    }

    fun addExtra(name: String) {
        val n = name.trim()
        if (n.isEmpty()) return
        extras = extras + Extra(n, false); saveExtras()
    }

    fun toggleExtra(i: Int) {
        extras = extras.mapIndexed { idx, e -> if (idx == i) e.copy(done = !e.done) else e }; saveExtras()
    }

    fun removeExtra(i: Int) {
        extras = extras.filterIndexed { idx, _ -> idx != i }; saveExtras()
    }

    // ---------- settings ----------
    fun chooseTheme(v: String) { theme = v; prefs.edit().putString("theme", v).apply() }
    fun chooseMode(v: String) { mode = v; prefs.edit().putString("mode", v).apply() }
    fun chooseSupermarket(v: String) {
        supermarket = v; prefs.edit().putString("supermarket", v).apply()
        if (v.isNotEmpty() && !findButtons) chooseFindButtons(true)
    }
    fun chooseFindButtons(v: Boolean) { findButtons = v; prefs.edit().putBoolean("findButtons", v).apply() }
    fun chooseAi(v: Boolean) { aiOn = v; prefs.edit().putBoolean("aiOn", v).apply() }
    fun chooseShopForAlts(v: Boolean) { shopForAlts = v; prefs.edit().putBoolean("shopForAlts", v).apply() }
    fun chooseWeekStart(v: String) { weekStart = v; prefs.edit().putString("weekStart", v).apply() }

    /** Search link for an item, or null if Find buttons are off or no supermarket is picked. */
    fun findUrl(item: String): String? {
        if (!findButtons) return null
        val s = SUPERMARKETS.firstOrNull { it.name == supermarket } ?: return null
        return s.searchUrl + java.net.URLEncoder.encode(item, "UTF-8")
    }

    // ---------- storage ----------
    private fun loadOwn(): List<Recipe> = try {
        val a = JSONArray(prefs.getString("own", "[]"))
        (0 until a.length()).map { Repo.parse(a.getJSONObject(it)) }
    } catch (e: Exception) { emptyList() }

    private fun loadStrings(k: String): Set<String> = try {
        val a = JSONArray(prefs.getString(k, "[]"))
        (0 until a.length()).map { a.getString(it) }.toSet()
    } catch (e: Exception) { emptySet() }

    private fun saveStrings(k: String, v: Set<String>) {
        prefs.edit().putString(k, JSONArray(v.toList()).toString()).apply()
    }

    /** Loads the plan, moving old "Mon".."Sun" keys onto this week's dates and dropping weeks older than KEEP_WEEKS. */
    private fun loadPlan(): Map<String, PlanDay> = try {
        val o = JSONObject(prefs.getString("plan", "{}"))
        val thisWeek = weekDates(0)
        val oldest = weekDates(-KEEP_WEEKS).first().toString()
        o.keys().asSequence().mapNotNull { k ->
            val d = o.getJSONObject(k)
            val date = if (k in DAYS) thisWeek.first { it.dayOfWeek == dayOfWeek(k) }.toString() else k
            if (date < oldest) null else date to PlanDay(d.getString("id"), d.optInt("servings", 4))
        }.toMap()
    } catch (e: Exception) { emptyMap() }

    /** Keeps only ticks for this week or later (ISO dates sort as text). */
    private fun loadTicked(): Set<String> {
        val oldest = weekDates(0).first().toString()
        return loadStrings("ticked").filter { it.contains('|') && it.substringBefore('|') >= oldest }.toSet()
    }

    private fun savePlan() {
        val o = JSONObject()
        plan.forEach { (k, v) -> o.put(k, JSONObject().put("id", v.recipeId).put("servings", v.servings)) }
        prefs.edit().putString("plan", o.toString()).apply()
    }

    private fun loadExtras(): List<Extra> = try {
        val a = JSONArray(prefs.getString("extras", "[]"))
        (0 until a.length()).map { val o = a.getJSONObject(it); Extra(o.getString("name"), o.optBoolean("done")) }
    } catch (e: Exception) { emptyList() }

    private fun saveExtras() {
        prefs.edit().putString("extras", JSONArray(extras.map { JSONObject().put("name", it.name).put("done", it.done) }).toString()).apply()
    }
}
