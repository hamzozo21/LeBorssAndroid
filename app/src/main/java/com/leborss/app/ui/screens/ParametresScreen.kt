package com.leborss.app.ui.screens

import android.provider.Settings as AndroidSettings
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.navigation.NavController
import com.leborss.app.data.db.SettingEntity
import com.leborss.app.data.license.LicenseState
import com.leborss.app.ui.components.LeField
import com.leborss.app.ui.components.PrimaryButton
import com.leborss.app.ui.container
import com.leborss.app.ui.theme.LeBorss
import kotlinx.coroutines.launch

private enum class Sec(val label: String) {
    GENERAL("Général"), PLAYLISTS("Listes de lecture"), GUIDE("EPG (guide TV)"),
    APPARENCE("Apparence"), LECTURE("Lecteur"), TELECOMMANDE("Télécommande"),
    PARENTAL("Contrôle parental"), SAUVEGARDE("Sauvegarde"),
    LICENCE("Licence"), APROPOS("À propos")
}

@Composable
fun ParametresScreen(nav: NavController) {
    var sec by remember { mutableStateOf(Sec.GENERAL) }
    Row(Modifier.fillMaxSize()) {
        // Volet gauche : sections
        Column(Modifier.width(210.dp).fillMaxHeight().background(LeBorss.colors.surface)
            .verticalScroll(rememberScrollState()).padding(vertical = 12.dp)) {
            Text("PARAMÈTRES", style = MaterialTheme.typography.labelMedium, color = LeBorss.colors.textMuted,
                modifier = Modifier.padding(start = 16.dp, bottom = 8.dp))
            Sec.entries.forEach { s ->
                val selected = sec == s
                Text(s.label, color = if (selected) LeBorss.colors.accent else LeBorss.colors.text,
                    fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
                    style = MaterialTheme.typography.bodyMedium,
                    modifier = Modifier.fillMaxWidth().clickable { sec = s }
                        .background(if (selected) LeBorss.colors.surface2 else Color.Transparent)
                        .padding(horizontal = 16.dp, vertical = 12.dp))
            }
        }
        // Volet droit : contenu
        Box(Modifier.weight(1f).fillMaxHeight().verticalScroll(rememberScrollState()).padding(20.dp)) {
            when (sec) {
                Sec.GENERAL -> GeneralSec()
                Sec.APPARENCE -> ApparenceSec()
                Sec.LECTURE -> LectureSec()
                Sec.PLAYLISTS -> SimpleSec("Listes de lecture", "Gérez vos sources M3U / Xtream / Stalker. Ajout multi-playlists bientôt.")
                Sec.TELECOMMANDE -> SimpleSec("Télécommande", "Raccourcis télécommande (chaîne +/-, OK, retour) — bientôt configurables.")
                Sec.GUIDE -> GuideSec()
                Sec.PARENTAL -> ParentalSec()
                Sec.SAUVEGARDE -> SimpleSec("Sauvegarde", "Export / import des réglages et favoris — bientôt disponible.")
                Sec.LICENCE -> LicenceSec()
                Sec.APROPOS -> SimpleSec("À propos", "Le Borss — Votre univers IPTV\nVersion 5.4")
            }
        }
    }
}

@Composable private fun SecTitle(t: String) =
    Text(t, style = MaterialTheme.typography.titleLarge, color = LeBorss.colors.text, modifier = Modifier.padding(bottom = 12.dp))

@Composable private fun SimpleSec(title: String, body: String) {
    Column { SecTitle(title); Text(body, color = LeBorss.colors.textMuted, style = MaterialTheme.typography.bodyMedium) }
}

@Composable private fun Chips(options: List<String>, selected: String, onSelect: (String) -> Unit) {
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        options.forEach { o ->
            val sel = o == selected
            Surface(color = if (sel) LeBorss.colors.accent else LeBorss.colors.surface2,
                shape = MaterialTheme.shapes.small, modifier = Modifier.clickable { onSelect(o) }) {
                Text(o, color = if (sel) LeBorss.colors.onAccent else LeBorss.colors.textMuted,
                    style = MaterialTheme.typography.labelMedium, modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp))
            }
        }
    }
}

