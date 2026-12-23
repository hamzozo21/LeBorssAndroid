package com.leborss.app.ui.screens

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import androidx.navigation.NavController
import com.leborss.app.R
import com.leborss.app.data.license.LicenseState
import com.leborss.app.ui.HomeCache
import com.leborss.app.ui.container
import com.leborss.app.ui.nav.Routes
import com.leborss.app.ui.theme.LeBorss
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withTimeoutOrNull

@Composable
fun SplashScreen(nav: NavController) {
    val c = container()
    LaunchedEffect(Unit) {
        val start = System.currentTimeMillis()
        c.licenseRepo.startTrial()
        val status = c.licenseRepo.status()
        val src = c.channelRepo.activeSource()
        val dest = when {
            status.state == LicenseState.EXPIRED -> Routes.LICENSE
            src != null -> Routes.HOME
            else -> Routes.ADD_XTREAM
        }
        // On garde le logo affiché tant que le catalogue n'est pas prêt (films ou séries chargés).
        if (dest == Routes.HOME && src != null) {
            HomeCache.sourceId = src.id
            withTimeoutOrNull(9000) {
                combine(c.channelRepo.movies(src.id), c.channelRepo.series(src.id)) { m, s -> m to s }
                    .first { (m, s) -> m.isNotEmpty() || s.isNotEmpty() }
                    .let { (m, s) -> HomeCache.movies = m; HomeCache.series = s }
            }
        }
        // Durée minimale d'affichage du logo (anti-clignotement).
        val elapsed = System.currentTimeMillis() - start
        if (elapsed < 1100) kotlinx.coroutines.delay(1100 - elapsed)
        nav.navigate(dest) { popUpTo(Routes.SPLASH) { inclusive = true } }
    }
    Box(
        Modifier.fillMaxSize().background(LeBorss.colors.bg),
        contentAlignment = Alignment.Center,
    ) {
        // Logo borné en largeur ET en hauteur : jamais rogné, même en paysage.
        Image(
            painter = painterResource(R.drawable.leborss_logo),
            contentDescription = "Le Borss",
            contentScale = ContentScale.Fit,
            modifier = Modifier.fillMaxSize().padding(horizontal = 56.dp, vertical = 96.dp),
        )
        Column(
            Modifier.align(Alignment.BottomCenter).padding(bottom = 40.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            CircularProgressIndicator(color = LeBorss.colors.accent, strokeWidth = 3.dp)
            Spacer(Modifier.height(14.dp))
            Text("Chargement…", style = MaterialTheme.typography.labelMedium, color = LeBorss.colors.textMuted)
        }
    }
}
