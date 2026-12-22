package com.dinnersorted.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.DateRange
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.ShoppingCart
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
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

private data class Tab(val route: String, val label: String, val icon: ImageVector)

private val TABS = listOf(
    Tab("plan", "Plan", Icons.Rounded.DateRange),
    Tab("recipes", "Recipes", Icons.Rounded.Search),
    Tab("shop", "Shopping", Icons.Rounded.ShoppingCart),
    Tab("settings", "Settings", Icons.Rounded.Settings),
)

@Composable
fun App(vm: AppViewModel = viewModel()) {
    DinnerTheme(vm.theme, vm.mode) {
        val nav = rememberNavController()
        val entry by nav.currentBackStackEntryAsState()
        val route = entry?.destination?.route
        Scaffold(
            contentWindowInsets = WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal + WindowInsetsSides.Bottom),
            bottomBar = {
                if (route in TABS.map { it.route }) {
                    val cs = MaterialTheme.colorScheme
                    NavigationBar(containerColor = cs.background, tonalElevation = 0.dp) {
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
                                icon = { Icon(t.icon, contentDescription = null) },
                                label = { Text(t.label, fontSize = 11.sp) },
                                colors = NavigationBarItemDefaults.colors(
                                    selectedIconColor = cs.onSurface, selectedTextColor = cs.onSurface,
                                    unselectedIconColor = cs.onSurfaceVariant, unselectedTextColor = cs.onSurfaceVariant,
                                    indicatorColor = Color.Transparent,
                                ),
                            )
                        }
                    }
                }
            },
        ) { pad ->
            NavHost(nav, startDestination = "plan", modifier = Modifier.padding(pad)) {
                composable("plan") {
                    PlanScreen(
                        vm, onOpen = { nav.navigate("recipe/$it") }, onPick = { day, search -> nav.navigate("pick/$day?search=$search") },
                        onShop = { week ->
                            vm.shopWeek = week
                            nav.navigate("shop") { popUpTo("plan") { saveState = true }; launchSingleTop = true; restoreState = true }
                        },
                    )
                }
                composable("recipes") { RecipesScreen(vm, pickDay = null, onOpen = { nav.navigate("recipe/$it") }, onNewOwn = { nav.navigate("own/new") }, onBack = {}) }
                composable("shop") { ShoppingScreen(vm, onOpen = { nav.navigate("recipe/$it") }) }
                composable("settings") { SettingsScreen(vm) }
                composable(
                    "pick/{day}?search={search}",
                    arguments = listOf(
                        navArgument("day") { type = NavType.StringType },
                        navArgument("search") { type = NavType.BoolType; defaultValue = false },
                    ),
                ) { e ->
                    val day = e.arguments?.getString("day") ?: java.time.LocalDate.now().toString()
                    RecipesScreen(
                        vm, pickDay = day, focusSearch = e.arguments?.getBoolean("search") ?: false,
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
