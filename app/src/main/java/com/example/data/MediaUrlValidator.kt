package com.example.data

import android.net.Uri

enum class LinkSupportStatus {
    DIRECT_PLAYABLE,
    HLS_ADAPTIVE,
    OFFICIAL_EMBED_SUPPORTED,
    OFFICIAL_EMBED_ONLY,
    DRM_RESTRICTED,
    INVALID
}

enum class EmbedProvider(val label: String) {
    YOUTUBE("YouTube"),
    VIMEO("Vimeo"),
    DAILYMOTION("Dailymotion"),
    TWITCH("Twitch")
}

data class EmbedSpec(
    val provider: EmbedProvider,
    val videoId: String,
    val embedUrl: String,
    val canonicalWatchUrl: String,
    val allowedHosts: Set<String>,
    val startSeconds: Long = 0L,
    val isTwitchChannel: Boolean = false,
    val isTwitchClip: Boolean = false
) {
    val platformLabel: String get() = provider.label
    val supportsJsSync: Boolean get() = provider == EmbedProvider.YOUTUBE
}

data class MediaUrlCheckResult(
    val status: LinkSupportStatus,
    val sourceType: String,
    val title: String,
    val explanation: String,
    val alternativeSuggestion: String? = null,
    val canPlayInExoPlayer: Boolean = false,
    val canOpenRoom: Boolean = false,
    val embedSpec: EmbedSpec? = null
)

object MediaUrlValidator {
    const val EMBED_PARENT_DOMAIN = "watchnest.app"

    private val drmDomains = listOf(
        "netflix.com", "disneyplus.com", "primevideo.com", "amazon.com/gp/video",
        "max.com", "hbomax.com", "hulu.com", "tv.apple.com", "spotify.com",
        "exxen.com", "blutv.com", "gain.tv", "mubi.com", "todtv.com.tr"
    )

    private val directVideoExts = listOf(".mp4", ".webm", ".ogg", ".mov", ".m4v", ".mkv")

    private val youtubeIdRegex = Regex("^[a-zA-Z0-9_-]{11}$")
    private val vimeoIdRegex = Regex("^[0-9]{5,15}$")
    private val dailymotionIdRegex = Regex("^[a-zA-Z0-9]{4,16}$")
    private val twitchVodRegex = Regex("^[0-9]{5,16}$")
    private val twitchChannelRegex = Regex("^[a-zA-Z0-9_]{3,25}$")
    private val twitchClipRegex = Regex("^[a-zA-Z0-9_-]{4,120}$")

