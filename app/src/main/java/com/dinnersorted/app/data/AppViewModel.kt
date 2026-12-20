package com.dinnersorted.app.data

import android.app.Application
import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.AndroidViewModel
import org.json.JSONArray
import org.json.JSONObject

data class Extra(val name: String, val done: Boolean)

/** All app state. Saved on this phone only (SharedPreferences, covered by Android Auto Backup). */
class AppViewModel(app: Application) : AndroidViewModel(app) {
    private val prefs = app.getSharedPreferences("dinner_sorted", Context.MODE_PRIVATE)
    val bundled: List<Recipe> = Repo.loadBundled(app)

    var own by mutableStateOf(loadOwn()); private set
    var favourites by mutableStateOf(loadStrings("favs")); private set
    var plan by mutableStateOf(loadPlan()); private set
    var ticked by mutableStateOf(loadStrings("ticked")); private set
    var extras by mutableStateOf(loadExtras()); private set

    // Settings
    var theme by mutableStateOf(prefs.getString("theme", "Sunshine") ?: "Sunshine"); private set
    var mode by mutableStateOf(prefs.getString("mode", "System") ?: "System"); private set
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

    // ---------- plan ----------
    fun setMeal(day: String, id: String) {
        val old = plan[day]
        plan = plan + (day to PlanDay(id, old?.servings ?: 4))
        savePlan()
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

    fun newWeek() {
        plan = emptyMap(); ticked = emptySet(); extras = emptyList()
        savePlan(); saveStrings("ticked", ticked); saveExtras()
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
        for ((_, day) in plan) {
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

    fun toggleTicked(key: String) {
        ticked = if (key in ticked) ticked - key else ticked + key
        saveStrings("ticked", ticked)
    }

    fun untickAll() {
        ticked = emptySet(); saveStrings("ticked", ticked)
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

    private fun loadPlan(): Map<String, PlanDay> = try {
        val o = JSONObject(prefs.getString("plan", "{}"))
        o.keys().asSequence().associateWith { k ->
            val d = o.getJSONObject(k); PlanDay(d.getString("id"), d.optInt("servings", 4))
        }
    } catch (e: Exception) { emptyMap() }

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
