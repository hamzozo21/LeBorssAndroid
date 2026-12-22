package com.leborss.app.ui.screens

import android.provider.Settings
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.navigation.NavController
import com.leborss.app.data.license.LicenseState
import com.leborss.app.data.db.SettingEntity
import com.leborss.app.ui.components.LeField
import com.leborss.app.ui.components.PrimaryButton
import com.leborss.app.ui.container
import com.leborss.app.ui.theme.LeBorss
import kotlinx.coroutines.launch

@Composable
fun ParametresScreen(nav: NavController) {
    val c = container()
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    val deviceId = remember {
        runCatching { Settings.Secure.getString(ctx.contentResolver, Settings.Secure.ANDROID_ID) }.getOrNull() ?: "—"
    }
    var trialText by remember { mutableStateOf("…") }
    var pin by remember { mutableStateOf("") }
    var pinSaved by remember { mutableStateOf<String?>(null) }
    LaunchedEffect(Unit) {
        val st = c.licenseRepo.status()
        trialText = when (st.state) {
            LicenseState.LICENSED -> "Licence active"
            LicenseState.TRIAL -> "Essai gratuit : encore ${st.trialDaysLeft} jour(s)"
            LicenseState.EXPIRED -> "Essai terminé"
            else -> "—"
        }
    }

    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)) {
        Text("Réglages", style = MaterialTheme.typography.headlineSmall, color = LeBorss.colors.text)

        Section("Général") {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text("Langue de l'interface", color = LeBorss.colors.text)
                Text("Français", color = LeBorss.colors.textMuted)
            }
        }

        Section("Licence") {
            Text("Identifiant de cet appareil", color = LeBorss.colors.textMuted, style = MaterialTheme.typography.labelMedium)
            Text(deviceId, color = LeBorss.colors.text, style = MaterialTheme.typography.titleLarge)
            Spacer(Modifier.height(4.dp))
            Text(trialText, color = LeBorss.colors.accent, style = MaterialTheme.typography.bodyMedium)
        }

        Section("Contrôle parental") {
            Text("Code PIN pour verrouiller les catégories adultes.",
                color = LeBorss.colors.textMuted, style = MaterialTheme.typography.bodyMedium)
            Spacer(Modifier.height(8.dp))
            LeField(pin, { if (it.length <= 4 && it.all { ch -> ch.isDigit() }) pin = it }, "PIN (4 chiffres)",
                password = true, keyboard = KeyboardType.NumberPassword)
            Spacer(Modifier.height(8.dp))
            PrimaryButton("Enregistrer le PIN", enabled = pin.length == 4) {
                scope.launch {
                    c.db.settingDao().put(SettingEntity("parental_pin", pin))
                    pinSaved = "PIN enregistré."
                    pin = ""
                }
            }
            pinSaved?.let { Spacer(Modifier.height(6.dp)); Text(it, color = LeBorss.colors.success) }
        }

        Section("À propos") {
            Text("Le Borss — Votre univers IPTV", color = LeBorss.colors.text)
            Text("Version 5.4", color = LeBorss.colors.textMuted, style = MaterialTheme.typography.labelMedium)
        }
    }
}

@Composable
private fun Section(title: String, content: @Composable ColumnScope.() -> Unit) {
    Column {
        Text(title, style = MaterialTheme.typography.titleLarge, color = LeBorss.colors.text,
            modifier = Modifier.padding(bottom = 8.dp))
        Surface(color = LeBorss.colors.surface, shape = MaterialTheme.shapes.medium, modifier = Modifier.fillMaxWidth()) {
            Column(Modifier.padding(16.dp), content = content)
        }
    }
}
