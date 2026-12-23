package com.leborss.app.ui.nav

import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.core.tween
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
    NavHost(
        navController = nav,
        startDestination = Routes.SPLASH,
        // Transitions « premium » : ouverture en fondu + léger zoom, retour inverse.
        enterTransition = { fadeIn(tween(240)) + scaleIn(initialScale = 0.96f, animationSpec = tween(240)) },
        exitTransition = { fadeOut(tween(160)) },
        popEnterTransition = { fadeIn(tween(200)) },
        popExitTransition = { fadeOut(tween(200)) + scaleOut(targetScale = 0.96f, animationSpec = tween(200)) },
    ) {
        composable(Routes.SPLASH) { SplashScreen(nav) }
        composable(Routes.LICENSE) { LicenseScreen(nav) }
        composable(Routes.ADD_XTREAM) { AddXtreamScreen(nav) }
        composable(Routes.HOME) { HomeScaffold(nav) }
        composable(
            Routes.MOVIE_DETAIL,
            arguments = listOf(androidx.navigation.navArgument("id") { type = NavType.LongType }),
        ) { entry -> MovieDetailScreen(nav, entry.arguments?.getLong("id") ?: 0L) }
        composable(
            Routes.SERIES_DETAIL,
            arguments = listOf(
                navArgument("ref") { type = NavType.LongType },
                navArgument("title") { type = NavType.StringType; defaultValue = "" },
            ),
        ) { entry ->
            val ref = entry.arguments?.getLong("ref") ?: 0L
            val title = URLDecoder.decode(entry.arguments?.getString("title") ?: "", "UTF-8")
            SeriesDetailScreen(nav, ref, title)
        }
        composable(
            Routes.PLAYER,
            arguments = listOf(
                navArgument("url") { type = NavType.StringType },
                navArgument("title") { type = NavType.StringType; defaultValue = "" },
            ),
        ) { entry ->
            val url = URLDecoder.decode(entry.arguments?.getString("url") ?: "", "UTF-8")
            val title = URLDecoder.decode(entry.arguments?.getString("title") ?: "", "UTF-8")
            PlayerScreen(url = url, title = title, onBack = { nav.popBackStack() })
        }
    }
}
