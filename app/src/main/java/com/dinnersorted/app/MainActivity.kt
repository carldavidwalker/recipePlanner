package com.dinnersorted.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.dinnersorted.app.data.AppViewModel
import com.dinnersorted.app.ui.DetailScreen
import com.dinnersorted.app.ui.DinnerTheme
import com.dinnersorted.app.ui.OwnMealScreen
import com.dinnersorted.app.ui.PlanScreen
import com.dinnersorted.app.ui.RecipesScreen
import com.dinnersorted.app.ui.SettingsScreen
import com.dinnersorted.app.ui.ShoppingScreen

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent { App() }
    }
}

private data class Tab(val route: String, val label: String, val icon: String)

private val TABS = listOf(
    Tab("plan", "Plan", "📅"),
    Tab("recipes", "Recipes", "🍲"),
    Tab("shop", "Shopping", "🛒"),
    Tab("settings", "Settings", "⚙️"),
)

@Composable
fun App(vm: AppViewModel = viewModel()) {
    DinnerTheme(vm.theme, vm.mode) {
        val nav = rememberNavController()
        val entry by nav.currentBackStackEntryAsState()
        val route = entry?.destination?.route
        Scaffold(
            bottomBar = {
                if (route in TABS.map { it.route }) {
                    NavigationBar {
                        TABS.forEach { t ->
                            NavigationBarItem(
                                selected = route == t.route,
                                onClick = {
                                    nav.navigate(t.route) {
                                        popUpTo("plan") { saveState = true }
                                        launchSingleTop = true
                                        restoreState = true
                                    }
                                },
                                icon = { Text(t.icon) },
                                label = { Text(t.label) },
                            )
                        }
                    }
                }
            },
        ) { pad ->
            NavHost(nav, startDestination = "plan", modifier = Modifier.padding(pad)) {
                composable("plan") { PlanScreen(vm, onOpen = { nav.navigate("recipe/$it") }, onPick = { nav.navigate("pick/$it") }) }
                composable("recipes") { RecipesScreen(vm, pickDay = null, onOpen = { nav.navigate("recipe/$it") }, onNewOwn = { nav.navigate("own/new") }, onBack = {}) }
                composable("shop") { ShoppingScreen(vm, onOpen = { nav.navigate("recipe/$it") }) }
                composable("settings") { SettingsScreen(vm) }
                composable(
                    "pick/{day}",
                    arguments = listOf(navArgument("day") { type = NavType.StringType }),
                ) { e ->
                    val day = e.arguments?.getString("day") ?: "Mon"
                    RecipesScreen(
                        vm, pickDay = day,
                        onOpen = { id -> vm.setMeal(day, id); nav.popBackStack() },
                        onNewOwn = { nav.navigate("own/new") },
                        onBack = { nav.popBackStack() },
                    )
                }
                composable(
                    "recipe/{id}",
                    arguments = listOf(navArgument("id") { type = NavType.StringType }),
                ) { e ->
                    DetailScreen(
                        vm, e.arguments?.getString("id") ?: "",
                        onBack = { nav.popBackStack() },
                        onEdit = { nav.navigate("own/$it") },
                    )
                }
                composable(
                    "own/{id}",
                    arguments = listOf(navArgument("id") { type = NavType.StringType }),
                ) { e ->
                    OwnMealScreen(vm, e.arguments?.getString("id") ?: "new", onDone = { nav.popBackStack() })
                }
            }
        }
    }
}