    fun resolveEmbedSpec(rawUrl: String): EmbedSpec? {
        val url = rawUrl.trim()
        if (url.isBlank()) return null
        val parsed = runCatching { Uri.parse(url) }.getOrNull() ?: return null
        val scheme = parsed.scheme?.lowercase() ?: return null
        if (scheme != "https" && scheme != "http") return null
        val host = parsed.host?.lowercase()?.removePrefix("www.")?.removePrefix("m.") ?: return null
        val segments = parsed.pathSegments.orEmpty()

        // YouTube
        if (host == "youtube.com" || host == "youtube-nocookie.com" || host == "music.youtube.com" || host == "youtu.be") {
            val videoId = when {
                host == "youtu.be" -> segments.firstOrNull()
                segments.firstOrNull() in setOf("embed", "shorts", "live", "v") -> segments.getOrNull(1)
                else -> parsed.getQueryParameter("v")
            }?.takeIf { youtubeIdRegex.matches(it) } ?: return null

            val startSec = parseStartSeconds(
                parsed.getQueryParameter("t") ?: parsed.getQueryParameter("start")
            )
            val startParam = if (startSec > 0L) "&start=$startSec" else ""
            return EmbedSpec(
                provider = EmbedProvider.YOUTUBE,
                videoId = videoId,
                embedUrl = "https://www.youtube-nocookie.com/embed/$videoId?enablejsapi=1&playsinline=1&rel=0&modestbranding=1&origin=https%3A%2F%2F$EMBED_PARENT_DOMAIN$startParam",
                canonicalWatchUrl = "https://www.youtube.com/watch?v=$videoId" + if (startSec > 0L) "&t=${startSec}s" else "",
                allowedHosts = setOf(
                    "youtube.com", "www.youtube.com", "m.youtube.com",
                    "youtube-nocookie.com", "www.youtube-nocookie.com",
                    "googlevideo.com", "ytimg.com", "i.ytimg.com", "s.ytimg.com",
                    "accounts.google.com", "googleusercontent.com", "gstatic.com"
                ),
                startSeconds = startSec
            )
        }

        // Vimeo
        if (host == "vimeo.com" || host == "player.vimeo.com") {
            val candidate = segments.lastOrNull { vimeoIdRegex.matches(it) } ?: return null
            val startSec = parseStartSeconds(parsed.fragment?.removePrefix("t="))
            val hashSuffix = if (startSec > 0L) "#t=${startSec}s" else ""
            return EmbedSpec(
                provider = EmbedProvider.VIMEO,
                videoId = candidate,
                embedUrl = "https://player.vimeo.com/video/$candidate?playsinline=1&dnt=1&title=0&byline=0$hashSuffix",
                canonicalWatchUrl = "https://vimeo.com/$candidate",
                allowedHosts = setOf(
                    "vimeo.com", "player.vimeo.com", "vimeocdn.com",
                    "i.vimeocdn.com", "f.vimeocdn.com", "fresnel.vimeocdn.com"
                ),
                startSeconds = startSec
            )
        }

        // Dailymotion
        if (host == "dailymotion.com" || host == "dai.ly") {
            val rawId = when {
                host == "dai.ly" -> segments.firstOrNull()
                segments.firstOrNull() == "video" -> segments.getOrNull(1)
                segments.firstOrNull() == "embed" && segments.getOrNull(1) == "video" -> segments.getOrNull(2)
                else -> parsed.getQueryParameter("video")
            }?.substringBefore("_")?.takeIf { dailymotionIdRegex.matches(it) } ?: return null

            return EmbedSpec(
                provider = EmbedProvider.DAILYMOTION,
                videoId = rawId,
                embedUrl = "https://www.dailymotion.com/embed/video/$rawId?queue-enable=false&sharing-enable=false",
                canonicalWatchUrl = "https://www.dailymotion.com/video/$rawId",
                allowedHosts = setOf(
                    "dailymotion.com", "www.dailymotion.com", "geo.dailymotion.com",
                    "dmcdn.net", "s1.dmcdn.net", "s2.dmcdn.net", "dai.ly"
                )
            )
        }

        // Twitch (VOD, Clip, or Live Channel)
        if (host == "twitch.tv" || host == "clips.twitch.tv" || host == "player.twitch.tv") {
            if (host == "clips.twitch.tv" || (segments.getOrNull(1) == "clip" && segments.size >= 3)) {
                val clipSlug = (if (host == "clips.twitch.tv") segments.firstOrNull() else segments.getOrNull(2))
                    ?.takeIf { twitchClipRegex.matches(it) } ?: return null
                return EmbedSpec(
                    provider = EmbedProvider.TWITCH,
                    videoId = clipSlug,
                    embedUrl = "https://clips.twitch.tv/embed?clip=$clipSlug&parent=$EMBED_PARENT_DOMAIN&autoplay=false",
                    canonicalWatchUrl = "https://clips.twitch.tv/$clipSlug",
                    allowedHosts = setOf("twitch.tv", "clips.twitch.tv", "player.twitch.tv", "static-cdn.jtvnw.net", "ttvnw.net"),
                    isTwitchClip = true
                )
            }

            if (segments.firstOrNull() == "videos") {
                val vodId = segments.getOrNull(1)?.takeIf { twitchVodRegex.matches(it) } ?: return null
                return EmbedSpec(
                    provider = EmbedProvider.TWITCH,
                    videoId = vodId,
                    embedUrl = "https://player.twitch.tv/?video=$vodId&parent=$EMBED_PARENT_DOMAIN&autoplay=false",
                    canonicalWatchUrl = "https://www.twitch.tv/videos/$vodId",
                    allowedHosts = setOf("twitch.tv", "www.twitch.tv", "player.twitch.tv", "static-cdn.jtvnw.net", "ttvnw.net")
                )
            }

            val queryVideo = parsed.getQueryParameter("video")?.takeIf { twitchVodRegex.matches(it) }
            if (host == "player.twitch.tv" && queryVideo != null) {
                return EmbedSpec(
                    provider = EmbedProvider.TWITCH,
                    videoId = queryVideo,
                    embedUrl = "https://player.twitch.tv/?video=$queryVideo&parent=$EMBED_PARENT_DOMAIN&autoplay=false",
                    canonicalWatchUrl = "https://www.twitch.tv/videos/$queryVideo",
                    allowedHosts = setOf("twitch.tv", "www.twitch.tv", "player.twitch.tv", "static-cdn.jtvnw.net", "ttvnw.net")
                )
            }

            val reserved = setOf("directory", "downloads", "settings", "subscriptions", "inventory", "wallet", "search", "login", "signup", "videos", "clip")
            val channel = (if (host == "player.twitch.tv") parsed.getQueryParameter("channel") else segments.firstOrNull())
                ?.lowercase()
                ?.takeIf { it !in reserved && twitchChannelRegex.matches(it) } ?: return null
            return EmbedSpec(
                provider = EmbedProvider.TWITCH,
                videoId = channel,
                embedUrl = "https://player.twitch.tv/?channel=$channel&parent=$EMBED_PARENT_DOMAIN&autoplay=false",
                canonicalWatchUrl = "https://www.twitch.tv/$channel",
                allowedHosts = setOf("twitch.tv", "www.twitch.tv", "player.twitch.tv", "static-cdn.jtvnw.net", "ttvnw.net"),
                isTwitchChannel = true
            )
        }

        return null
    }

