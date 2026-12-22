package com.leborss.app.ui.screens

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import androidx.navigation.NavController
import com.leborss.app.R
import com.leborss.app.data.license.LicenseState
import com.leborss.app.ui.container
import com.leborss.app.ui.nav.Routes

@Composable
fun SplashScreen(nav: NavController) {
    val c = container()
    LaunchedEffect(Unit) {
        c.licenseRepo.startTrial()
        val status = c.licenseRepo.status()
        val dest = when {
            status.state == LicenseState.EXPIRED -> Routes.LICENSE
            c.channelRepo.activeSource() != null -> Routes.HOME
            else -> Routes.ADD_XTREAM
        }
        nav.navigate(dest) { popUpTo(Routes.SPLASH) { inclusive = true } }
    }
    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        Image(
            painter = painterResource(R.drawable.leborss_logo),
            contentDescription = "Le Borss",
            contentScale = ContentScale.Fit,
            modifier = Modifier.fillMaxWidth(0.72f),
        )
    }
}
