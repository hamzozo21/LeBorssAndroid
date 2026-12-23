package com.leborss.app

import android.app.DownloadManager
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.net.Uri
import android.os.Environment
import android.app.AlertDialog
import androidx.core.content.FileProvider
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.File
import java.net.URL
import kotlin.coroutines.resume

object UpdateChecker {

    private const val VERSION_URL = "https://raw.githubusercontent.com/hamzozo21/LeBorssAndroid/main/hosting/version.json"

    data class VersionInfo(
        val versionCode: Int,
        val versionName: String,
        val apkUrl: String,
        val changelog: String
    )

    /**
     * Vérifie si une mise à jour est disponible.
     * Si oui, affiche un dialogue et ATTEND que l'utilisateur réponde.
     * Retourne true si un dialogue a été affiché (et que l'utilisateur a répondu).
     */
    suspend fun checkAndPrompt(context: Context): Boolean {
        val info = fetchVersion() ?: return false
        val current = try {
            context.packageManager.getPackageInfo(context.packageName, 0).versionCode
        } catch (e: Exception) {
            return false
        }
        if (info.versionCode <= current) return false

        // Afficher le dialogue et ATTENDRE la réponse de l'utilisateur
        return withContext(Dispatchers.Main) {
            suspendCancellableCoroutine { cont ->
                val dialog = AlertDialog.Builder(context)
                    .setTitle("🆕 Mise à jour — v${info.versionName}")
                    .setMessage("${info.changelog}\n\nVoulez-vous mettre à jour maintenant ?")
                    .setPositiveButton("✓ Mettre à jour") { _, _ ->
                        // Téléchargement + installation dans l'app (repli navigateur si l'URL est absente)
                        if (info.apkUrl.startsWith("http")) {
                            runCatching { downloadAndInstall(context, info.apkUrl, info.versionName) }
                                .onFailure { openUrl(context, "https://leborss-app.web.app/dl.html") }
                        } else openUrl(context, "https://leborss-app.web.app/dl.html")
                        if (cont.isActive) cont.resume(true)
                    }
                    .setNegativeButton("Plus tard") { _, _ ->
                        if (cont.isActive) cont.resume(true)
                    }
                    .setCancelable(false) // Empêche la fermeture accidentelle
                    .create()

                cont.invokeOnCancellation { dialog.dismiss() }
                dialog.show()
            }
        }
    }

    private fun openUrl(context: Context, url: String) {
        runCatching {
            context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url))
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
        }
    }

    private suspend fun fetchVersion(): VersionInfo? = withContext(Dispatchers.IO) {
        try {
            val json = URL(VERSION_URL).readText()
            val obj = JSONObject(json)
            VersionInfo(
                versionCode = obj.getInt("versionCode"),
                versionName = obj.getString("versionName"),
                apkUrl = obj.getString("apkUrl"),
                changelog = obj.optString("changelog", "Nouvelles améliorations")
            )
        } catch (e: Exception) {
            null
        }
    }

    private fun downloadAndInstall(context: Context, apkUrl: String, version: String) {
        val fileName = "LeBorss-v$version.apk"
        val file = File(context.getExternalFilesDir(Environment.DIRECTORY_DOWNLOADS), fileName)
        if (file.exists()) file.delete()

        val dm = context.getSystemService(Context.DOWNLOAD_SERVICE) as DownloadManager
        val request = DownloadManager.Request(Uri.parse(apkUrl))
            .setTitle("LeBorss v$version")
            .setDescription("Mise à jour en cours…")
            .setDestinationUri(Uri.fromFile(file))
            .setNotificationVisibility(DownloadManager.Request.VISIBILITY_VISIBLE_NOTIFY_COMPLETED)
            .setAllowedOverMetered(true)
            .setAllowedOverRoaming(true)

        val downloadId = dm.enqueue(request)

        val receiver = object : BroadcastReceiver() {
            override fun onReceive(ctx: Context, intent: Intent) {
                val id = intent.getLongExtra(DownloadManager.EXTRA_DOWNLOAD_ID, -1)
                if (id == downloadId) {
                    context.unregisterReceiver(this)
                    installApk(context, file)
                }
            }
        }
        if (android.os.Build.VERSION.SDK_INT >= 33) {
            context.registerReceiver(
                receiver,
                IntentFilter(DownloadManager.ACTION_DOWNLOAD_COMPLETE),
                Context.RECEIVER_NOT_EXPORTED
            )
        } else {
            @Suppress("UnspecifiedRegisterReceiverFlag")
            context.registerReceiver(
                receiver,
                IntentFilter(DownloadManager.ACTION_DOWNLOAD_COMPLETE)
            )
        }
    }

    private fun installApk(context: Context, file: File) {
        if (!file.exists()) return
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.provider", file)
        val intent = Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(uri, "application/vnd.android.package-archive")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(intent)
    }
}
