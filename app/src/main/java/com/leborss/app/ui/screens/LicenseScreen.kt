package com.leborss.app.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.navigation.NavController
import com.leborss.app.data.license.LicenseState
import com.leborss.app.ui.components.LeField
import com.leborss.app.ui.components.PrimaryButton
import com.leborss.app.ui.container
import com.leborss.app.ui.nav.Routes
import com.leborss.app.ui.theme.LeBorss
import kotlinx.coroutines.launch

@Composable
fun LicenseScreen(nav: NavController) {
    val c = container()
    val scope = rememberCoroutineScope()
    var code by remember { mutableStateOf("") }
    var error by remember { mutableStateOf<String?>(null) }
    var loading by remember { mutableStateOf(false) }
    val status by produceState(initialValue = null as Int?) {
        value = c.licenseRepo.status().let { if (it.state == LicenseState.TRIAL) it.trialDaysLeft else -1 }
    }

    Column(
        modifier = Modifier.fillMaxSize().padding(24.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text("Licence Le Borss", style = MaterialTheme.typography.titleLarge, color = LeBorss.colors.text)
        Spacer(Modifier.height(8.dp))
        val msg = when (status) {
            null -> "…"
            -1 -> "Essai terminé. Activez votre licence (paiement unique)."
            else -> "Essai gratuit : encore $status jour(s)."
        }
        Text(msg, style = MaterialTheme.typography.bodyMedium, color = LeBorss.colors.textMuted)
        Spacer(Modifier.height(24.dp))
        LeField(code, { code = it; error = null }, "Code de licence")
        error?.let {
            Spacer(Modifier.height(8.dp))
            Text(it, color = LeBorss.colors.danger, style = MaterialTheme.typography.bodyMedium)
        }
        Spacer(Modifier.height(16.dp))
        PrimaryButton("Activer", loading = loading) {
            loading = true; error = null
            scope.launch {
                val ok = c.licenseRepo.activate(code)
                loading = false
                if (ok) nav.navigate(Routes.HOME) { popUpTo(Routes.LICENSE) { inclusive = true } }
                else error = "Code invalide."
            }
        }
    }
}
