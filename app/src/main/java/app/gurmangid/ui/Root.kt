package app.gurmangid.ui

import androidx.compose.ui.unit.sp

import android.net.Uri
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Explore
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Kitchen
import androidx.compose.material.icons.outlined.MonitorHeart
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import app.gurmangid.ui.screens.ArticleScreen
import app.gurmangid.ui.screens.CatalogScreen
import app.gurmangid.ui.screens.HistoryScreen
import app.gurmangid.ui.screens.TipsScreen
import app.gurmangid.ui.screens.CookModeScreen
import app.gurmangid.ui.screens.CuisineScreen
import app.gurmangid.ui.screens.EditRecipeScreen
import app.gurmangid.ui.screens.FridgeScreen
import app.gurmangid.ui.screens.HealthScreen
import app.gurmangid.ui.screens.HomeScreen
import app.gurmangid.ui.screens.MenuScreen
import app.gurmangid.ui.screens.MyScreen
import app.gurmangid.ui.screens.ProfileScreen
import app.gurmangid.ui.screens.RecipeListScreen
import app.gurmangid.ui.screens.RecipeScreen
import app.gurmangid.ui.screens.ShoppingScreen
import app.gurmangid.ui.screens.WelcomeScreen

private data class Tab(val route: String, val title: String, val icon: ImageVector)

private val tabs = listOf(
    Tab("home", "Главная", Icons.Outlined.Home),
    Tab("catalog", "Каталог", Icons.Outlined.Explore),
    Tab("fridge", "Холодильник", Icons.Outlined.Kitchen),
    Tab("my", "Моё", Icons.Outlined.FavoriteBorder),
    Tab("health", "Здоровье", Icons.Outlined.MonitorHeart),
)

/** Навигация между экранами. */
class Nav(private val nav: NavHostController) {
    fun back() = nav.popBackStack()
    fun recipe(id: String) = nav.navigate("recipe/${Uri.encode(id)}")
    fun list(type: String, value: String, title: String) =
        nav.navigate("list/$type/${Uri.encode(value)}?title=${Uri.encode(title)}")
    fun cuisine(id: String) = nav.navigate("cuisine/$id")
    fun cook(id: String, factor: Double) = nav.navigate("cook/${Uri.encode(id)}?factor=$factor")
    fun edit(id: String? = null, copyFrom: String? = null) =
        nav.navigate("edit?id=${Uri.encode(id ?: "")}&copy=${Uri.encode(copyFrom ?: "")}")
    fun profile() = nav.navigate("profile")
    fun finishOnboarding() = nav.navigate("home") { popUpTo(0) { inclusive = true } }
    fun startOnboardingProfile() = nav.navigate("profile?onboarding=true")
    fun menu() = nav.navigate("menu")
    fun shopping() = nav.navigate("shopping")
    fun tips(category: Int = -1) = nav.navigate("tips?cat=$category")
    fun history() = nav.navigate("history")
    fun article(id: String) = nav.navigate("article/$id")
    fun tab(route: String) = nav.navigate(route) {
        popUpTo(nav.graph.findStartDestination().id) { saveState = true }
        launchSingleTop = true
        restoreState = true
    }
}

@Composable
fun GurmanRoot() {
    val vm: AppViewModel = viewModel()
    val controller = rememberNavController()
    val nav = Nav(controller)
    val entry by controller.currentBackStackEntryAsState()
    val current = entry?.destination?.route

    Scaffold(
        bottomBar = {
            if (tabs.any { it.route == current }) {
                NavigationBar {
                    tabs.forEach { t ->
                        NavigationBarItem(
                            selected = current == t.route,
                            onClick = { nav.tab(t.route) },
                            icon = { Icon(t.icon, contentDescription = t.title) },
                            label = { Text(t.title, maxLines = 1, style = androidx.compose.material3.MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp, letterSpacing = 0.sp), softWrap = false) },
                        )
                    }
                }
            }
        },
    ) { inner ->
        NavHost(controller, startDestination = if (vm.repo.isOnboarded()) "home" else "welcome", modifier = Modifier.padding(bottom = inner.calculateBottomPadding())) {
            composable("home") { HomeScreen(vm, nav) }
            composable("catalog") { CatalogScreen(vm, nav) }
            composable("fridge") { FridgeScreen(vm, nav) }
            composable("my") { MyScreen(vm, nav) }
            composable("health") { HealthScreen(vm, nav) }
            composable(
                "list/{type}/{value}?title={title}",
                arguments = listOf(
                    navArgument("type") { type = NavType.StringType },
                    navArgument("value") { type = NavType.StringType },
                    navArgument("title") { type = NavType.StringType; defaultValue = "" },
                ),
            ) { e ->
                val a = e.arguments!!
                RecipeListScreen(vm, nav, a.getString("type")!!, a.getString("value")!!, a.getString("title")!!)
            }
            composable("cuisine/{id}") { e -> CuisineScreen(vm, nav, e.arguments!!.getString("id")!!) }
            composable("recipe/{id}") { e -> RecipeScreen(vm, nav, e.arguments!!.getString("id")!!) }
            composable(
                "cook/{id}?factor={factor}",
                arguments = listOf(navArgument("factor") { type = NavType.FloatType; defaultValue = 1f }),
            ) { e ->
                CookModeScreen(vm, nav, e.arguments!!.getString("id")!!, e.arguments!!.getFloat("factor").toDouble())
            }
            composable(
                "edit?id={id}&copy={copy}",
                arguments = listOf(
                    navArgument("id") { type = NavType.StringType; defaultValue = "" },
                    navArgument("copy") { type = NavType.StringType; defaultValue = "" },
                ),
            ) { e ->
                EditRecipeScreen(
                    vm, nav,
                    e.arguments!!.getString("id").orEmpty().ifBlank { null },
                    e.arguments!!.getString("copy").orEmpty().ifBlank { null },
                )
            }
            composable("welcome") { WelcomeScreen(vm, nav) }
            composable(
                "profile?onboarding={onboarding}",
                arguments = listOf(navArgument("onboarding") { type = NavType.BoolType; defaultValue = false }),
            ) { e -> ProfileScreen(vm, nav, e.arguments!!.getBoolean("onboarding")) }
            composable("menu") { MenuScreen(vm, nav) }
            composable("shopping") { ShoppingScreen(vm, nav) }
            composable(
                "tips?cat={cat}",
                arguments = listOf(androidx.navigation.navArgument("cat") { type = androidx.navigation.NavType.IntType; defaultValue = -1 }),
            ) { e -> TipsScreen(vm, nav, e.arguments!!.getInt("cat")) }
            composable("history") { HistoryScreen(vm, nav) }
            composable("article/{id}") { e -> ArticleScreen(vm, nav, e.arguments!!.getString("id")!!) }
        }
    }
}
