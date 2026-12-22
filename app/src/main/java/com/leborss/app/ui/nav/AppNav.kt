package com.leborss.app.ui.nav

import androidx.compose.runtime.Composable
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.leborss.app.ui.screens.*
import java.net.URLDecoder

@Composable
fun AppNav() {
    val nav = rememberNavController()
    NavHost(navController = nav, startDestination = Routes.SPLASH) {
        composable(Routes.SPLASH) { SplashScreen(nav) }
        composable(Routes.LICENSE) { LicenseScreen(nav) }
        composable(Routes.ADD_XTREAM) { AddXtreamScreen(nav) }
        composable(Routes.LIVE) { LiveScreen(nav) }
        composable(
            Routes.PLAYER,
            arguments = listOf(
                navArgument("url") { type = NavType.StringType },
                navArgument("title") { type = NavType.StringType; defaultValue = "" },
            ),
        ) { entry ->
            val url = URLDecoder.decode(entry.arguments?.getString("url") ?: "", "UTF-8")
            val title = URLDecoder.decode(entry.arguments?.getString("title") ?: "", "UTF-8")
            PlayerScreen(url = url, title = title)
        }
    }
}
