package com.leborss.app.ui.screens

import android.provider.Settings as AndroidSettings
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.navigation.NavController
import com.leborss.app.data.AppContainer
import com.leborss.app.data.db.SettingEntity
import com.leborss.app.data.license.LicenseState
import com.leborss.app.ui.components.LeField
import com.leborss.app.ui.components.PrimaryButton
import com.leborss.app.ui.container
import com.leborss.app.ui.tvFocus
import com.leborss.app.ui.nav.Routes
import com.leborss.app.ui.theme.AccentChoices
import com.leborss.app.ui.theme.LeBorss
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import kotlinx.serialization.builtins.MapSerializer
import kotlinx.serialization.builtins.serializer
import java.io.File

private enum class Sec(val label: String) {
    GENERAL("Général"), PLAYLISTS("Listes de lecture"), EPG("EPG (guide TV)"),
    APPARENCE("Apparence"), ORGANISER("Organiser les catégories"),
    LECTEUR("Lecteur"), TELECOMMANDE("Télécommande"),
    PARENTAL("Contrôle parental"), DVR("Enregistrement"), SAUVEGARDE("Sauvegarde"),
    LICENCE("Licence"), APROPOS("À propos")
}

@Composable
fun ParametresScreen(nav: NavController) {
    var sec by rememberSaveable { mutableStateOf(Sec.GENERAL) }
    val navAlpha = com.leborss.app.ui.LivePreview.frac(
        com.leborss.app.ui.container().settings.get("op_cat_reglages", "80 %"))
    Row(Modifier.fillMaxSize()) {
        Column(Modifier.width(220.dp).fillMaxHeight().background(LeBorss.colors.surface.copy(alpha = navAlpha))
            .verticalScroll(rememberScrollState()).padding(vertical = 12.dp)) {
            Text("PARAMÈTRES", style = MaterialTheme.typography.labelMedium, color = LeBorss.colors.textMuted,
                modifier = Modifier.padding(start = 16.dp, bottom = 8.dp))
            Sec.entries.forEach { s ->
                val selected = sec == s
                Text(s.label, color = if (selected) LeBorss.colors.accent else LeBorss.colors.text,
                    fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
                    style = MaterialTheme.typography.bodyMedium,
                    modifier = Modifier.fillMaxWidth().tvFocus().clickable { sec = s }
                        .background(if (selected) LeBorss.colors.surface2 else Color.Transparent)
                        .padding(horizontal = 16.dp, vertical = 12.dp))
            }
        }
        Box(Modifier.weight(1f).fillMaxHeight().verticalScroll(rememberScrollState())
            .padding(horizontal = 24.dp, vertical = 20.dp)) {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                SecTitle(sec.label)
                when (sec) {
                    Sec.GENERAL -> GeneralSec()
                    Sec.PLAYLISTS -> PlaylistsSec(nav)
                    Sec.EPG -> EpgSec()
                    Sec.APPARENCE -> ApparenceSec()
                    Sec.ORGANISER -> OrganiserSec()
                    Sec.LECTEUR -> LecteurSec()
                    Sec.TELECOMMANDE -> TelecommandeSec()
                    Sec.PARENTAL -> ParentalSec()
                    Sec.DVR -> DvrSec()
                    Sec.SAUVEGARDE -> SauvegardeSec()
                    Sec.LICENCE -> LicenceSec()
                    Sec.APROPOS -> AproposSec()
                }
            }
        }
    }
}

/* ---------------- Composants réutilisables ---------------- */

@Composable private fun SecTitle(t: String) =
    Text(t, style = MaterialTheme.typography.titleLarge, color = LeBorss.colors.text,
        modifier = Modifier.padding(bottom = 10.dp))

@Composable private fun GroupLabel(t: String) =
    Text(t, color = LeBorss.colors.accent, style = MaterialTheme.typography.labelMedium,
        fontWeight = FontWeight.SemiBold, modifier = Modifier.padding(top = 14.dp, bottom = 4.dp))

