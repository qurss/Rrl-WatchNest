package com.example.ui.components

import android.annotation.SuppressLint
import android.graphics.Bitmap
import android.graphics.Color
import android.net.Uri
import android.view.View
import android.view.ViewGroup
import android.webkit.JavascriptInterface
import android.webkit.WebChromeClient
import android.webkit.WebResourceError
import android.webkit.WebResourceRequest
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.FrameLayout
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.data.EmbedProvider
import com.example.data.EmbedSpec
import com.example.data.MediaUrlValidator

class EmbedPlayerController internal constructor() {
    internal var webView: WebView? = null

    fun play() {
        webView?.post {
            webView?.evaluateJavascript("if (window.wnPlay) window.wnPlay();", null)
        }
    }

    fun pause() {
        webView?.post {
            webView?.evaluateJavascript("if (window.wnPause) window.wnPause();", null)
        }
    }

    fun seekTo(positionMs: Long) {
        val sec = (positionMs.coerceAtLeast(0L)) / 1000.0
        webView?.post {
            webView?.evaluateJavascript("if (window.wnSeekTo) window.wnSeekTo($sec);", null)
        }
    }

    fun setPlaybackRate(rate: Float) {
        val clamped = rate.coerceIn(0.25f, 2.0f)
        webView?.post {
            webView?.evaluateJavascript("if (window.wnSetRate) window.wnSetRate($clamped);", null)
        }
    }
}

@Composable
fun rememberEmbedPlayerController(): EmbedPlayerController = remember { EmbedPlayerController() }

