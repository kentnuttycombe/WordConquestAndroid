package com.wordconquest

import androidx.compose.runtime.Composable
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.wordconquest.game.GameMode
import com.wordconquest.ui.screens.GameScreen
import com.wordconquest.ui.screens.MenuScreen
import com.wordconquest.ui.screens.OnlineScreen
import com.wordconquest.ui.screens.OptionsScreen
import com.wordconquest.ui.screens.QuestScreen

sealed class Screen(val route: String) {
    object Menu : Screen("menu")
    object Options : Screen("options")
    object Game : Screen("game/{mode}") {
        fun createRoute(mode: GameMode) = "game/${mode.name}"
    }
    object Quest : Screen("quest")
    object Online : Screen("online")
}

@Composable
fun NavGraph() {
    val navController = rememberNavController()

    NavHost(navController = navController, startDestination = Screen.Menu.route) {
        composable(Screen.Menu.route) {
            MenuScreen(
                onNavigate = { screen -> navController.navigate(screen.route) },
                onStartGame = { mode -> navController.navigate(Screen.Game.createRoute(mode)) }
            )
        }
        composable(Screen.Options.route) {
            OptionsScreen(onBack = { navController.popBackStack() })
        }
        composable(
            route = Screen.Game.route,
            arguments = listOf(navArgument("mode") { type = NavType.StringType })
        ) { backStackEntry ->
            val modeStr = backStackEntry.arguments?.getString("mode") ?: "PVP"
            val mode = GameMode.valueOf(modeStr)
            GameScreen(
                mode = mode,
                onBack = { navController.popBackStack() }
            )
        }
        composable(Screen.Quest.route) {
            QuestScreen(
                onStartBattle = { enemyIndex ->
                    navController.navigate("game/${GameMode.QUEST.name}?enemy=$enemyIndex")
                },
                onBack = { navController.popBackStack() }
            )
        }
        composable(
            route = "game/${GameMode.QUEST.name}?enemy={enemy}",
            arguments = listOf(navArgument("enemy") {
                type = NavType.IntType
                defaultValue = 0
            })
        ) { backStackEntry ->
            val enemyIndex = backStackEntry.arguments?.getInt("enemy") ?: 0
            GameScreen(
                mode = GameMode.QUEST,
                questEnemyIndex = enemyIndex,
                onBack = { navController.popBackStack() }
            )
        }
        composable(Screen.Online.route) {
            OnlineScreen(
                onStartGame = { code, isHost ->
                    navController.navigate("game/${GameMode.ONLINE.name}?code=$code&host=$isHost")
                },
                onBack = { navController.popBackStack() }
            )
        }
        composable(
            route = "game/${GameMode.ONLINE.name}?code={code}&host={host}",
            arguments = listOf(
                navArgument("code") { type = NavType.StringType; defaultValue = "" },
                navArgument("host") { type = NavType.BoolType; defaultValue = true }
            )
        ) { backStackEntry ->
            val code = backStackEntry.arguments?.getString("code") ?: ""
            val isHost = backStackEntry.arguments?.getBoolean("host") ?: true
            GameScreen(
                mode = GameMode.ONLINE,
                onlineCode = code,
                onlineIsHost = isHost,
                onBack = { navController.popBackStack() }
            )
        }
    }
}
