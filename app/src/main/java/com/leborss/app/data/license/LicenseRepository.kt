package com.leborss.app.data.license

import com.leborss.app.data.db.SettingDao
import com.leborss.app.data.db.SettingEntity

enum class LicenseState { NONE, TRIAL, EXPIRED, LICENSED }
data class LicenseStatus(val state: LicenseState, val trialDaysLeft: Int = 0)

/**
 * Logique licence. Implémentation locale pour la slice verticale ; sera branchée
 * sur Firebase (leborss-licence, jeton signé) en phase backend — mêmes signatures.
 */
class LicenseRepository(private val settings: SettingDao) {
    private val trialDays = 7

    suspend fun status(): LicenseStatus {
        if (settings.get(KEY_LICENSED) == "1") return LicenseStatus(LicenseState.LICENSED)
        val start = settings.get(KEY_TRIAL_START)?.toLongOrNull()
            ?: return LicenseStatus(LicenseState.NONE)
        val elapsedDays = ((now() - start) / DAY_MS).toInt()
        val left = trialDays - elapsedDays
        return if (left > 0) LicenseStatus(LicenseState.TRIAL, left)
        else LicenseStatus(LicenseState.EXPIRED)
    }

    suspend fun startTrial() {
        if (settings.get(KEY_TRIAL_START) == null)
            settings.put(SettingEntity(KEY_TRIAL_START, now().toString()))
    }

    /** Fake : accepte un code non vide. À remplacer par la vérif du jeton signé Firebase. */
    suspend fun activate(code: String): Boolean {
        if (code.isBlank()) return false
        settings.put(SettingEntity(KEY_LICENSED, "1"))
        return true
    }

    private fun now() = System.currentTimeMillis()
    companion object {
        private const val KEY_TRIAL_START = "trial_start"
        private const val KEY_LICENSED = "licensed"
        private const val DAY_MS = 86_400_000L
    }
}