@Composable private fun RowShell(onClick: (() -> Unit)?, content: @Composable RowScope.() -> Unit) {
    Row(
        Modifier.fillMaxWidth().then(if (onClick != null) Modifier.tvFocus().clickable { onClick() } else Modifier)
            .padding(vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically, content = content)
    Divider(color = LeBorss.colors.border, thickness = 0.5.dp)
}

@Composable private fun TitleCol(title: String, subtitle: String?) {
    Column {
        Text(title, color = LeBorss.colors.text, style = MaterialTheme.typography.bodyLarge)
        if (subtitle != null)
            Text(subtitle, color = LeBorss.colors.textMuted, style = MaterialTheme.typography.labelMedium)
    }
}

@Composable private fun SwitchRow(st: AppContainer, title: String, key: String, def: Boolean, subtitle: String? = null) {
    val v = st.settings.bool(key, def)
    RowShell(onClick = { st.settings.setBool(key, !v) }) {
        Box(Modifier.weight(1f)) { TitleCol(title, subtitle) }
        Switch(checked = v, onCheckedChange = { st.settings.setBool(key, it) })
    }
}

@Composable private fun SelectRow(st: AppContainer, title: String, key: String, options: List<String>, def: String, subtitle: String? = null) {
    val cur = st.settings.get(key, def)
    var open by remember { mutableStateOf(false) }
    RowShell(onClick = { open = true }) {
        Box(Modifier.weight(1f)) { TitleCol(title, subtitle) }
        Text(cur, color = LeBorss.colors.textMuted, style = MaterialTheme.typography.bodyMedium)
        Icon(Icons.Filled.ChevronRight, null, tint = LeBorss.colors.textMuted)
    }
    if (open) {
        AlertDialog(
            onDismissRequest = { open = false },
            confirmButton = {},
            title = { Text(title, color = LeBorss.colors.text) },
            containerColor = LeBorss.colors.surface,
            text = {
                Column(Modifier.heightIn(max = 300.dp).verticalScroll(rememberScrollState())) {
                    options.forEach { o ->
                        Row(Modifier.fillMaxWidth().clickable { st.settings.set(key, o); open = false }
                            .padding(vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
                            RadioButton(selected = o == cur, onClick = { st.settings.set(key, o); open = false })
                            Spacer(Modifier.width(8.dp))
                            Text(o, color = LeBorss.colors.text)
                        }
                    }
                }
            })
    }
}

@Composable private fun TextRow(st: AppContainer, title: String, key: String, def: String, placeholder: String, keyboard: KeyboardType = KeyboardType.Text) {
    val cur = st.settings.get(key, def)
    var open by remember { mutableStateOf(false) }
    RowShell(onClick = { open = true }) {
        Box(Modifier.weight(1f)) { TitleCol(title, cur.ifBlank { "Non définie" }) }
        Icon(Icons.Filled.ChevronRight, null, tint = LeBorss.colors.textMuted)
    }
    if (open) {
        var draft by remember { mutableStateOf(cur) }
        AlertDialog(
            onDismissRequest = { open = false },
            containerColor = LeBorss.colors.surface,
            title = { Text(title, color = LeBorss.colors.text) },
            text = { LeField(draft, { draft = it }, placeholder, keyboard = keyboard) },
            confirmButton = { TextButton({ st.settings.set(key, draft.trim()); open = false }) { Text("OK") } },
            dismissButton = { TextButton({ open = false }) { Text("Annuler") } })
    }
}

@Composable private fun ActionRow(title: String, subtitle: String? = null, onClick: () -> Unit) {
    RowShell(onClick = onClick) {
        Box(Modifier.weight(1f)) {
            Column {
                Text(title, color = LeBorss.colors.accent, style = MaterialTheme.typography.bodyLarge)
                if (subtitle != null) Text(subtitle, color = LeBorss.colors.textMuted, style = MaterialTheme.typography.labelMedium)
            }
        }
    }
}

@Composable private fun InfoRow(title: String, value: String) {
    RowShell(onClick = null) {
        Box(Modifier.weight(1f)) { TitleCol(title, null) }
        Text(value, color = LeBorss.colors.textMuted, style = MaterialTheme.typography.bodyMedium)
    }
}

/* ---------------- Sections ---------------- */

@Composable private fun GeneralSec() {
    val c = container()
    SelectRow(c, "Langue de l'interface", "lang", listOf("Système", "Français", "English", "العربية"), "Système")
    SelectRow(c, "Au lancement de l'app", "start_screen", listOf("Accueil", "Live", "Dernière chaîne"), "Accueil")
    SwitchRow(c, "Démarrer au démarrage d'Android", "autostart_boot", false)
    SwitchRow(c, "Démarrer au réveil de la mise en veille", "autostart_wake", false, "Peut ne pas fonctionner sur tous les appareils")
    SwitchRow(c, "Lancer la dernière chaîne au démarrage", "autoplay_last", false)
    SwitchRow(c, "Mode image dans l'image (PiP) sur Accueil", "pip_home", false)
    SwitchRow(c, "Confirmer la sortie par une 2ᵉ pression sur Retour", "confirm_exit", true)
    GroupLabel("Réseau")
    TextRow(c, "User-Agent", "user_agent", "", "VLC/3.0.20 LibVLC/3.0.20")
    TextRow(c, "UDP proxy (adresse:port)", "udp_proxy", "", "192.168.1.10:8080")
}

@Composable private fun PlaylistsSec(nav: NavController) {
    val c = container(); val scope = rememberCoroutineScope()
    val sources by c.channelRepo.sources().collectAsState(initial = emptyList())
    if (sources.isEmpty()) {
        Text("Aucune liste pour le moment.", color = LeBorss.colors.textMuted,
            modifier = Modifier.padding(vertical = 8.dp))
    } else {
        sources.forEach { s ->
            RowShell(onClick = { scope.launch { c.db.sourceDao().setActive(s.id) } }) {
                Box(Modifier.weight(1f)) {
                    TitleCol(s.name, "${s.type.uppercase()}${if (s.active) " · active" else ""}")
                }
                if (s.active) Text("✓", color = LeBorss.colors.accent, style = MaterialTheme.typography.titleLarge)
            }
        }
    }
    ActionRow("Ajouter une liste de lecture", "Xtream Codes / M3U") { nav.navigate(Routes.ADD_XTREAM) }
    var reloading by remember { mutableStateOf(false) }
    var reloadMsg by remember { mutableStateOf<String?>(null) }
    ActionRow(if (reloading) "Rechargement en cours…" else "Recharger la playlist",
        "Ré-importe le catalogue (corrige les titres, met à jour le contenu)") {
        if (!reloading) { reloading = true; scope.launch {
            val n = runCatching { c.channelRepo.reloadActiveSource() }.getOrDefault(0)
            reloading = false
            reloadMsg = if (n == 0) "Aucune source active à recharger." else "Catalogue rechargé."
        } }
    }
    reloadMsg?.let { Text(it, color = LeBorss.colors.success, modifier = Modifier.padding(top = 6.dp)) }
    SwitchRow(c, "Mise à jour au démarrage de l'application", "pl_update_boot", false)
}

@Composable private fun EpgSec() {
    val c = container(); val scope = rememberCoroutineScope()
    var count by remember { mutableStateOf(-1) }
    var busy by remember { mutableStateOf(false) }
    var msg by remember { mutableStateOf<String?>(null) }
    LaunchedEffect(Unit) { count = runCatching { c.channelRepo.epgCount() }.getOrDefault(0) }
    GroupLabel("Sources EPG")
    TextRow(c, "URL EPG (XMLTV) manuelle", "epg_url_manual", "", "http://serveur/xmltv.php?username=…&password=…")
    SelectRow(c, "Jours d'EPG à conserver", "epg_days", listOf("1", "3", "7", "14"), "3")
    SwitchRow(c, "Stocker les descriptions des programmes", "epg_store_desc", true)
    GroupLabel("Options de mise à jour")
    SelectRow(c, "Intervalle de mise à jour (heures)", "epg_interval", listOf("Aucun", "6", "12", "24"), "12")
    SwitchRow(c, "Mise à jour au démarrage de l'application", "epg_update_boot", true)
    SwitchRow(c, "Mise à jour au changement de liste", "epg_update_pl", true)
    ActionRow(if (busy) "Mise à jour en cours…" else "Mettre à jour l'EPG") {
        if (!busy) { busy = true; scope.launch {
            count = runCatching { c.channelRepo.refreshEpgNow() }.getOrDefault(count)
            c.settings.set("epg_last", nowLabel()); busy = false; msg = "EPG mis à jour."
        } }
    }
    ActionRow("Effacer l'EPG") { scope.launch { c.channelRepo.clearEpg(); count = 0; msg = "EPG effacé." } }
    GroupLabel("Statut")
    InfoRow("Programmes en base", if (count < 0) "…" else "$count")
    InfoRow("Dernière mise à jour", c.settings.get("epg_last", "Jamais"))
    msg?.let { Text(it, color = LeBorss.colors.success, modifier = Modifier.padding(top = 8.dp)) }
}

@Composable private fun ApparenceSec() {
    val c = container()
    SelectRow(c, "Couleurs du thème", "accent", AccentChoices.keys.toList(), "Bleu", "Change l'accent en direct")
    SelectRow(c, "Couleur de fond", "bg_color", com.leborss.app.ui.theme.BgChoices.keys.toList(), "Noir profond")
    SwitchRow(c, "Harmoniser le logo avec l'accent", "logo_tint", false,
        "Le logo de l'app prend la couleur choisie")
    SwitchRow(c, "Harmoniser l'icône du téléphone", "icon_follow", false,
        "L'icône d'accueil suit la couleur (appliquée quand tu quittes l'app)")
    SelectRow(c, "Taille du texte", "text_size", listOf("Petite", "Moyenne", "Grande", "Très grande"), "Moyenne")
    SelectRow(c, "Transparence de l'interface", "ui_opacity", listOf("0 %", "25 %", "50 %", "75 %"), "0 %")
    SwitchRow(c, "Effet verre (translucide)", "glass", false, "Panneaux givrés façon verre")
    val opts = listOf("0 %", "5 %", "10 %", "15 %", "20 %", "25 %", "30 %", "35 %", "40 %", "45 %",
        "50 %", "55 %", "60 %", "65 %", "70 %", "75 %", "80 %", "85 %", "90 %", "95 %", "100 %")
    GroupLabel("Opacité de la barre du milieu — par page")
    SelectRow(c, "Live — catégories", "op_cat_live", opts, "80 %")
    SelectRow(c, "Live — liste des chaînes", "op_list", opts, "80 %")
    SelectRow(c, "Films — catégories", "op_cat_films", opts, "80 %")
    SelectRow(c, "Séries — catégories", "op_cat_series", opts, "80 %")
    SelectRow(c, "Guide — chaînes", "op_cat_guide", opts, "80 %")
    SelectRow(c, "Réglages — menu", "op_cat_reglages", opts, "80 %")
    GroupLabel("Opacité du menu de gauche — par page")
    SelectRow(c, "Menu — Accueil", "op_rail_accueil", opts, "100 %")
    SelectRow(c, "Menu — Live", "op_rail_live", opts, "100 %")
    SelectRow(c, "Menu — Films", "op_rail_films", opts, "100 %")
    SelectRow(c, "Menu — Séries", "op_rail_series", opts, "100 %")
    SelectRow(c, "Menu — Guide", "op_rail_guide", opts, "100 %")
    SelectRow(c, "Menu — Favoris", "op_rail_favoris", opts, "100 %")
    SelectRow(c, "Menu — Recherche", "op_rail_recherche", opts, "100 %")
    SelectRow(c, "Menu — Réglages", "op_rail_reglages", opts, "100 %")
    GroupLabel("Contenu")
    SwitchRow(c, "Contenu français en premier", "fr_first", false,
        "Chaînes, films et séries FR en tête des listes")
    SwitchRow(c, "Afficher les logos des chaînes", "show_logos", true)
    SwitchRow(c, "Afficher les numéros de chaîne", "show_numbers", true)
    SwitchRow(c, "Afficher les notes (★) sur les affiches", "show_ratings", true)
}

@Composable private fun LecteurSec() {
    val c = container()
    SelectRow(c, "Mémoire tampon", "buffer", listOf("Petit", "Moyen", "Grand", "Très grand"), "Moyen")
    SelectRow(c, "Décodeur vidéo", "dec_video", listOf("Matériel", "Logiciel", "Auto"), "Matériel")
    SelectRow(c, "Décodeur audio", "dec_audio", listOf("Matériel", "Logiciel", "Auto"), "Matériel")
    SelectRow(c, "Format d'image", "aspect", listOf("Ajusté", "Remplir", "16:9", "4:3"), "Ajusté")
    SelectRow(c, "Fréquence d'images automatique (AFR)", "afr", listOf("Off", "Sans resync", "Avec resync"), "Off")
    SwitchRow(c, "Audio passthrough", "audio_passthrough", false)
    SwitchRow(c, "Piste audio surround par défaut", "audio_surround", false)
    SelectRow(c, "Sauts dans le temps (secondes)", "seek_step", listOf("10", "30", "60", "90"), "30")
    SwitchRow(c, "Utiliser un lecteur externe", "player_ext", false)
}

@Composable private fun TelecommandeSec() {
    val c = container()
    GroupLabel("Guide TV")
    SwitchRow(c, "Haut/Bas pour changer de chaîne dans le guide", "rc_guide_updown", true)
    GroupLabel("Lecteur")
    SwitchRow(c, "OK affiche les informations du programme", "rc_ok_info", true)
    SwitchRow(c, "Chaîne +/- pour changer de chaîne", "rc_chplus", true)
    GroupLabel("Replay / Catch-up")
    SwitchRow(c, "RW/FF/Pause pour se déplacer pendant un replay", "rc_rwff", true)
    SwitchRow(c, "Gauche/Droite pour se déplacer pendant un replay", "rc_leftright", false)
    SwitchRow(c, "Bas/Haut pour rechercher pendant le replay", "rc_downup_search", false)
}

@Composable private fun ParentalSec() {
    val c = container(); val scope = rememberCoroutineScope()
    val enabled = c.settings.bool("parental_on", false)
    var pin by remember { mutableStateOf("") }
    var saved by remember { mutableStateOf<String?>(null) }

    // --- Mode enfant ---
    val kidsOn = c.settings.bool("kids_mode", false)
    val savedPin = c.settings.get("parental_pin", "")
    var askExit by remember { mutableStateOf(false) }
    GroupLabel("Mode enfant")
    RowShell(onClick = {
        if (!kidsOn) c.settings.setBool("kids_mode", true)
        else if (savedPin.isBlank()) c.settings.setBool("kids_mode", false) else askExit = true
    }) {
        Box(Modifier.weight(1f)) { TitleCol("Mode enfant", "Masque les contenus adultes partout") }
        Switch(checked = kidsOn, onCheckedChange = { on ->
            if (on) c.settings.setBool("kids_mode", true)
            else if (savedPin.isBlank()) c.settings.setBool("kids_mode", false) else askExit = true
        })
    }
    if (askExit) {
        var p by remember { mutableStateOf("") }
        var err by remember { mutableStateOf(false) }
        AlertDialog(
            onDismissRequest = { askExit = false },
            containerColor = LeBorss.colors.surface,
            title = { Text("Quitter le mode enfant", color = LeBorss.colors.text) },
            text = {
                Column {
                    LeField(p, { if (it.length <= 4 && it.all(Char::isDigit)) { p = it; err = false } },
                        "Code PIN", password = true, keyboard = KeyboardType.NumberPassword)
                    if (err) Text("Code incorrect", color = LeBorss.colors.danger,
                        style = MaterialTheme.typography.labelMedium)
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    if (p == savedPin) { c.settings.setBool("kids_mode", false); askExit = false }
                    else err = true
                }) { Text("Valider") }
            },
            dismissButton = { TextButton({ askExit = false }) { Text("Annuler") } })
    }
    GroupLabel("Verrouillage")
    SwitchRow(c, "Activer le contrôle parental", "parental_on", false)
    if (enabled) {
        Text("Définir ou changer le code PIN (4 chiffres).", color = LeBorss.colors.textMuted,
            style = MaterialTheme.typography.bodyMedium, modifier = Modifier.padding(vertical = 8.dp))
        LeField(pin, { if (it.length <= 4 && it.all(Char::isDigit)) pin = it }, "Code PIN",
            password = true, keyboard = KeyboardType.NumberPassword)
        Spacer(Modifier.height(8.dp))
        PrimaryButton("Enregistrer le PIN", enabled = pin.length == 4) {
            scope.launch { c.settings.set("parental_pin", pin); saved = "PIN enregistré."; pin = "" }
        }
        saved?.let { Text(it, color = LeBorss.colors.success, modifier = Modifier.padding(top = 8.dp)) }
        GroupLabel("PIN requis pour")
        SwitchRow(c, "Ouvrir les Réglages", "pin_settings", false)
        SwitchRow(c, "Gérer les listes de lecture", "pin_playlists", false)
        SwitchRow(c, "Les catégories adultes (XXX)", "pin_adult", true)
    }
}

@Composable private fun DvrSec() {
    val c = container()
    Text("Options avancées façon TiviMate.", color = LeBorss.colors.textMuted,
        style = MaterialTheme.typography.bodyMedium, modifier = Modifier.padding(vertical = 8.dp))
    SwitchRow(c, "Recherche globale (chaînes, films, séries)", "feat_search", true)
    SwitchRow(c, "Rappels de programmes", "feat_reminders", true)
    SwitchRow(c, "Enregistrement (DVR)", "feat_dvr", false, "Nécessite un espace de stockage")
    SwitchRow(c, "VOD (films & séries)", "feat_vod", true)
    SelectRow(c, "Dossier d'enregistrement", "dvr_folder", listOf("Stockage interne", "Carte SD"), "Stockage interne")
}

@Composable private fun SauvegardeSec() {
    val c = container(); val ctx = LocalContext.current; val scope = rememberCoroutineScope()
    var msg by remember { mutableStateOf<String?>(null) }
    val file = remember { File(ctx.getExternalFilesDir(null), "leborss-backup.json") }
    val ser = MapSerializer(String.serializer(), String.serializer())
    Text("Exporte / restaure tous tes réglages dans un fichier local.", color = LeBorss.colors.textMuted,
        style = MaterialTheme.typography.bodyMedium, modifier = Modifier.padding(vertical = 8.dp))
    ActionRow("Sauvegarder les données", file.absolutePath) {
        scope.launch {
            runCatching { file.writeText(c.json.encodeToString(ser, c.settings.snapshot())) }
                .onSuccess { msg = "Sauvegarde écrite." }
                .onFailure { msg = "Échec : ${it.message}" }
        }
    }
    ActionRow("Restaurer les données", if (file.exists()) "Fichier trouvé" else "Aucun fichier") {
        scope.launch {
            runCatching { c.settings.restore(c.json.decodeFromString(ser, file.readText())) }
                .onSuccess { msg = "Données restaurées." }
                .onFailure { msg = "Aucune sauvegarde valide." }
        }
    }
    msg?.let { Text(it, color = LeBorss.colors.success, modifier = Modifier.padding(top = 8.dp)) }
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
        Text("Identifiant de cet appareil", color = LeBorss.colors.text, fontWeight = FontWeight.SemiBold)
        Text(deviceId, color = LeBorss.colors.text, style = MaterialTheme.typography.titleLarge)
        Text(status, color = LeBorss.colors.accent, style = MaterialTheme.typography.bodyMedium)
        var syncing by remember { mutableStateOf(false) }
        PrimaryButton(if (syncing) "Synchronisation…" else "Récupérer ma playlist / abonnement", enabled = !syncing) {
            syncing = true
            scope.launch {
                val changed = runCatching { com.leborss.app.data.BackendSync.sync(ctx, c) }.getOrDefault(false)
                val st = c.licenseRepo.status()
                status = when (st.state) {
                    LicenseState.LICENSED -> "Licence active"
                    LicenseState.TRIAL -> "Essai gratuit : encore ${st.trialDaysLeft} jour(s)"
                    LicenseState.EXPIRED -> "Essai terminé"
                    else -> "—"
                }
                syncing = false
                msg = if (changed) "Mis à jour depuis votre compte." else "Rien de nouveau (ID pas encore configuré ?)."
            }
        }
        LeField(code, { code = it }, "Code de licence (manuel)")
        PrimaryButton("Activer", enabled = code.isNotBlank()) {
            scope.launch { msg = if (c.licenseRepo.activate(code)) "Licence activée." else "Code invalide." }
        }
        msg?.let { Text(it, color = LeBorss.colors.success) }
    }
}

