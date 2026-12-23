package com.leborss.app.data.xtream

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.JsonElement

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
    val rating: JsonElement? = null,
)

@Serializable
data class XtreamSeriesItem(
    val name: String,
    @SerialName("series_id") val seriesId: Long,
    val cover: String? = null,
    @SerialName("category_id") val categoryId: String? = null,
    val rating: JsonElement? = null,
)

@Serializable
data class XtreamSeriesInfo(
    val episodes: Map<String, List<XtreamEpisode>> = emptyMap(),
    val info: XSeriesInfoBlock? = null,
)

@Serializable
data class XSeriesInfoBlock(
    val plot: String? = null,
    val cast: String? = null,
    val genre: String? = null,
    val director: String? = null,
    @SerialName("releaseDate") val releaseDate: String? = null,
    @SerialName("backdrop_path") val backdrop: List<String> = emptyList(),
    val rating: JsonElement? = null,
)

@Serializable
data class XtreamEpisode(
    val id: String,
    val title: String? = null,
    @SerialName("container_extension") val containerExtension: String? = "mp4",
    val season: Int? = null,
    @SerialName("episode_num") val episodeNum: JsonElement? = null,
    val info: XEpisodeInfo? = null,
)

@Serializable
data class XEpisodeInfo(
    val plot: String? = null,
    val duration: String? = null,
    @SerialName("movie_image") val movieImage: String? = null,
)

@Serializable
data class XtreamVodInfoResp(val info: XVodInfo? = null)

@Serializable
data class XVodInfo(
    val plot: String? = null,
    val genre: String? = null,
    val rating: String? = null,
    val duration: String? = null,
    val cast: String? = null,
    val actors: String? = null,
    val director: String? = null,
    @SerialName("backdrop_path") val backdrop: List<String> = emptyList(),
    @SerialName("releasedate") val releaseDate: String? = null,
)
