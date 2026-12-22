package com.leborss.app.ui.nav

object Routes {
    const val SPLASH = "splash"
    const val LICENSE = "license"
    const val ADD_XTREAM = "add_xtream"
    const val HOME = "home"
    const val LIVE = "live"
    const val PLAYER = "player?url={url}&title={title}"
    const val MOVIE_DETAIL = "movie/{id}"
    fun movieDetail(id: Long) = "movie/$id"
    const val SERIES_DETAIL = "series/{ref}/{title}"
    fun seriesDetail(ref: Long, title: String) =
        "series/$ref/${java.net.URLEncoder.encode(title, "UTF-8")}"
    fun player(url: String, title: String): String {
        val u = java.net.URLEncoder.encode(url, "UTF-8")
        val t = java.net.URLEncoder.encode(title, "UTF-8")
        return "player?url=$u&title=$t"
    }
}