    private fun parseStartSeconds(raw: String?): Long {
        if (raw.isNullOrBlank()) return 0L
        val clean = raw.trim().lowercase()
        clean.toLongOrNull()?.let { return it.coerceAtLeast(0L) }
        val h = Regex("(\\d+)h").find(clean)?.groupValues?.getOrNull(1)?.toLongOrNull() ?: 0L
        val m = Regex("(\\d+)m").find(clean)?.groupValues?.getOrNull(1)?.toLongOrNull() ?: 0L
        val s = Regex("(\\d+)s").find(clean)?.groupValues?.getOrNull(1)?.toLongOrNull() ?: 0L
        return (h * 3600L + m * 60L + s).coerceAtLeast(0L)
    }

    fun sourceTypeLabel(sourceType: String): String = when (sourceType) {
        "YOUTUBE_EMBED" -> "YouTube"
        "VIMEO_EMBED" -> "Vimeo"
        "DAILYMOTION_EMBED" -> "Dailymotion"
        "TWITCH_EMBED" -> "Twitch"
        "HLS" -> "HLS"
        "DIRECT_MP4" -> "Doğrudan Video"
        "LOCAL_URI" -> "Yerel Video"
        else -> sourceType
    }

    fun isEmbedSourceType(sourceType: String): Boolean =
        sourceType in setOf("YOUTUBE_EMBED", "VIMEO_EMBED", "DAILYMOTION_EMBED", "TWITCH_EMBED")

