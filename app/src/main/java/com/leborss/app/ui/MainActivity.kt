package com.leborss.app.ui

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import com.leborss.app.PlayerApp
import kotlinx.coroutines.launch
import com.leborss.app.data.AppContainer
import com.leborss.app.ui.nav.AppNav
import com.leborss.app.ui.theme.AccentChoices
import com.leborss.app.ui.theme.LeBorss
import com.leborss.app.ui.theme.LeBorssTheme
import com.leborss.app.ui.theme.Mint
import com.leborss.app.ui.theme.OnMint

class MainActivity : ComponentActivity() {
    // La bascule d'icône se fait en arrière-plan : désactiver l'alias de lancement
    // pendant que l'app est au premier plan la fermerait.
    private fun syncIcon() {
        val s = (applicationContext as PlayerApp).container.settings
        val want = if (s.bool("icon_follow", false)) s.get("accent", "Bleu") else "Bleu"
        if (s.get("icon_applied", "") != want) {
            com.leborss.app.ui.IconAlias.apply(this, want)
            s.set("icon_applied", want)
        }
    }

    override fun onStop() { super.onStop(); syncIcon() }

    private fun applyImmersive() {
        // Plein écran immersif (look TiviMate) : barres système masquées, réapparaissent au swipe.
        androidx.core.view.WindowCompat.setDecorFitsSystemWindows(window, false)
        val ctrl = androidx.core.view.WindowInsetsControllerCompat(window, window.decorView)
        ctrl.hide(androidx.core.view.WindowInsetsCompat.Type.systemBars())
        ctrl.systemBarsBehavior =
            androidx.core.view.WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
    }

    override fun onWindowFocusChanged(hasFocus: Boolean) {
        super.onWindowFocusChanged(hasFocus)
        if (hasFocus) applyImmersive()
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // Bascule unique : harmonise tout avec le logo (bleu). Respecte ensuite les choix de l'utilisateur.
        val s0 = (applicationContext as PlayerApp).container.settings
        if (!s0.bool("harmony_blue_applied", false)) {
            s0.set("accent", "Bleu")
            s0.setBool("fr_first", true)   // contenu FR en premier par défaut (comme les apps de réf.)
            s0.setBool("harmony_blue_applied", true)
        }
        syncIcon()
        applyImmersive()
        // Vérification de mise à jour au démarrage (si activée) — silencieuse s'il n'y a rien.
        if (s0.bool("auto_update", true)) {
            kotlinx.coroutines.MainScope().launch {
                runCatching { com.leborss.app.UpdateChecker.checkAndPrompt(this@MainActivity) }
            }
        }
        val c = (applicationContext as PlayerApp).container
        setContent {
            // Lectures observées : changer l'accent / la taille recompose le thème en direct.
            val accentName = c.settings.get("accent", "Bleu")
            val sizeName = c.settings.get("text_size", "Moyenne")
            val (accent, onAccent) = AccentChoices[accentName] ?: (Mint to OnMint)
            val scale = when (sizeName) { "Petite" -> 0.9f; "Grande" -> 1.15f; "Très grande" -> 1.3f; else -> 1f }
            val pct = c.settings.get("ui_opacity", "0 %").filter { it.isDigit() }.toIntOrNull() ?: 0
            val surfaceAlpha = (1f - pct / 100f).coerceIn(0.2f, 1f)
            val glass = c.settings.bool("glass", false)
            val bgColor = com.leborss.app.ui.theme.BgChoices[c.settings.get("bg_color", "Noir profond")] ?: com.leborss.app.ui.theme.BgNight
            LeBorssTheme(accent = accent, onAccent = onAccent, textScale = scale, surfaceAlpha = surfaceAlpha, glass = glass, bg = bgColor) {
                Surface(modifier = Modifier.fillMaxSize(), color = LeBorss.colors.bg) {
                    AppNav()
                }
            }
        }
    }
}

@Composable
fun container(): AppContainer =
    (LocalContext.current.applicationContext as PlayerApp).container