@Composable private fun Setting(key: String, default: String): Pair<String, (String) -> Unit> {
    val c = container(); val scope = rememberCoroutineScope()
    var v by remember { mutableStateOf(default) }
    LaunchedEffect(key) { c.db.settingDao().get(key)?.let { v = it } }
    return v to { nv: String -> v = nv; scope.launch { c.db.settingDao().put(SettingEntity(key, nv)) } }
}

@Composable private fun GeneralSec() {
    Column(verticalArrangement = Arrangement.spacedBy(20.dp)) {
        SecTitle("Général")
        val (lang, setLang) = Setting("lang", "Français")
        Column { Label("Langue de l'interface"); Chips(listOf("Français", "English", "العربية"), lang, setLang) }
        val (start, setStart) = Setting("start_screen", "Accueil")
        Column { Label("Au lancement de l'app"); Chips(listOf("Accueil", "Live", "Reprendre"), start, setStart) }
    }
}

@Composable private fun ApparenceSec() {
    Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
        SecTitle("Apparence")
        Label("Thème"); Text("Sombre (violet)", color = LeBorss.colors.textMuted)
        Text("Le changement de couleur d'accent arrive bientôt.", color = LeBorss.colors.textMuted,
            style = MaterialTheme.typography.labelMedium)
    }
}

@Composable private fun LectureSec() {
    Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
        SecTitle("Lecture")
        val (ext, setExt) = Setting("player_ext", "Interne")
        Label("Lecteur"); Chips(listOf("Interne", "VLC externe"), ext, setExt)
        val (ratio, setRatio) = Setting("aspect", "Ajusté")
        Label("Format d'image"); Chips(listOf("Ajusté", "Remplir", "16:9"), ratio, setRatio)
    }
}

@Composable private fun GuideSec() {
    Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
        SecTitle("Guide TV")
        val (days, setDays) = Setting("epg_days", "3")
        Label("Jours d'EPG à charger"); Chips(listOf("1", "3", "7"), days, setDays)
    }
}

@Composable private fun ParentalSec() {
    val c = container(); val scope = rememberCoroutineScope()
    var pin by remember { mutableStateOf("") }
    var saved by remember { mutableStateOf<String?>(null) }
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        SecTitle("Contrôle parental")
        Text("Code PIN pour verrouiller les catégories adultes.", color = LeBorss.colors.textMuted,
            style = MaterialTheme.typography.bodyMedium)
        LeField(pin, { if (it.length <= 4 && it.all(Char::isDigit)) pin = it }, "PIN (4 chiffres)",
            password = true, keyboard = KeyboardType.NumberPassword)
        PrimaryButton("Enregistrer le PIN", enabled = pin.length == 4) {
            scope.launch { c.db.settingDao().put(SettingEntity("parental_pin", pin)); saved = "PIN enregistré."; pin = "" }
        }
        saved?.let { Text(it, color = LeBorss.colors.success) }
    }
}

@Composable private fun LicenceSec() {
    val c = container(); val ctx = LocalContext.current; val scope = rememberCoroutineScope()
    val deviceId = remember {
        runCatching { AndroidSettings.Secure.getString(ctx.contentResolver, AndroidSettings.Secure.ANDROID_ID) }.getOrNull() ?: "—"
    }
    var status by remember { mutableStateOf("…") }
    var code by remember { mutableStateOf("") }
    var msg by remember { mutableStateOf<String?>(null) }
    LaunchedEffect(Unit) {
        val st = c.licenseRepo.status()
        status = when (st.state) {
            LicenseState.LICENSED -> "Licence active"
            LicenseState.TRIAL -> "Essai gratuit : encore ${st.trialDaysLeft} jour(s)"
            LicenseState.EXPIRED -> "Essai terminé"
            else -> "—"
        }
    }
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        SecTitle("Licence")
        Label("Identifiant de cet appareil")
        Text(deviceId, color = LeBorss.colors.text, style = MaterialTheme.typography.titleLarge)
        Text(status, color = LeBorss.colors.accent, style = MaterialTheme.typography.bodyMedium)
        LeField(code, { code = it }, "Code de licence")
        PrimaryButton("Activer", enabled = code.isNotBlank()) {
            scope.launch { msg = if (c.licenseRepo.activate(code)) "Licence activée." else "Code invalide." }
        }
        msg?.let { Text(it, color = LeBorss.colors.success) }
    }
}

@Composable private fun Label(t: String) =
    Text(t, color = LeBorss.colors.text, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
