package com.leborss.app.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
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

@Composable
fun AddXtreamScreen(nav: NavController) {
    val c = container()
    val scope = rememberCoroutineScope()
    var name by remember { mutableStateOf("") }
    var server by remember { mutableStateOf("") }
    var user by remember { mutableStateOf("") }
    var pass by remember { mutableStateOf("") }
    var error by remember { mutableStateOf<String?>(null) }
    var loading by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier.fillMaxSize().padding(24.dp).verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text("Ajouter une source Xtream", style = MaterialTheme.typography.titleLarge, color = LeBorss.colors.text)
        Text("Vos identifiants circulent en clair si le portail est en HTTP.",
            style = MaterialTheme.typography.bodyMedium, color = LeBorss.colors.textMuted)
        LeField(name, { name = it }, "Nom (ex. Mon abonnement)")
        LeField(server, { server = it }, "Serveur (http://exemple:8080)", keyboard = KeyboardType.Uri)
        LeField(user, { user = it }, "Utilisateur")
        LeField(pass, { pass = it }, "Mot de passe", password = true)
        error?.let { Text(it, color = LeBorss.colors.danger, style = MaterialTheme.typography.bodyMedium) }
        Spacer(Modifier.height(4.dp))
        PrimaryButton("Charger les chaînes", loading = loading,
            enabled = server.isNotBlank() && user.isNotBlank() && pass.isNotBlank()) {
            loading = true; error = null
            scope.launch {
                try {
                    c.channelRepo.addXtream(name.ifBlank { "Xtream" }, server.trim(), user.trim(), pass.trim())
                    loading = false
                    nav.navigate(Routes.LIVE) { popUpTo(Routes.ADD_XTREAM) { inclusive = true } }
                } catch (e: XtreamException) {
                    loading = false; error = e.message ?: "Échec de connexion."
                } catch (e: Exception) {
                    loading = false; error = "Serveur injoignable."
                }
            }
        }
    }
}