@SuppressLint("SetJavaScriptEnabled")
@Composable
fun OfficialEmbedPlayer(
    spec: EmbedSpec,
    controller: EmbedPlayerController,
    initialPositionMs: Long,
    onStateUpdate: (playing: Boolean, positionMs: Long, durationMs: Long, userTriggered: Boolean) -> Unit,
    onError: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val lifecycleOwner = LocalLifecycleOwner.current
    val latestOnState by rememberUpdatedState(onStateUpdate)
    val latestOnError by rememberUpdatedState(onError)

    val startSeconds = remember(spec.embedUrl) {
        maxOf(spec.startSeconds, (initialPositionMs / 1000L).coerceAtLeast(0L))
    }

    val html = remember(spec.provider, spec.videoId, spec.embedUrl) {
        buildEmbedHtml(spec, startSeconds)
    }

    var webViewRef by remember { mutableStateOf<WebView?>(null) }
    var loadedUrl by remember { mutableStateOf("") }
    var customView by remember { mutableStateOf<View?>(null) }
    var customViewCallback by remember { mutableStateOf<WebChromeClient.CustomViewCallback?>(null) }
    val defaultPoster = remember { Bitmap.createBitmap(1, 1, Bitmap.Config.ARGB_8888) }

    LaunchedEffect(spec.embedUrl, webViewRef) {
        val wv = webViewRef ?: return@LaunchedEffect
        if (loadedUrl != spec.embedUrl) {
            loadedUrl = spec.embedUrl
            wv.onResume()
            wv.resumeTimers()
            wv.loadDataWithBaseURL(
                "https://${MediaUrlValidator.EMBED_PARENT_DOMAIN}",
                html,
                "text/html",
                "UTF-8",
                null
            )
        }
    }

    DisposableEffect(lifecycleOwner, webViewRef) {
        val observer = LifecycleEventObserver { _, event ->
            val wv = webViewRef ?: return@LifecycleEventObserver
            when (event) {
                Lifecycle.Event.ON_RESUME -> {
                    wv.onResume()
                    wv.resumeTimers()
                }
                Lifecycle.Event.ON_PAUSE -> {
                    wv.onPause()
                }
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
        }
    }

    DisposableEffect(Unit) {
        onDispose {
            customViewCallback?.onCustomViewHidden()
            customView = null
            customViewCallback = null
            controller.webView = null
            webViewRef?.apply {
                stopLoading()
                onPause()
                removeJavascriptInterface("WatchNestBridge")
                destroy()
            }
            webViewRef = null
        }
    }

    AndroidView(
        modifier = modifier,
        factory = { ctx ->
            val container = FrameLayout(ctx).apply {
                layoutParams = ViewGroup.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.MATCH_PARENT
                )
                setBackgroundColor(Color.BLACK)
            }

            val webView = WebView(ctx).apply {
                layoutParams = FrameLayout.LayoutParams(
                    FrameLayout.LayoutParams.MATCH_PARENT,
                    FrameLayout.LayoutParams.MATCH_PARENT
                )
                setBackgroundColor(Color.BLACK)
                overScrollMode = View.OVER_SCROLL_NEVER
                isVerticalScrollBarEnabled = false
                isHorizontalScrollBarEnabled = false

                settings.apply {
                    javaScriptEnabled = true
                    domStorageEnabled = true
                    mediaPlaybackRequiresUserGesture = false
                    allowFileAccess = false
                    allowContentAccess = false
                    mixedContentMode = WebSettings.MIXED_CONTENT_NEVER_ALLOW
                    loadWithOverviewMode = true
                    useWideViewPort = true
                    javaScriptCanOpenWindowsAutomatically = false
                    setSupportMultipleWindows(false)
                    cacheMode = WebSettings.LOAD_DEFAULT
                    userAgentString = userAgentString.replace("; wv", "")
                }

                if (spec.supportsJsSync) {
                    addJavascriptInterface(
                        object {
                            @JavascriptInterface
                            fun onPlayerState(
                                playing: Boolean,
                                currentSec: Double,
                                durationSec: Double,
                                userTriggered: Boolean
                            ) {
                                post {
                                    latestOnState(
                                        playing,
                                        (currentSec.coerceAtLeast(0.0) * 1000.0).toLong(),
                                        (durationSec.coerceAtLeast(0.0) * 1000.0).toLong(),
                                        userTriggered
                                    )
                                }
                            }

                            @JavascriptInterface
                            fun onPlayerError(code: Int) {
                                post {
                                    val message = when (code) {
                                        2 -> "Geçersiz video kimliği."
                                        5 -> "Bu video HTML5 oynatıcıda açılamadı."
                                        100 -> "Video bulunamadı veya gizli."
                                        101, 150, 153 -> "Yayıncı bu videonun uygulama içi gömülü oynatılmasını kısıtlamış. Resmi uygulamada açabilirsiniz."
                                        else -> "Oynatıcı hatası (kod: $code). Resmi uygulamada açmayı deneyebilirsiniz."
                                    }
                                    latestOnError(message)
                                }
                            }
                        },
                        "WatchNestBridge"
                    )
                }

                webChromeClient = object : WebChromeClient() {
                    override fun getDefaultVideoPoster(): Bitmap = defaultPoster

                    override fun onShowCustomView(view: View?, callback: CustomViewCallback?) {
                        if (view == null) {
                            callback?.onCustomViewHidden()
                            return
                        }
                        if (customView != null) {
                            callback?.onCustomViewHidden()
                            return
                        }
                        customView = view
                        customViewCallback = callback
                        visibility = View.INVISIBLE
                        container.addView(
                            view,
                            FrameLayout.LayoutParams(
                                FrameLayout.LayoutParams.MATCH_PARENT,
                                FrameLayout.LayoutParams.MATCH_PARENT
                            )
                        )
                    }

                    override fun onHideCustomView() {
                        customView?.let { container.removeView(it) }
                        customView = null
                        customViewCallback?.onCustomViewHidden()
                        customViewCallback = null
                        visibility = View.VISIBLE
                    }
                }

                webViewClient = object : WebViewClient() {
                    override fun shouldOverrideUrlLoading(
                        view: WebView?,
                        request: WebResourceRequest?
                    ): Boolean {
                        val reqUri = request?.url ?: return true
                        return !isAllowedEmbedUri(reqUri, spec)
                    }

                    override fun onReceivedError(
                        view: WebView?,
                        request: WebResourceRequest?,
                        error: WebResourceError?
                    ) {
                        if (request?.isForMainFrame == true) {
                            latestOnError("Gömülü oynatıcı yüklenemedi: ${error?.description ?: "Bağlantı hatası"}")
                        }
                    }
                }

                onResume()
                resumeTimers()
                loadedUrl = spec.embedUrl
                loadDataWithBaseURL(
                    "https://${MediaUrlValidator.EMBED_PARENT_DOMAIN}",
                    html,
                    "text/html",
                    "UTF-8",
                    null
                )
            }

            webViewRef = webView
            controller.webView = webView
            container.addView(webView)
            container
        },
        update = { container ->
            val wv = container.getChildAt(0) as? WebView
            if (wv != null) {
                webViewRef = wv
                controller.webView = wv
            }
        }
    )
}

private fun isAllowedEmbedUri(uri: Uri, spec: EmbedSpec): Boolean {
    val scheme = uri.scheme?.lowercase() ?: return false
    if (scheme != "https") return false
    val host = uri.host?.lowercase() ?: return false
    return host == MediaUrlValidator.EMBED_PARENT_DOMAIN ||
        spec.allowedHosts.any { allowed -> host == allowed || host.endsWith(".$allowed") }
}

private fun escapeHtmlAttr(raw: String): String =
    raw.replace("&", "&amp;")
        .replace("\"", "&quot;")
        .replace("<", "&lt;")
        .replace(">", "&gt;")

