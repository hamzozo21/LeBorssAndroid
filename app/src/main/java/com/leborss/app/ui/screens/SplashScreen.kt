package com.leborss.app.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.navigation.NavController
import com.leborss.app.data.license.LicenseState
import com.leborss.app.ui.container
import com.leborss.app.ui.nav.Routes
import com.leborss.app.ui.theme.LeBorss

@Composable
fun SplashScreen(nav: NavController) {
    val c = container()
    LaunchedEffect(Unit) {
        c.licenseRepo.startTrial()
        val status = c.licenseRepo.status()
        val dest = when {
            status.state == LicenseState.EXPIRED -> Routes.LICENSE
            c.channelRepo.activeSource() != null -> Routes.LIVE
            else -> Routes.ADD_XTREAM
        }
        nav.navigate(dest) { popUpTo(Routes.SPLASH) { inclusive = true } }
    }
    Column(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text("Le Borss", style = MaterialTheme.typography.displaySmall, color = LeBorss.colors.accent)
        Spacer(Modifier.height(8.dp))
        Text("Votre univers IPTV", style = MaterialTheme.typography.bodyLarge,
            color = LeBorss.colors.textMuted, textAlign = TextAlign.Center)
    }
}
