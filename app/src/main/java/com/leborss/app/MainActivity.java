package com.leborss.app;

import android.animation.ObjectAnimator;
import android.annotation.SuppressLint;
import android.app.PictureInPictureParams;
import android.content.*;
import android.content.pm.PackageManager;
import android.content.res.Configuration;
import android.media.AudioManager;
import android.os.Build;
import android.os.Bundle;
import android.speech.RecognitionListener;
import android.speech.RecognizerIntent;
import android.speech.SpeechRecognizer;
import android.util.Rational;
import android.view.KeyEvent;
import android.view.View;
import android.view.ViewGroup;
import android.view.WindowManager;
import android.webkit.*;
import android.widget.FrameLayout;
import androidx.appcompat.app.AppCompatActivity;
import androidx.media3.common.MediaItem;
import androidx.media3.common.MimeTypes;
import androidx.media3.common.PlaybackException;
import androidx.media3.common.Player;
import androidx.media3.exoplayer.ExoPlayer;
import androidx.media3.ui.PlayerView;
import androidx.work.*;
import org.json.JSONObject;
import java.io.File;
import java.util.*;
import java.util.concurrent.TimeUnit;

public class MainActivity extends AppCompatActivity {

    private WebView webView;
    private WebChromeClient.CustomViewCallback fullscreenCallback;
    private View fullscreenView;
    private ExoPlayer exoPlayer;
    private PlayerView playerView;
    private FrameLayout rootLayout;
    private boolean isInPip = false;
    private boolean pageReady = false;
    private String pendingHost, pendingUser, pendingPass, pendingM3u, pendingSourceType;
    private SpeechRecognizer speechRecognizer;
    private BroadcastReceiver recordingReceiver;

    // Fallback URL pour lecture : si HLS échoue → essaie TS
    private String fallbackUrl = null;

    @SuppressLint({"SetJavaScriptEnabled", "JavascriptInterface"})
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
        hideSystemUI();
        setContentView(R.layout.activity_main);
        rootLayout = findViewById(R.id.root_layout);

        setupExoPlayer();
        setupWebView();

        webView.loadUrl("https://leborss-app.web.app?lb_native=1");

