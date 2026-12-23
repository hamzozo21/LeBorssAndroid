package com.leborss.app.ui

import android.content.ComponentName
import android.content.Context
import android.content.pm.PackageManager

/** Bascule l'icône de lancement (alias) selon la couleur d'accent choisie. */
object IconAlias {
    val keys = listOf("Violet", "Vert", "Bleu", "Cyan", "Orange", "Rouge", "Rose")
    fun apply(ctx: Context, accent: String) {
        val target = if (accent in keys) accent else "Violet"
        val pm = ctx.packageManager
        keys.forEach { k ->
            val comp = ComponentName(ctx.packageName, "com.leborss.app.ui.Launcher_${k.lowercase()}")
            val state = if (k == target) PackageManager.COMPONENT_ENABLED_STATE_ENABLED
                else PackageManager.COMPONENT_ENABLED_STATE_DISABLED
            runCatching { pm.setComponentEnabledSetting(comp, state, PackageManager.DONT_KILL_APP) }
        }
    }
}