    fun checkUrl(rawUrl: String): MediaUrlCheckResult {
        val url = rawUrl.trim()
        if (url.isBlank()) {
            return MediaUrlCheckResult(
                status = LinkSupportStatus.INVALID,
                sourceType = "INVALID",
                title = "Bağlantı boş",
                explanation = "Lütfen geçerli bir video veya platform bağlantısı (https://...) girin."
            )
        }

        if (url.startsWith("content://") || url.startsWith("file://")) {
            return MediaUrlCheckResult(
                status = LinkSupportStatus.DIRECT_PLAYABLE,
                sourceType = "LOCAL_URI",
                title = "Cihaz içi video dosyası destekleniyor",
                explanation = "Media3/ExoPlayer yerel video dosyanızı doğrudan oynatabilir.",
                canPlayInExoPlayer = true,
                canOpenRoom = true
            )
        }

        val parsed = runCatching { Uri.parse(url) }.getOrNull()
        val scheme = parsed?.scheme?.lowercase()
        val host = parsed?.host?.lowercase().orEmpty()
        val path = parsed?.path?.lowercase().orEmpty()
        val lower = url.lowercase()

        if ((scheme != "https" && scheme != "http") || host.isBlank()) {
            return MediaUrlCheckResult(
                status = LinkSupportStatus.INVALID,
                sourceType = "INVALID",
                title = "Geçersiz bağlantı formatı",
                explanation = "Bağlantı http:// veya https:// ile başlamalıdır."
            )
        }

        if (drmDomains.any { host.contains(it) || lower.contains(it) }) {
            return MediaUrlCheckResult(
                status = LinkSupportStatus.DRM_RESTRICTED,
                sourceType = "DRM_BLOCKED",
                title = "DRM Korumalı Platform Tespit Edildi",
                explanation = "WatchNest telif haklarına ve platform kullanım şartlarına uyar; DRM korumalı içerikler aşılmaz veya doğrudan çekilmez.",
                alternativeSuggestion = "YouTube, Vimeo, Dailymotion veya Twitch bağlantısı ekleyebilir, kendi MP4/WebM dosyanızı yükleyebilir ya da açık HLS (.m3u8) akışı paylaşabilirsiniz.",
                canOpenRoom = false
            )
        }

        val embed = resolveEmbedSpec(url)
        if (embed != null) {
            val typeCode = when (embed.provider) {
                EmbedProvider.YOUTUBE -> "YOUTUBE_EMBED"
                EmbedProvider.VIMEO -> "VIMEO_EMBED"
                EmbedProvider.DAILYMOTION -> "DAILYMOTION_EMBED"
                EmbedProvider.TWITCH -> "TWITCH_EMBED"
            }
            val syncInfo = if (embed.supportsJsSync) {
                "Oynatma, duraklatma ve sarma oda içinde otomatik senkronize edilir."
            } else {
                "Video resmi gömülü oynatıcı ile oda içinde açılır; yayıncı gömmeyi kapattıysa tek dokunuşla resmi uygulamada açabilirsiniz."
            }
            return MediaUrlCheckResult(
                status = LinkSupportStatus.OFFICIAL_EMBED_SUPPORTED,
                sourceType = typeCode,
                title = "${embed.platformLabel} Resmi Gömülü Oynatıcı Destekleniyor",
                explanation = "Bu bağlantı ${embed.platformLabel} kullanım şartlarına uygun şekilde resmi gömülü oynatıcıyla WatchNest odasında oynatılır. $syncInfo",
                canPlayInExoPlayer = false,
                canOpenRoom = true,
                embedSpec = embed
            )
        }

        if (path.endsWith(".m3u8") || lower.contains(".m3u8?")) {
            return MediaUrlCheckResult(
                status = LinkSupportStatus.HLS_ADAPTIVE,
                sourceType = "HLS",
                title = "HLS Uyarlamalı Yayın Destekleniyor",
                explanation = "144p–4K otomatik kalite seçimi, altyazı ve ses parçası değiştirme ExoPlayer ile aktiftir.",
                canPlayInExoPlayer = true,
                canOpenRoom = true
            )
        }

        if (directVideoExts.any { path.endsWith(it) || lower.contains("$it?") }) {
            return MediaUrlCheckResult(
                status = LinkSupportStatus.DIRECT_PLAYABLE,
                sourceType = "DIRECT_MP4",
                title = "Doğrudan Video Bağlantısı Destekleniyor",
                explanation = "Bu bağlantı WatchNest oynatıcısında gerçek zamanlı oda senkronizasyonuyla oynatılabilir.",
                canPlayInExoPlayer = true,
                canOpenRoom = true
            )
        }

        if (host.contains("youtube.com") || host.contains("youtu.be") || host.contains("vimeo.com") || host.contains("dailymotion.com") || host.contains("twitch.tv")) {
            return MediaUrlCheckResult(
                status = LinkSupportStatus.OFFICIAL_EMBED_ONLY,
                sourceType = "INVALID",
                title = "Geçerli video bağlantısı tespit edilemedi",
                explanation = "Lütfen bir kanal ana sayfası yerine doğrudan video bağlantısı (örn. youtube.com/watch?v=..., youtu.be/..., vimeo.com/123456) yapıştırın.",
                canPlayInExoPlayer = false,
                canOpenRoom = false
            )
        }

        return MediaUrlCheckResult(
            status = LinkSupportStatus.OFFICIAL_EMBED_ONLY,
            sourceType = "UNKNOWN_LINK",
            title = "Doğrudan medya uzantısı doğrulanamadı",
            explanation = "Desteklenenler: YouTube, Vimeo, Dailymotion, Twitch, MP4, WebM, OGG, MOV, M4V, MKV ve HLS (.m3u8).",
            alternativeSuggestion = "Yine de oynatmayı deneyebilirsiniz; bağlantı HTML sayfasıysa oynatıcı alternatif sunacaktır.",
            canPlayInExoPlayer = true,
            canOpenRoom = true
        )
    }
}
