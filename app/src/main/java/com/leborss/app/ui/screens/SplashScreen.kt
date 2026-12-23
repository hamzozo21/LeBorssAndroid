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
import androidx.compose.ui.graphics.toArgb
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
    val ctx = androidx.compose.ui.platform.LocalContext.current
    LaunchedEffect(Unit) {
        val start = System.currentTimeMillis()
        c.licenseRepo.startTrial()
        // Synchro backend : playlist gérée + abonnement attribués par l'admin (par ID d'appareil).
        runCatching { com.leborss.app.data.BackendSync.sync(ctx, c) }
        val status = c.licenseRepo.status()
        var src = c.channelRepo.activeSource()
        // Rafraîchissement unique : convertit M3U get.php -> Xtream et recharge le catalogue
        // avec les lecteurs résilients (classification + affiches propres, comme les apps de réf.).
        if (src != null && !c.settings.bool("xtream_upgraded", false)) {
            runCatching { c.channelRepo.reloadActiveSource() }
            c.settings.setBool("xtream_upgraded", true)
            src = c.channelRepo.activeSource()
        }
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
        // Harmonisation : le logo du splash suit la couleur choisie dans l'appli (comme l'en-tête).
        val tintLogo = c.settings.bool("logo_tint", false)
        val filter = if (tintLogo) {
            val hsv = FloatArray(3)
            android.graphics.Color.colorToHSV(LeBorss.colors.accent.toArgb(), hsv)
            androidx.compose.ui.graphics.ColorFilter.colorMatrix(hueRotation(hsv[0] - 223f))
        } else null
        // Logo borné en largeur ET en hauteur : jamais rogné, même en paysage.
        Image(
            painter = painterResource(R.drawable.leborss_splash),
            contentDescription = "Le Borss",
            contentScale = ContentScale.Fit,
            colorFilter = filter,
            modifier = Modifier.fillMaxSize().padding(horizontal = 48.dp, vertical = 120.dp),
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

/** Rotation de teinte (garde le relief, change la couleur) — identique à l'en-tête. */
private fun hueRotation(deg: Float): androidx.compose.ui.graphics.ColorMatrix {
    val rad = Math.toRadians(deg.toDouble())
    val cos = kotlin.math.cos(rad).toFloat()
    val sin = kotlin.math.sin(rad).toFloat()
    val lr = 0.213f; val lg = 0.715f; val lb = 0.072f
    return androidx.compose.ui.graphics.ColorMatrix(floatArrayOf(
        lr + cos * (1 - lr) + sin * (-lr), lg + cos * (-lg) + sin * (-lg), lb + cos * (-lb) + sin * (1 - lb), 0f, 0f,
        lr + cos * (-lr) + sin * (0.143f), lg + cos * (1 - lg) + sin * (0.140f), lb + cos * (-lb) + sin * (-0.283f), 0f, 0f,
        lr + cos * (-lr) + sin * (-(1 - lr)), lg + cos * (-lg) + sin * (lg), lb + cos * (1 - lb) + sin * (lb), 0f, 0f,
        0f, 0f, 0f, 1f, 0f,
    ))
}