        // Priorité : credentials passés directement depuis ActivationActivity
        String intentHost = getIntent().getStringExtra("xtream_host");
        String intentUser = getIntent().getStringExtra("xtream_user");
        String intentPass = getIntent().getStringExtra("xtream_pass");
        String intentM3u = getIntent().getStringExtra("m3u_url");
        String intentSourceType = getIntent().getStringExtra("source_type");
        if (intentM3u != null && !intentM3u.isEmpty() &&
                ("m3u".equals(intentSourceType) || (intentHost == null || intentHost.isEmpty()))) {
            pendingM3u = intentM3u;
            pendingSourceType = "m3u";
        } else if (intentHost != null && !intentHost.isEmpty()) {
            pendingHost = intentHost;
            pendingUser = intentUser;
            pendingPass = intentPass;
        } else {
            fetchAndInjectConfig();
        }
    }

    // ─── ExoPlayer ────────────────────────────────────────────────────────────

    private void setupExoPlayer() {
        // Inflate depuis XML pour avoir surface_type="texture_view" (TextureView compatible avec alpha/bringToFront)
        playerView = (PlayerView) getLayoutInflater().inflate(R.layout.player_view, rootLayout, false);
        playerView.setVisibility(View.GONE);
        rootLayout.addView(playerView);

        androidx.media3.exoplayer.DefaultRenderersFactory rf =
            new androidx.media3.exoplayer.DefaultRenderersFactory(this)
                .setExtensionRendererMode(
                    androidx.media3.exoplayer.DefaultRenderersFactory.EXTENSION_RENDERER_MODE_PREFER);
        // Buffer optimisé : démarrage rapide (1.5s) sans rebuffering
        androidx.media3.exoplayer.DefaultLoadControl loadControl =
            new androidx.media3.exoplayer.DefaultLoadControl.Builder()
                .setBufferDurationsMs(
                    15_000,   // min buffer avant lecture
                    60_000,   // max buffer
                    1_500,    // démarrage lecture dès 1.5s
                    3_000)    // rebuffer si chute sous 3s
                .setPrioritizeTimeOverSizeThresholds(true)
                .build();
        exoPlayer = new ExoPlayer.Builder(this)
            .setRenderersFactory(rf)
            .setLoadControl(loadControl)
            .build();
        playerView.setPlayer(exoPlayer);
        playerView.setResizeMode(androidx.media3.ui.AspectRatioFrameLayout.RESIZE_MODE_FIT);
        playerView.setUseController(true);
        playerView.setShowBuffering(androidx.media3.ui.PlayerView.SHOW_BUFFERING_ALWAYS);
        playerView.setControllerAutoShow(true);
        playerView.setControllerHideOnTouch(true);
        playerView.setControllerShowTimeoutMs(3000);
        playerView.setFullscreenButtonClickListener(isFullscreen -> {
            int mode = playerView.getResizeMode();
            if (mode == androidx.media3.ui.AspectRatioFrameLayout.RESIZE_MODE_FIT)
                playerView.setResizeMode(androidx.media3.ui.AspectRatioFrameLayout.RESIZE_MODE_FILL);
            else if (mode == androidx.media3.ui.AspectRatioFrameLayout.RESIZE_MODE_FILL)
                playerView.setResizeMode(androidx.media3.ui.AspectRatioFrameLayout.RESIZE_MODE_ZOOM);
            else
                playerView.setResizeMode(androidx.media3.ui.AspectRatioFrameLayout.RESIZE_MODE_FIT);
        });

        // Listener unique — pas de doublons
        exoPlayer.addListener(new Player.Listener() {
            @Override
            public void onPlayerError(PlaybackException error) {
                if (fallbackUrl != null) {
                    String fb = fallbackUrl;
                    fallbackUrl = null;
                    playUrl(fb, null);
                } else {
                    runOnUiThread(() -> android.widget.Toast.makeText(
                        MainActivity.this,
                        "Erreur : " + error.getMessage(),
                        android.widget.Toast.LENGTH_LONG).show());
                }
            }
        });
    }

    private void playUrl(String url, String fbUrl) {
        fallbackUrl = fbUrl;
        android.util.Log.d("LeBorss", "playUrl: " + url);
        exoPlayer.stop();
        exoPlayer.clearMediaItems();
        // Détection du type de flux
        MediaItem mediaItem;
        String urlLower = url.toLowerCase();
        if (urlLower.contains(".m3u8")) {
            // HLS explicite
            mediaItem = new MediaItem.Builder()
                .setUri(url)
                .setMimeType(MimeTypes.APPLICATION_M3U8)
                .build();
        } else if (urlLower.contains(".ts") || urlLower.contains("/ts/") || urlLower.contains("mpegts")) {
            // TS explicite
            mediaItem = new MediaItem.Builder()
                .setUri(url)
                .setMimeType(MimeTypes.VIDEO_MP2T)
                .build();
        } else if (urlLower.contains(".mp4") || urlLower.contains(".avi") || urlLower.contains(".webm")) {
            mediaItem = MediaItem.fromUri(url);
        } else if (urlLower.contains(".mkv")) {
            // MKV Xtream series: force Matroska MIME for proper demuxing
            mediaItem = new MediaItem.Builder()
                .setUri(url)
                .setMimeType("video/x-matroska")
                .build();
        } else {
            // Flux Xtream sans extension (ex: /live/user/pass/12345) → essayer HLS
            // Si HLS échoue, le fallbackUrl (TS) prendra le relais
            mediaItem = new MediaItem.Builder()
                .setUri(url)
                .setMimeType(MimeTypes.APPLICATION_M3U8)
                .build();
        }
        exoPlayer.setMediaItem(mediaItem);
        exoPlayer.prepare();
        exoPlayer.setPlayWhenReady(true);
    }

    private void showExoPlayer() {
        playerView.setAlpha(0f);
        playerView.setVisibility(View.VISIBLE);
        playerView.bringToFront();
        // Forcer le focus audio
        android.media.AudioManager am = (android.media.AudioManager) getSystemService(AUDIO_SERVICE);
        if (am != null) am.requestAudioFocus(null,
            android.media.AudioManager.STREAM_MUSIC,
            android.media.AudioManager.AUDIOFOCUS_GAIN);
        ObjectAnimator.ofFloat(playerView, "alpha", 0f, 1f).setDuration(300).start();
    }

    private void hideExoPlayer() {
        fallbackUrl = null;
        exoPlayer.stop();
        ObjectAnimator fadeOut = ObjectAnimator.ofFloat(playerView, "alpha", 1f, 0f);
        fadeOut.setDuration(250);
        fadeOut.addListener(new android.animation.AnimatorListenerAdapter() {
            @Override public void onAnimationEnd(android.animation.Animator a) {
                playerView.setVisibility(View.GONE);
                // Retour à l'accueil
                webView.post(() -> webView.loadUrl(
                    "javascript:(function(){" +
                    "var h=document.querySelector('.sbi[data-nav=\"home\"]');" +
                    "if(h)h.click();" +
                    "})()"));
            }
        });
        fadeOut.start();
    }

    // ─── WebView ──────────────────────────────────────────────────────────────

    @SuppressLint({"SetJavaScriptEnabled", "JavascriptInterface"})
    private void setupWebView() {
        webView = findViewById(R.id.webview);
        WebSettings ws = webView.getSettings();
        ws.setJavaScriptEnabled(true);
        ws.setDomStorageEnabled(true);
        ws.setMediaPlaybackRequiresUserGesture(false);
        ws.setMixedContentMode(WebSettings.MIXED_CONTENT_ALWAYS_ALLOW);
        ws.setCacheMode(WebSettings.LOAD_DEFAULT); // Respecte les en-têtes HTTP (no-cache)
        ws.setDatabaseEnabled(true);
        ws.setAllowFileAccess(true);
        ws.setAllowContentAccess(true);
        ws.setAllowFileAccessFromFileURLs(true);
        ws.setAllowUniversalAccessFromFileURLs(true);
        ws.setLoadWithOverviewMode(true);
        ws.setUseWideViewPort(true);
        ws.setBuiltInZoomControls(false);
        ws.setRenderPriority(WebSettings.RenderPriority.HIGH);
        webView.setOverScrollMode(WebView.OVER_SCROLL_NEVER);
        webView.setLayerType(android.view.View.LAYER_TYPE_HARDWARE, null);
        // Thread rendu prioritaire
        android.os.Process.setThreadPriority(android.os.Process.THREAD_PRIORITY_DISPLAY);

        // Interface JS → ExoPlayer
        webView.addJavascriptInterface(new Object() {
            @JavascriptInterface
            public void playStream(String url) {
                runOnUiThread(() -> { playUrl(url, null); showExoPlayer(); });
            }
            @JavascriptInterface
            public void playStreamFallback(String hlsUrl, String tsUrl) {
                runOnUiThread(() -> { playUrl(hlsUrl, tsUrl); showExoPlayer(); });
            }
            @JavascriptInterface
            public void stopStream() {
                runOnUiThread(() -> hideExoPlayer());
            }
            @JavascriptInterface
            public void selectSubtitle(int trackIndex) {
                runOnUiThread(() -> {
                    androidx.media3.common.TrackSelectionParameters.Builder p =
                        exoPlayer.getTrackSelectionParameters().buildUpon();
                    if (trackIndex < 0) {
                        p.setTrackTypeDisabled(androidx.media3.common.C.TRACK_TYPE_TEXT, true);
                    } else {
                        p.setTrackTypeDisabled(androidx.media3.common.C.TRACK_TYPE_TEXT, false);
                    }
                    exoPlayer.setTrackSelectionParameters(p.build());
                });
            }
        }, "AndroidPlayer");

        // Interface JS → SharedPreferences (persistance playlist lb8)
        android.content.SharedPreferences lb8 = getSharedPreferences("lb8_persist", MODE_PRIVATE);
        webView.addJavascriptInterface(new Object() {
            @JavascriptInterface
            public void save(String key, String value) {
                lb8.edit().putString(key, value).apply();
            }
            @JavascriptInterface
            public String load(String key) {
                return lb8.getString(key, "");
            }
            @JavascriptInterface
            public void clearAll() {
                // Appelé depuis les paramètres quand l'utilisateur réinitialise tout
                lb8.edit().clear().apply();
                getSharedPreferences("leborss_client", MODE_PRIVATE).edit().clear().apply();
            }
        }, "AndroidStorage");

        // ── Interface Enregistrement ──────────────────────────────────────────
        webView.addJavascriptInterface(new Object() {
            @JavascriptInterface
            public void startRecording(String url, String filename, int durationSec) {
                Intent intent = new Intent(MainActivity.this, RecordingService.class);
                intent.setAction(RecordingService.ACTION_START);
                intent.putExtra("url", url);
                intent.putExtra("filename", filename);
                intent.putExtra("duration", durationSec);
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O)
                    startForegroundService(intent);
                else
                    startService(intent);
            }
            @JavascriptInterface
            public void stopRecording() {
                startService(new Intent(MainActivity.this, RecordingService.class)
                    .setAction(RecordingService.ACTION_STOP));
            }
            @JavascriptInterface
            public String listRecordings() {
                File dir = getExternalFilesDir("recordings");
                if (dir == null || !dir.exists()) return "[]";
                File[] files = dir.listFiles();
                if (files == null) return "[]";
                StringBuilder sb = new StringBuilder("[");
                for (int i = 0; i < files.length; i++) {
                    File f = files[i];
                    if (i > 0) sb.append(",");
                    sb.append("{\"name\":").append(JSONObject.quote(f.getName()))
                      .append(",\"path\":").append(JSONObject.quote(f.getAbsolutePath()))
                      .append(",\"size\":").append(f.length())
                      .append(",\"created\":").append(f.lastModified())
                      .append("}");
                }
                return sb.append("]").toString();
            }
            @JavascriptInterface
            public void deleteRecording(String path) {
                new File(path).delete();
            }
            @JavascriptInterface
            public void playRecording(String path) {
                runOnUiThread(() -> {
                    playUrl("file://" + path, null);
                    showExoPlayer();
                });
            }
        }, "AndroidRecording");

        // ── Interface Rappels (WorkManager) ───────────────────────────────────
        webView.addJavascriptInterface(new Object() {
            @JavascriptInterface
            public void scheduleReminder(String reminderId, String channelName, String title, long remindAtMs) {
                long delayMs = remindAtMs - System.currentTimeMillis();
                if (delayMs < 0) return;
                Data data = new Data.Builder()
                    .putString("reminder_id",   reminderId)
                    .putString("channel_name",  channelName)
                    .putString("title",         title)
                    .build();
                OneTimeWorkRequest req = new OneTimeWorkRequest.Builder(ReminderWorker.class)
                    .setInitialDelay(delayMs, TimeUnit.MILLISECONDS)
                    .setInputData(data)
                    .addTag(reminderId)
                    .build();
                WorkManager.getInstance(MainActivity.this)
                    .enqueueUniqueWork(reminderId, ExistingWorkPolicy.REPLACE, req);
            }
            @JavascriptInterface
            public void cancelReminder(String reminderId) {
                WorkManager.getInstance(MainActivity.this).cancelAllWorkByTag(reminderId);
            }
        }, "AndroidReminder");

        // ── Interface Reconnaissance vocale ───────────────────────────────────
        webView.addJavascriptInterface(new Object() {
            @JavascriptInterface
            public void startSpeech() {
                runOnUiThread(() -> {
                    if (SpeechRecognizer.isRecognitionAvailable(MainActivity.this)) {
                        if (speechRecognizer != null) speechRecognizer.destroy();
                        speechRecognizer = SpeechRecognizer.createSpeechRecognizer(MainActivity.this);
                        speechRecognizer.setRecognitionListener(new RecognitionListener() {
                            @Override public void onReadyForSpeech(Bundle p) {}
                            @Override public void onBeginningOfSpeech() {}
                            @Override public void onRmsChanged(float v) {}
                            @Override public void onBufferReceived(byte[] b) {}
                            @Override public void onEndOfSpeech() {}
                            @Override public void onError(int err) {
                                webView.evaluateJavascript(
                                    "if(typeof onSpeechResult==='function')onSpeechResult('');", null);
                            }
                            @Override public void onResults(Bundle results) {
                                List<String> matches = results.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION);
                                String text = (matches != null && !matches.isEmpty()) ? matches.get(0) : "";
                                String escaped = text.replace("'", "\\'");
                                webView.evaluateJavascript(
                                    "if(typeof onSpeechResult==='function')onSpeechResult('" + escaped + "');", null);
                            }
                            @Override public void onPartialResults(Bundle p) {}
                            @Override public void onEvent(int t, Bundle e) {}
                        });
                        Intent i = new Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH);
                        i.putExtra(RecognizerIntent.EXTRA_LANGUAGE, "fr-FR");
                        i.putExtra(RecognizerIntent.EXTRA_LANGUAGE_PREFERENCE, "fr-FR");
                        i.putExtra(RecognizerIntent.EXTRA_ONLY_RETURN_LANGUAGE_PREFERENCE, true);
                        i.putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 1);
                        speechRecognizer.startListening(i);
                    }
                });
            }
        }, "AndroidSpeech");

        // ── Picture-in-Picture ────────────────────────────────────────────────
        webView.addJavascriptInterface(new Object() {
            @JavascriptInterface
            public void enterPip() {
                runOnUiThread(() -> MainActivity.this.enterPip());
            }
            @JavascriptInterface
            public boolean isSupported() {
                return Build.VERSION.SDK_INT >= Build.VERSION_CODES.O
                    && getPackageManager().hasSystemFeature(PackageManager.FEATURE_PICTURE_IN_PICTURE);
            }
        }, "AndroidPip");

        // ── BroadcastReceiver : résultats RecordingService → JS ───────────────
        recordingReceiver = new BroadcastReceiver() {
            @Override public void onReceive(Context ctx, Intent intent) {
                String event = intent.getStringExtra(RecordingService.EXTRA_EVENT);
                String path  = intent.getStringExtra(RecordingService.EXTRA_PATH);
                String msg   = intent.getStringExtra(RecordingService.EXTRA_MSG);
                if (event == null) return;
                String escaped = (path != null ? path : "").replace("'", "\\'");
                String msgEsc  = (msg  != null ? msg  : "").replace("'", "\\'");
                webView.evaluateJavascript(
                    "if(typeof onRecordingEvent==='function')onRecordingEvent('"
                    + event + "','" + escaped + "','" + msgEsc + "');", null);
            }
        };
        registerReceiver(recordingReceiver,
            new IntentFilter(RecordingService.BROADCAST_ACTION));

        webView.setWebChromeClient(new WebChromeClient() {
            @Override
            public void onShowCustomView(View view, CustomViewCallback cb) {
                fullscreenView = view;
                fullscreenCallback = cb;
                rootLayout.addView(view);
                webView.setVisibility(View.GONE);
            }
            @Override
            public void onHideCustomView() {
                if (fullscreenView != null) {
                    rootLayout.removeView(fullscreenView);
                    fullscreenView = null;
                }
                webView.setVisibility(View.VISIBLE);
                if (fullscreenCallback != null) {
                    fullscreenCallback.onCustomViewHidden();
                    fullscreenCallback = null;
                }
            }
        });

        webView.setWebViewClient(new WebViewClient() {
            @Override
            public boolean shouldOverrideUrlLoading(WebView v, WebResourceRequest r) {
                // Garde tout dans la WebView (pas d'ouverture navigateur externe)
                v.loadUrl(r.getUrl().toString());
                return true;
            }
            @Override
            public void onPageFinished(WebView view, String url) {
                pageReady = true;
                if (pendingM3u != null) {
                    injectM3U(pendingM3u);
                    pendingM3u = pendingSourceType = null;
                } else if (pendingHost != null) {
                    injectXtream(pendingHost, pendingUser, pendingPass);
                    pendingHost = pendingUser = pendingPass = null;
                }
            }
        });
    }

    // ─── Config Xtream ────────────────────────────────────────────────────────

    private void fetchAndInjectConfig() {
        android.content.SharedPreferences clientPrefs =
            getSharedPreferences("leborss_client", MODE_PRIVATE);
        String deviceId = clientPrefs.getString("device_id", "");

        if (deviceId.isEmpty()) return;

        android.content.SharedPreferences lb8Prefs =
            getSharedPreferences("lb8_persist", MODE_PRIVATE);
        String existingLb8 = lb8Prefs.getString("lb8", "");

        // Injecter si lb8 est absent OU si la liste de playlists est vide
        if (!existingLb8.isEmpty()) {
            try {
                org.json.JSONArray playlists = new org.json.JSONObject(existingLb8).optJSONArray("playlists");
                if (playlists != null && playlists.length() > 0) return; // playlists présentes → ne pas écraser
            } catch (Exception ignored) {
                return; // lb8 invalide → ne pas toucher
            }
        }

        // Première installation : injecter depuis Firebase credentials (ActivationActivity)
        String sourceType = clientPrefs.getString("source_type", "");
        String m3uUrl = clientPrefs.getString("m3u_url", "");
        String host = clientPrefs.getString("xtream_host", "");
        String user = clientPrefs.getString("xtream_user", "");
        String pass = clientPrefs.getString("xtream_pass", "");

        if ("m3u".equals(sourceType) && !m3uUrl.isEmpty()) {
            if (pageReady) { injectM3U(m3uUrl); }
            else { pendingM3u = m3uUrl; pendingSourceType = "m3u"; }
        } else if (!host.isEmpty() && !user.isEmpty() && !pass.isEmpty()) {
            if (pageReady) { injectXtream(host, user, pass); }
            else { pendingHost = host; pendingUser = user; pendingPass = pass; }
        }
    }

    private void injectXtream(String host, String user, String pass) {
        String hostJson = JSONObject.quote(host);
        String userJson = JSONObject.quote(user);
        String passJson = JSONObject.quote(pass);
        // Retry toutes les 500ms pendant 10s jusqu'à ce que loadAll soit disponible
        String js = "javascript:(function(){"
            + "var attempt=0;"
            + "function tryInject(){"
            +   "if(typeof loadAll==='function'&&typeof S!=='undefined'){"
            +     "var pl={name:'Ma Playlist',type:'xtream',xtream:{"
            +       "host:" + hostJson + ","
            +       "user:" + userJson + ","
            +       "pass:" + passJson
            +     "}};"
            +     "S.playlists=[pl];"
            +     "if(typeof save==='function')save();"
            +     "S.allCh=[];S.displayed=[];"
            +     "loadAll();"
            +   "}else if(attempt++<20){"
            +     "setTimeout(tryInject,500);"
            +   "}"
            + "}"
            + "tryInject();"
            + "})()";
        webView.loadUrl(js);
    }

    private void injectM3U(String m3uUrl) {
        String urlJson = JSONObject.quote(m3uUrl);
        String js = "javascript:(function(){"
            + "var attempt=0;"
            + "function tryInject(){"
            +   "if(typeof loadAll==='function'&&typeof S!=='undefined'){"
            +     "var pl={name:'Ma Playlist',type:'m3u',url:" + urlJson + "};"
            +     "S.playlists=[pl];"
            +     "if(typeof save==='function')save();"
            +     "S.allCh=[];S.displayed=[];"
            +     "loadAll();"
            +   "}else if(attempt++<20){"
            +     "setTimeout(tryInject,500);"
            +   "}"
            + "}"
            + "tryInject();"
            + "})()";
        webView.loadUrl(js);
    }

    // ─── PiP ──────────────────────────────────────────────────────────────────

    private void enterPip() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O
                && playerView.getVisibility() == View.VISIBLE
                && exoPlayer.isPlaying()) {
            if (!getPackageManager().hasSystemFeature(PackageManager.FEATURE_PICTURE_IN_PICTURE)) return;
            PictureInPictureParams params = new PictureInPictureParams.Builder()
                .setAspectRatio(new Rational(16, 9)).build();
            enterPictureInPictureMode(params);
        }
    }

    @Override
    public void onPictureInPictureModeChanged(boolean inPip, Configuration cfg) {
        super.onPictureInPictureModeChanged(inPip, cfg);
        isInPip = inPip;
        if (inPip) {
            playerView.setUseController(false);
            webView.setVisibility(View.GONE);
        } else {
            playerView.setUseController(true);
            if (playerView.getVisibility() != View.VISIBLE) webView.setVisibility(View.VISIBLE);
            hideSystemUI();
        }
    }

    // ─── Cycle de vie ─────────────────────────────────────────────────────────

    @Override
    public boolean onKeyDown(int keyCode, KeyEvent event) {
        // Volume télécommande TV
        if (keyCode == KeyEvent.KEYCODE_VOLUME_UP) {
            AudioManager am = (AudioManager) getSystemService(AUDIO_SERVICE);
            am.adjustStreamVolume(AudioManager.STREAM_MUSIC, AudioManager.ADJUST_RAISE, AudioManager.FLAG_SHOW_UI);
            return true;
        }
        if (keyCode == KeyEvent.KEYCODE_VOLUME_DOWN) {
            AudioManager am = (AudioManager) getSystemService(AUDIO_SERVICE);
            am.adjustStreamVolume(AudioManager.STREAM_MUSIC, AudioManager.ADJUST_LOWER, AudioManager.FLAG_SHOW_UI);
            return true;
        }
        if (keyCode == KeyEvent.KEYCODE_BACK) {
            if (playerView.getVisibility() == View.VISIBLE) { hideExoPlayer(); return true; }
            // Appeler la fonction JS tvHandleBack() pour fermer modales / défocaliser
            webView.evaluateJavascript(
                "(function(){ try{ return String(typeof tvHandleBack==='function'&&tvHandleBack()); }catch(e){return 'false';} })()",
                result -> runOnUiThread(() -> {})
            );
            return true; // Toujours consommer le BACK pour éviter de quitter l'app
        }
        return super.onKeyDown(keyCode, event);
    }

    @Override protected void onUserLeaveHint() { super.onUserLeaveHint(); enterPip(); }
    @Override protected void onResume() {
        super.onResume();
        webView.onResume();
        if (!isInPip) hideSystemUI();
    }
    @Override protected void onPause() {
        super.onPause();
        webView.onPause();
        if (!isInPip && exoPlayer.isPlaying()) exoPlayer.pause();
    }
    @Override protected void onDestroy() {
        super.onDestroy();
        if (recordingReceiver != null) unregisterReceiver(recordingReceiver);
        if (speechRecognizer  != null) speechRecognizer.destroy();
        webView.destroy();
        exoPlayer.release();
    }

    private void hideSystemUI() {
        getWindow().getDecorView().setSystemUiVisibility(
            View.SYSTEM_UI_FLAG_FULLSCREEN | View.SYSTEM_UI_FLAG_HIDE_NAVIGATION |
            View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY | View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN |
            View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION);
    }
}