@Composable private fun AproposSec() {
    val c = container()
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    val version = runCatching {
        ctx.packageManager.getPackageInfo(ctx.packageName, 0).versionName
    }.getOrDefault("—")
    var upMsg by remember { mutableStateOf<String?>(null) }
    var checking by remember { mutableStateOf(false) }
    InfoRow("Application", "Le Borss — Votre univers IPTV")
    InfoRow("Version", version ?: "—")
    SwitchRow(c, "Envoyer des statistiques anonymes", "stats_anon", true)
    SwitchRow(c, "Mise à jour automatique de l'application", "auto_update", true)
    SwitchRow(c, "Participer au bêta-test", "beta", false)
    ActionRow(if (checking) "Vérification…" else "Rechercher des mises à jour") {
        if (!checking) {
            checking = true; upMsg = null
            scope.launch {
                val found = runCatching { com.leborss.app.UpdateChecker.checkAndPrompt(ctx) }.getOrDefault(false)
                checking = false
                if (!found) upMsg = "Vous êtes à jour."
            }
        }
    }
    upMsg?.let { Text(it, color = LeBorss.colors.success, modifier = Modifier.padding(vertical = 6.dp)) }
    ActionRow("Conditions d'utilisation") {
        runCatching { ctx.startActivity(android.content.Intent(android.content.Intent.ACTION_VIEW,
            android.net.Uri.parse("https://leborss-app.web.app/cgu.html"))) }
    }
    ActionRow("Politique de confidentialité") {
        runCatching { ctx.startActivity(android.content.Intent(android.content.Intent.ACTION_VIEW,
            android.net.Uri.parse("https://leborss-app.web.app/privacy.html"))) }
    }
}

