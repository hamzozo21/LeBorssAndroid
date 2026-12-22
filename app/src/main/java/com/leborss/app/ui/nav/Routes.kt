package com.leborss.app.ui.nav

object Routes {
    const val SPLASH = "splash"
    const val LICENSE = "license"
    const val ADD_XTREAM = "add_xtream"
    const val LIVE = "live"
    const val PLAYER = "player?url={url}&title={title}"
    fun player(url: String, title: String): String {
        val u = java.net.URLEncoder.encode(url, "UTF-8")
        val t = java.net.URLEncoder.encode(title, "UTF-8")
        return "player?url=$u&title=$t"
    }
}