private fun buildEmbedHtml(spec: EmbedSpec, startSeconds: Long): String {
    if (spec.provider == EmbedProvider.YOUTUBE) {
        val safeId = spec.videoId
        val safeOrigin = "https://${MediaUrlValidator.EMBED_PARENT_DOMAIN}"
        val startParam = if (startSeconds > 0L) "&start=$startSeconds" else ""
        val iframeSrc = "https://www.youtube.com/embed/$safeId?enablejsapi=1&playsinline=1&rel=0&fs=1&modestbranding=1&origin=$safeOrigin$startParam"
        return """
            <!DOCTYPE html>
            <html>
            <head>
              <meta charset="utf-8">
              <meta name="viewport" content="width=device-width,initial-scale=1.0,maximum-scale=1.0,user-scalable=no">
              <style>
                * { box-sizing: border-box; }
                html, body {
                  margin: 0;
                  padding: 0;
                  width: 100vw;
                  height: 100vh;
                  background: #000;
                  overflow: hidden;
                }
                iframe, #player {
                  position: fixed;
                  top: 0;
                  left: 0;
                  width: 100vw;
                  height: 100vh;
                  border: 0;
                  display: block;
                  background: #000;
                }
              </style>
            </head>
            <body>
              <iframe
                id="player"
                src="$iframeSrc"
                allow="autoplay; encrypted-media; picture-in-picture; fullscreen"
                allowfullscreen
                frameborder="0"
                referrerpolicy="strict-origin-when-cross-origin">
              </iframe>
              <script src="https://www.youtube.com/iframe_api"></script>
              <script>
                var player = null;
                var suppressNextEvent = false;
                var lastTickPlaying = false;
                var pollTimer = null;

                function attachSize() {
                  var el = document.getElementById('player');
                  if (el) {
                    el.style.position = 'fixed';
                    el.style.top = '0';
                    el.style.left = '0';
                    el.style.width = '100vw';
                    el.style.height = '100vh';
                    el.style.border = '0';
                  }
                }

                function onYouTubeIframeAPIReady() {
                  attachSize();
                  player = new YT.Player('player', {
                    events: {
                      onReady: function() {
                        attachSize();
                        reportState(false, false);
                        if (pollTimer) clearInterval(pollTimer);
                        pollTimer = setInterval(function() {
                          reportState(lastTickPlaying, false);
                        }, 1000);
                      },
                      onStateChange: function(e) {
                        var playing = (e.data === YT.PlayerState.PLAYING);
                        var isUser = !suppressNextEvent && (e.data === YT.PlayerState.PLAYING || e.data === YT.PlayerState.PAUSED);
                        suppressNextEvent = false;
                        lastTickPlaying = playing;
                        reportState(playing, isUser);
                      },
                      onError: function(e) {
                        if (window.WatchNestBridge && window.WatchNestBridge.onPlayerError) {
                          window.WatchNestBridge.onPlayerError(e.data || -1);
                        }
                      }
                    }
                  });
                }

                function reportState(playing, userTriggered) {
                  if (!player || !window.WatchNestBridge || !window.WatchNestBridge.onPlayerState) return;
                  var cur = 0, dur = 0;
                  try { cur = player.getCurrentTime() || 0; dur = player.getDuration() || 0; } catch (err) {}
                  window.WatchNestBridge.onPlayerState(!!playing, cur, dur, !!userTriggered);
                }

                window.wnPlay = function() {
                  if (player && player.playVideo) { suppressNextEvent = true; player.playVideo(); }
                };
                window.wnPause = function() {
                  if (player && player.pauseVideo) { suppressNextEvent = true; player.pauseVideo(); }
                };
                window.wnSeekTo = function(sec) {
                  if (player && player.seekTo) { suppressNextEvent = true; player.seekTo(sec, true); }
                };
                window.wnSetRate = function(rate) {
                  if (player && player.setPlaybackRate) { player.setPlaybackRate(rate); }
                };
              </script>
            </body>
            </html>
        """.trimIndent()
    }

    val safeUrl = escapeHtmlAttr(spec.embedUrl)
    return """
        <!DOCTYPE html>
        <html>
        <head>
          <meta charset="utf-8">
          <meta name="viewport" content="width=device-width,initial-scale=1.0,maximum-scale=1.0,user-scalable=no">
          <style>
            html, body {
              margin: 0;
              padding: 0;
              width: 100vw;
              height: 100vh;
              background: #000;
              overflow: hidden;
            }
            iframe {
              position: fixed;
              top: 0;
              left: 0;
              width: 100vw;
              height: 100vh;
              border: 0;
              display: block;
              background: #000;
            }
          </style>
        </head>
        <body>
          <iframe
            src="$safeUrl"
            allow="autoplay; fullscreen; picture-in-picture; encrypted-media"
            allowfullscreen
            frameborder="0"
            referrerpolicy="strict-origin-when-cross-origin">
          </iframe>
        </body>
        </html>
    """.trimIndent()
}
