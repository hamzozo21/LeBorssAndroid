package com.leborss.app.data.xtream

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

// Réponses de l'API publique Xtream Codes (player_api.php).
// Contre le serveur de l'utilisateur, jamais un endpoint privé tiers.

@Serializable
data class XtreamAuth(
    @SerialName("user_info") val userInfo: XtreamUserInfo? = null,
)

@Serializable
data class XtreamUserInfo(
    val auth: Int = 0,
    val status: String? = null,
    @SerialName("exp_date") val expDate: String? = null,
)

@Serializable
data class XtreamCategory(
    @SerialName("category_id") val categoryId: String,
    @SerialName("category_name") val categoryName: String,
)

@Serializable
data class XtreamStream(
    val num: Int? = null,
    val name: String,
    @SerialName("stream_id") val streamId: Long,
    @SerialName("stream_icon") val streamIcon: String? = null,
    @SerialName("epg_channel_id") val epgChannelId: String? = null,
    @SerialName("category_id") val categoryId: String? = null,
)

@Serializable
data class XtreamVodStream(
    val name: String,
    @SerialName("stream_id") val streamId: Long,
    @SerialName("stream_icon") val streamIcon: String? = null,
    @SerialName("category_id") val categoryId: String? = null,
    @SerialName("container_extension") val containerExtension: String? = "mp4",
)

@Serializable
data class XtreamSeriesItem(
    val name: String,
    @SerialName("series_id") val seriesId: Long,
    val cover: String? = null,
    @SerialName("category_id") val categoryId: String? = null,
)

@Serializable
data class XtreamSeriesInfo(
    val episodes: Map<String, List<XtreamEpisode>> = emptyMap(),
)

@Serializable
data class XtreamEpisode(
    val id: String,
    val title: String? = null,
    @SerialName("container_extension") val containerExtension: String? = "mp4",
    val season: Int? = null,
)
