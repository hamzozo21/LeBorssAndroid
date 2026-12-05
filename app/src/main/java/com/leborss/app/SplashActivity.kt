package com.leborss.app

import android.content.Intent
import android.os.Bundle
import android.widget.ImageView
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

class SplashActivity : AppCompatActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.addFlags(128)
        @Suppress("DEPRECATION")
        window.decorView.systemUiVisibility = 4102
        setContentView(R.layout.activity_splash)

        val logo = findViewById<ImageView>(R.id.splash_logo)
        val tagline = findViewById<TextView>(R.id.splash_tagline)
        logo.animate().alpha(1f).setDuration(800).start()
        tagline.animate().alpha(1f).setStartDelay(400).setDuration(600).start()

        lifecycleScope.launch {
            delay(1500) // Laisser le logo s'afficher

            // Vérifier la mise à jour — attend que l'utilisateur réponde au dialogue
            val hasUpdate = UpdateChecker.checkAndPrompt(this@SplashActivity)

            // Si pas de mise à jour, petite pause puis continuer
            if (!hasUpdate) delay(500)

            // Ne pas naviguer si l'activité est en train de se faire fermer
            if (!isFinishing && !isDestroyed) {
                startActivity(Intent(this@SplashActivity, ActivationActivity::class.java))
                finish()
            }
        }
    }
}
