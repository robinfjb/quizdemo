package com.robin.quizdemo

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.Composable
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.robin.quizdemo.ui.screens.DetailScreen
import com.robin.quizdemo.ui.screens.SearchScreen
import com.robin.quizdemo.ui.screens.WelcomeScreen
import com.robin.quizdemo.ui.theme.QuizDemoTheme

private object Routes {
    const val WELCOME = "welcome"
    const val SEARCH = "search"
    const val DETAIL = "detail"
}

class MainActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        setContent {
            QuizDemoTheme {
                val navController = rememberNavController()
                AppNavHost(navController = navController)
            }
        }
    }

    @Composable
    private fun AppNavHost(navController: NavHostController) {
        NavHost(navController = navController, startDestination = Routes.WELCOME) {
            composable(Routes.WELCOME) {
                WelcomeScreen(
                    onFinished = {
                        navController.navigate(Routes.SEARCH) {
                            popUpTo(Routes.WELCOME) { inclusive = true }
                        }
                    },
                )
            }
            composable(Routes.SEARCH) {
                SearchScreen(onPokemonClick = { id ->
                    navController.navigate("${Routes.DETAIL}/$id")
                })
            }
            composable(
                route = "${Routes.DETAIL}/{pokemonId}",
                arguments = listOf(navArgument("pokemonId") { type = NavType.IntType }),
            ) { backStackEntry ->
                DetailScreen(
                    pokemonId = backStackEntry.arguments?.getInt("pokemonId"),
                    onBack = { navController.popBackStack() },
                )
            }
        }
    }
}
