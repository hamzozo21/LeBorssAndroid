package com.leborss.app.ui

import android.os.Bundle
import android.view.View
import android.view.WindowManager
import android.widget.LinearLayout
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import androidx.fragment.app.Fragment
import androidx.lifecycle.lifecycleScope
import com.leborss.app.R
import com.leborss.app.data.ChannelRepo
import com.leborss.app.data.ChannelType
import kotlinx.coroutines.launch

class MainActivity : AppCompatActivity() {

    private val homeFragment = HomeFragment()
    private val liveFragment = ChannelListFragment.forType(ChannelType.LIVE)
    private val moviesFragment = ChannelListFragment.forType(ChannelType.MOVIE)
    private val seriesFragment = ChannelListFragment.forType(ChannelType.SERIES)
    private val settingsFragment = SettingsFragment()

    private var currentNavId = R.id.nav_btn_home
    private val navButtons = mutableMapOf<Int, LinearLayout>()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        // Forcer le fond noir — Android TV écrase le thème avec son fond bleu
        window.decorView.setBackgroundColor(android.graphics.Color.parseColor("#05080A"))
        window.setBackgroundDrawable(android.graphics.drawable.ColorDrawable(android.graphics.Color.parseColor("#05080A")))
        hideSystemUI()
        setContentView(R.layout.activity_main_native)

        setupSidebar()

        // Afficher Home par défaut
        showFragment(homeFragment, "home")
        setSelected(R.id.nav_btn_home)

        // Charger playlist depuis SharedPreferences (activation précédente)
        lifecycleScope.launch {
            val loaded = ChannelRepo.loadFromPrefs(applicationContext)
            if (loaded) refreshAllFragments()
        }

        // M3U passé directement depuis ActivationActivity
        val m3u = intent.getStringExtra("m3u_url")
        val host = intent.getStringExtra("xtream_host")
        val user = intent.getStringExtra("xtream_user")
        val pass = intent.getStringExtra("xtream_pass")

        when {
            !m3u.isNullOrBlank() -> lifecycleScope.launch {
                ChannelRepo.load(m3u, applicationContext)
                refreshAllFragments()
            }
            !host.isNullOrBlank() && !user.isNullOrBlank() -> {
                val url = "${host.trimEnd('/')}/get.php?username=$user&password=$pass&type=m3u_plus&output=ts"
                lifecycleScope.launch {
                    ChannelRepo.load(url, applicationContext)
                    refreshAllFragments()
                }
            }
        }
    }

    private fun setupSidebar() {
        navButtons[R.id.nav_btn_home] = findViewById<LinearLayout>(R.id.nav_btn_home)
        navButtons[R.id.nav_btn_live] = findViewById<LinearLayout>(R.id.nav_btn_live)
        navButtons[R.id.nav_btn_movies] = findViewById<LinearLayout>(R.id.nav_btn_movies)
        navButtons[R.id.nav_btn_series] = findViewById<LinearLayout>(R.id.nav_btn_series)
        navButtons[R.id.nav_btn_settings] = findViewById<LinearLayout>(R.id.nav_btn_settings)

        navButtons[R.id.nav_btn_home]?.setOnClickListener { navigateTo(R.id.nav_btn_home) }
        navButtons[R.id.nav_btn_live]?.setOnClickListener { navigateTo(R.id.nav_btn_live) }
        navButtons[R.id.nav_btn_movies]?.setOnClickListener { navigateTo(R.id.nav_btn_movies) }
        navButtons[R.id.nav_btn_series]?.setOnClickListener { navigateTo(R.id.nav_btn_series) }
        navButtons[R.id.nav_btn_settings]?.setOnClickListener { navigateTo(R.id.nav_btn_settings) }
    }

    fun navigateTo(navBtnId: Int) {
        val (fragment, tag) = when (navBtnId) {
            R.id.nav_btn_home -> homeFragment to "home"
            R.id.nav_btn_live -> liveFragment to "live"
            R.id.nav_btn_movies -> moviesFragment to "movies"
            R.id.nav_btn_series -> seriesFragment to "series"
            R.id.nav_btn_settings -> settingsFragment to "settings"
            else -> return
        }
        showFragment(fragment, tag)
        setSelected(navBtnId)
    }

    private fun setSelected(id: Int) {
        currentNavId = id
        val activeColor = android.graphics.Color.parseColor("#00F082")
        val inactiveColor = android.graphics.Color.parseColor("#40FFFFFF")
        navButtons.forEach { (btnId, btn) ->
            val active = (btnId == id)
            btn.isSelected = active
            // Mettre à jour les couleurs icône + label
            (btn.getChildAt(0) as? TextView)?.setTextColor(if (active) activeColor else inactiveColor)
            (btn.getChildAt(1) as? TextView)?.setTextColor(if (active) activeColor else inactiveColor)
        }
    }

    private fun showFragment(fragment: Fragment, tag: String) {
        val tx = supportFragmentManager.beginTransaction()
        supportFragmentManager.fragments.forEach { tx.hide(it) }
        val existing = supportFragmentManager.findFragmentByTag(tag)
        if (existing == null) tx.add(R.id.fragment_container, fragment, tag)
        else tx.show(existing)
        tx.commitAllowingStateLoss()
    }

    fun onPlaylistLoaded() {
        refreshAllFragments()
    }

    private fun refreshAllFragments() {
        // Post sur le main thread après que les fragments soient attachés
        window.decorView.post {
            homeFragment.populateContent()
            liveFragment.reload()
            moviesFragment.reload()
            seriesFragment.reload()
        }
    }

    private fun hideSystemUI() {
        @Suppress("DEPRECATION")
        window.decorView.systemUiVisibility = (
            View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY
            or View.SYSTEM_UI_FLAG_LAYOUT_STABLE
            or View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN
        )
    }
}
