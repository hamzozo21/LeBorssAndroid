package com.leborss.app.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.navigation.NavController
import com.leborss.app.data.xtream.XtreamException
import com.leborss.app.ui.components.LeField
import com.leborss.app.ui.components.PrimaryButton
import com.leborss.app.ui.container
import com.leborss.app.ui.nav.Routes
import com.leborss.app.ui.theme.LeBorss
import kotlinx.coroutines.launch

private enum class SourceType(val label: String) { M3U("M3U"), XTREAM("Xtream"), STALKER("Portail MAC") }

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddXtreamScreen(nav: NavController) {
    val c = container()
    val scope = rememberCoroutineScope()
    var type by remember { mutableStateOf(SourceType.XTREAM) }
    var name by remember { mutableStateOf("") }
    var server by remember { mutableStateOf("") }
    var user by remember { mutableStateOf("") }
    var pass by remember { mutableStateOf("") }
    var m3uUrl by remember { mutableStateOf("") }
    var portal by remember { mutableStateOf("") }
    var mac by remember { mutableStateOf("") }
    var error by remember { mutableStateOf<String?>(null) }
    var loading by remember { mutableStateOf(false) }

    fun go(block: suspend () -> Unit) {
        loading = true; error = null
        scope.launch {
            try { block(); loading = false
                nav.navigate(Routes.HOME) { popUpTo(Routes.ADD_XTREAM) { inclusive = true } }
            } catch (e: XtreamException) { loading = false; error = e.message ?: "Échec."
            } catch (e: Exception) { loading = false; error = "Erreur : " + (e.message ?: e.javaClass.simpleName) }
        }
    }

    Column(
        modifier = Modifier.fillMaxSize().padding(horizontal = 24.dp, vertical = 20.dp)
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        horizontalAlignment = androidx.compose.ui.Alignment.CenterHorizontally,
    ) {
        androidx.compose.foundation.Image(
            painter = androidx.compose.ui.res.painterResource(com.leborss.app.R.drawable.leborss_logo),
            contentDescription = "Le Borss",
            modifier = Modifier.height(64.dp).padding(bottom = 4.dp),
        )
        Text("Ajouter une source", style = MaterialTheme.typography.titleLarge, color = LeBorss.colors.text)
        Text("Connecte ton abonnement IPTV", style = MaterialTheme.typography.bodyMedium,
            color = LeBorss.colors.textMuted, modifier = Modifier.padding(bottom = 4.dp))
        SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth()) {
            SourceType.entries.forEachIndexed { i, t ->
                SegmentedButton(
                    selected = type == t,
                    onClick = { type = t; error = null },
                    shape = SegmentedButtonDefaults.itemShape(i, SourceType.entries.size),
                ) { Text(t.label) }
            }
        }
        LeField(name, { name = it }, "Nom (optionnel)")
        when (type) {
            SourceType.XTREAM -> {
                Text("Vos identifiants circulent en clair si le portail est en HTTP.",
                    style = MaterialTheme.typography.bodyMedium, color = LeBorss.colors.textMuted)
                LeField(server, { server = it }, "Serveur (http://exemple:8080)", keyboard = KeyboardType.Uri)
                LeField(user, { user = it }, "Utilisateur")
                LeField(pass, { pass = it }, "Mot de passe", password = true)
            }
            SourceType.M3U -> {
                LeField(m3uUrl, { m3uUrl = it }, "URL de la liste M3U", keyboard = KeyboardType.Uri)
            }
            SourceType.STALKER -> {
                Text("Portail Stalker / Ministra. L'adresse MAC est celle fournie avec ton abonnement.",
                    style = MaterialTheme.typography.bodyMedium, color = LeBorss.colors.textMuted)
                LeField(portal, { portal = it }, "Portail (http://host:port/c/)", keyboard = KeyboardType.Uri)
                LeField(mac, { mac = it }, "Adresse MAC (00:1A:79:xx:xx:xx)")
            }
        }
        error?.let { Text(it, color = LeBorss.colors.danger, style = MaterialTheme.typography.bodyMedium) }
        Spacer(Modifier.height(4.dp))
        val enabled = when (type) {
            SourceType.XTREAM -> server.isNotBlank() && user.isNotBlank() && pass.isNotBlank()
            SourceType.M3U -> m3uUrl.isNotBlank()
            SourceType.STALKER -> portal.isNotBlank() && mac.isNotBlank()
        }
        PrimaryButton("Charger les chaînes", loading = loading, enabled = enabled) {
            when (type) {
                SourceType.XTREAM -> go { c.channelRepo.addXtream(name.ifBlank { "Xtream" }, server.trim(), user.trim(), pass.trim()) }
                SourceType.M3U -> go { c.channelRepo.addM3u(name.ifBlank { "M3U" }, m3uUrl.trim()) }
                SourceType.STALKER -> go { c.channelRepo.addStalker(name.ifBlank { "Portail" }, portal.trim(), mac.trim()) }
            }
        }
    }
}