@Composable private fun OrganiserSec() {
    val c = container()
    val sid by produceState(initialValue = com.leborss.app.ui.HomeCache.sourceId) { value = c.channelRepo.activeSource()?.id }
    var type by remember { mutableStateOf("films") }
    val names by remember(sid, type) {
        val s = sid
        when {
            s == null -> kotlinx.coroutines.flow.emptyFlow<List<String>>()
            type == "live" -> c.channelRepo.groupCounts(s).map { l -> l.map { it.category } }
            type == "series" -> c.channelRepo.seriesCategories(s).map { l -> l.map { it.name } }
            else -> c.channelRepo.movieCategories(s).map { l -> l.map { it.name } }
        }
    }.collectAsState(initial = emptyList())

    val key = "order_$type"
    val hkey = "hidden_$type"
    var order by remember(type) { mutableStateOf(com.leborss.app.ui.CatOrder.parse(c.settings.get(key, ""))) }
    var hidden by remember(type) { mutableStateOf(com.leborss.app.ui.HiddenCats.set(c.settings.get(hkey, ""))) }
    LaunchedEffect(names, type) { if (names.isNotEmpty()) order = com.leborss.app.ui.CatOrder.merge(order, names) }

    fun save(l: List<String>) { order = l; c.settings.set(key, com.leborss.app.ui.CatOrder.join(l)) }
    fun toggleHidden(nm: String) {
        hidden = if (nm in hidden) hidden - nm else hidden + nm
        c.settings.set(hkey, com.leborss.app.ui.HiddenCats.join(hidden))
    }
    fun move(i: Int, d: Int) {
        val j = i + d
        if (j < 0 || j >= order.size) return
        val m = order.toMutableList(); val t = m[i]; m[i] = m[j]; m[j] = t; save(m)
    }

    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(vertical = 4.dp)) {
        listOf("live" to "Chaînes", "films" to "Films", "series" to "Séries").forEach { (t, lbl) ->
            val sel = type == t
            Surface(color = if (sel) LeBorss.colors.accent else LeBorss.colors.surface2,
                shape = MaterialTheme.shapes.small, modifier = Modifier.clickable { type = t }) {
                Text(lbl, color = if (sel) LeBorss.colors.onAccent else LeBorss.colors.textMuted,
                    style = MaterialTheme.typography.labelMedium,
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp))
            }
        }
    }
    Text("↑ / ↓ pour ranger · la case pour activer/désactiver une catégorie. " +
        "Les désactivées n'apparaissent plus dans l'app.",
        color = LeBorss.colors.textMuted, style = MaterialTheme.typography.labelMedium,
        modifier = Modifier.padding(vertical = 8.dp))
    if (order.isEmpty()) {
        Text("Aucune catégorie (ajoute une source).", color = LeBorss.colors.textMuted,
            modifier = Modifier.padding(vertical = 8.dp))
    }
    order.forEachIndexed { i, nm ->
        val on = nm !in hidden
        Row(Modifier.fillMaxWidth().padding(vertical = 2.dp), verticalAlignment = Alignment.CenterVertically) {
            Checkbox(checked = on, onCheckedChange = { toggleHidden(nm) })
            Text(nm, color = if (on) LeBorss.colors.text else LeBorss.colors.textMuted, maxLines = 1,
                overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
            IconButton(onClick = { move(i, -1) }, enabled = i > 0) {
                Icon(Icons.Filled.KeyboardArrowUp, "Monter",
                    tint = if (i > 0) LeBorss.colors.accent else LeBorss.colors.textMuted)
            }
            IconButton(onClick = { move(i, 1) }, enabled = i < order.size - 1) {
                Icon(Icons.Filled.KeyboardArrowDown, "Descendre",
                    tint = if (i < order.size - 1) LeBorss.colors.accent else LeBorss.colors.textMuted)
            }
        }
        Divider(color = LeBorss.colors.border, thickness = 0.5.dp)
    }
}

private fun nowLabel(): String {
    val d = java.text.SimpleDateFormat("dd/MM/yyyy HH:mm", java.util.Locale.FRANCE)
    return d.format(java.util.Date())
}
