package com.leborss.app;

import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.content.Intent;
import android.os.Bundle;
import android.os.Handler;
import android.provider.Settings;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;
import androidx.appcompat.app.AppCompatActivity;

import org.json.JSONObject;
import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.net.HttpURLConnection;
import java.net.URL;

public class ActivationActivity extends AppCompatActivity {

    private String androidId;
    private static final String DB_URL = "https://olympique-du-montcel-default-rtdb.europe-west1.firebasedatabase.app/leborss/clients/";
    private Handler pollHandler = new Handler();
    private boolean activated = false;

    private Runnable pollRunnable = new Runnable() {
        @Override
        public void run() {
            if (!activated) {
                checkFirebase(false);
                pollHandler.postDelayed(this, 3000); // vérif toutes les 3 secondes
            }
        }
    };

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        getWindow().addFlags(128);
        getWindow().getDecorView().setSystemUiVisibility(4102);
        setContentView(R.layout.activity_activation);

        androidId = Settings.Secure.getString(getContentResolver(), Settings.Secure.ANDROID_ID);

        EditText deviceIdText = findViewById(R.id.device_id_text);
        Button btnCopy = findViewById(R.id.btn_copy);
        Button btnCheck = findViewById(R.id.btn_check);

        deviceIdText.setText(androidId);

        btnCopy.setOnClickListener(v -> {
            String id = deviceIdText.getText().toString().trim();
            ClipboardManager cm = (ClipboardManager) getSystemService(Context.CLIPBOARD_SERVICE);
            cm.setPrimaryClip(ClipData.newPlainText("ID", id));
            Toast.makeText(this, "ID copié !", Toast.LENGTH_SHORT).show();
        });

        btnCheck.setOnClickListener(v -> {
            androidId = deviceIdText.getText().toString().trim();
            checkFirebase(true);
        });

        // Vérification automatique toutes les 3 secondes
        pollHandler.post(pollRunnable);
    }

    private void checkFirebase(boolean showProgress) {
        ProgressBar progress = findViewById(R.id.check_progress);
        TextView status = findViewById(R.id.check_status);

        if (showProgress) progress.setVisibility(View.VISIBLE);

        new Thread(() -> {
            try {
                URL url = new URL(DB_URL + androidId + ".json");
                HttpURLConnection conn = (HttpURLConnection) url.openConnection();
                conn.setRequestMethod("GET");
                conn.setConnectTimeout(8000);
                conn.setReadTimeout(8000);

                BufferedReader br = new BufferedReader(new InputStreamReader(conn.getInputStream()));
                StringBuilder sb = new StringBuilder();
                String line;
                while ((line = br.readLine()) != null) sb.append(line);
                br.close();

                String json = sb.toString();
                boolean active = false;
                String xtreamHost = "", xtreamUser = "", xtreamPass = "", m3uUrl = "", sourceType = "";
                if (!json.equals("null") && !json.isEmpty()) {
                    JSONObject obj = new JSONObject(json);
                    active = obj.optBoolean("active", false);
                    xtreamHost = obj.optString("server", "");
                    xtreamUser = obj.optString("username", "");
                    xtreamPass = obj.optString("password", "");
                    m3uUrl = obj.optString("m3u", "");
                    sourceType = obj.optString("sourceType", "");
                }

                boolean isActive = active;
                String finalHost = xtreamHost, finalUser = xtreamUser, finalPass = xtreamPass;
                String finalM3u = m3uUrl, finalSourceType = sourceType;
                runOnUiThread(() -> {
                    progress.setVisibility(View.GONE);
                    if (isActive) {
                        activated = true;
                        pollHandler.removeCallbacks(pollRunnable);
                        // Sauvegarder les credentials pour MainActivity
                        android.content.SharedPreferences prefs =
                            getSharedPreferences("leborss_client", MODE_PRIVATE);
                        prefs.edit()
                            .putString("device_id", androidId)
                            .putString("xtream_host", finalHost)
                            .putString("xtream_user", finalUser)
                            .putString("xtream_pass", finalPass)
                            .putString("m3u_url", finalM3u)
                            .putString("source_type", finalSourceType)
                            .apply();
                        Intent intent = new Intent(ActivationActivity.this, com.leborss.app.ui.MainActivity.class);
                        intent.putExtra("xtream_host", finalHost);
                        intent.putExtra("xtream_user", finalUser);
                        intent.putExtra("xtream_pass", finalPass);
                        intent.putExtra("m3u_url", finalM3u);
                        intent.putExtra("source_type", finalSourceType);
                        startActivity(intent);
                        finish();
                    } else if (showProgress) {
                        status.setText("❌ Non activé. ID : " + androidId + "\nCommuniquez cet ID à votre administrateur.");
                    }
                });
            } catch (Exception e) {
                runOnUiThread(() -> {
                    progress.setVisibility(View.GONE);
                    if (showProgress) status.setText("⚠️ Erreur réseau : " + e.getMessage());
                });
            }
        }).start();
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        pollHandler.removeCallbacks(pollRunnable);
    }
}
