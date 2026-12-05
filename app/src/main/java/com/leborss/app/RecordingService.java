package com.leborss.app;

import android.app.*;
import android.content.*;
import android.os.*;
import android.util.Log;
import androidx.core.app.NotificationCompat;
import java.io.*;
import java.net.HttpURLConnection;
import java.net.URL;
import java.text.SimpleDateFormat;
import java.util.*;

/**
 * Service de premier plan qui télécharge un flux IPTV vers un fichier .ts local.
 * Fonctionne pour les flux direct HTTP/MPEG-TS et HLS bruts.
 *
 * Actions :
 *   ACTION_START — démarre l'enregistrement
 *   ACTION_STOP  — arrête l'enregistrement en cours
 */
public class RecordingService extends Service {

    public static final String ACTION_START = "RECORD_START";
    public static final String ACTION_STOP  = "RECORD_STOP";

    static final String CHANNEL_ID = "leborss_recording";
    static final int NOTIF_ID = 42;
    static final String TAG = "RecordingService";

    // Résultats renvoyés au JS via broadcast
    public static final String BROADCAST_ACTION = "com.leborss.app.RECORDING_EVENT";
    public static final String EXTRA_EVENT  = "event";   // "started"|"stopped"|"error"
    public static final String EXTRA_PATH   = "path";
    public static final String EXTRA_MSG    = "msg";

    private volatile boolean recording = false;
    private Thread recordThread;
    private String currentFile;

    @Override
    public int onStartCommand(Intent intent, int flags, int startId) {
        if (intent == null) return START_NOT_STICKY;
        String action = intent.getAction();
        if (ACTION_START.equals(action)) {
            String streamUrl  = intent.getStringExtra("url");
            String filename   = intent.getStringExtra("filename");
            int    duration   = intent.getIntExtra("duration", 0); // seconds, 0=manual
            startRecording(streamUrl, filename, duration);
        } else if (ACTION_STOP.equals(action)) {
            stopRecording();
        }
        return START_NOT_STICKY;
    }

    private void startRecording(String streamUrl, String filename, int durationSec) {
        if (recording) { stopRecording(); }
        createNotificationChannel();

        Notification notif = new NotificationCompat.Builder(this, CHANNEL_ID)
            .setContentTitle("LeBorss — Enregistrement")
            .setContentText(filename != null ? filename : "En cours…")
            .setSmallIcon(android.R.drawable.ic_media_play)
            .setOngoing(true)
            .build();
        startForeground(NOTIF_ID, notif);

        // Dossier de sortie : stockage externe de l'app
        File dir = getExternalFilesDir("recordings");
        if (dir != null) dir.mkdirs();
        if (filename == null || filename.isEmpty()) {
            filename = new SimpleDateFormat("yyyyMMdd_HHmmss", Locale.FRENCH).format(new Date()) + ".ts";
        }
        if (!filename.endsWith(".ts") && !filename.endsWith(".mp4")) filename += ".ts";
        currentFile = (dir != null ? dir : getCacheDir()).getAbsolutePath() + "/" + filename;

        final String url     = streamUrl;
        final String outPath = currentFile;
        final int    maxSec  = durationSec;

        recording = true;
        recordThread = new Thread(() -> {
            HttpURLConnection conn = null;
            FileOutputStream fos = null;
            try {
                conn = (HttpURLConnection) new URL(url).openConnection();
                conn.setConnectTimeout(10_000);
                conn.setReadTimeout(30_000);
                conn.setRequestProperty("User-Agent", "LeBorss/4.0");
                conn.connect();

                fos = new FileOutputStream(outPath);
                byte[] buf = new byte[8192];
                InputStream in = conn.getInputStream();
                long startMs = System.currentTimeMillis();
                int n;
                while (recording && (n = in.read(buf)) != -1) {
                    fos.write(buf, 0, n);
                    if (maxSec > 0 && (System.currentTimeMillis() - startMs) >= maxSec * 1000L) break;
                }
                fos.flush();
                broadcast("stopped", outPath, null);
            } catch (Exception e) {
                Log.e(TAG, "Recording error", e);
                broadcast("error", outPath, e.getMessage());
            } finally {
                try { if (fos  != null) fos.close(); } catch (Exception ignored) {}
                try { if (conn != null) conn.disconnect(); } catch (Exception ignored) {}
                recording = false;
                stopForeground(true);
                stopSelf();
            }
        });
        recordThread.setDaemon(true);
        recordThread.start();
        broadcast("started", outPath, null);
    }

    private void stopRecording() {
        recording = false;
        if (recordThread != null) recordThread.interrupt();
    }

    private void broadcast(String event, String path, String msg) {
        Intent i = new Intent(BROADCAST_ACTION);
        i.putExtra(EXTRA_EVENT, event);
        i.putExtra(EXTRA_PATH,  path);
        i.putExtra(EXTRA_MSG,   msg != null ? msg : "");
        sendBroadcast(i);
    }

    private void createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            NotificationChannel ch = new NotificationChannel(
                CHANNEL_ID, "Enregistrements LeBorss",
                NotificationManager.IMPORTANCE_LOW);
            getSystemService(NotificationManager.class).createNotificationChannel(ch);
        }
    }

    @Override public IBinder onBind(Intent i) { return null; }

    @Override public void onDestroy() {
        super.onDestroy();
        recording = false;
    }
}
