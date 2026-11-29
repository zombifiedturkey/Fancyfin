package com.fancyfin.tv.ui

import android.view.View
import android.view.WindowManager
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.media3.common.MediaItem
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.exoplayer.DefaultRenderersFactory
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.ui.PlayerView
import com.fancyfin.tv.data.JellyfinClient
import com.fancyfin.tv.data.LiveChannel
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/**
 * Full-screen live TV. Up / Down (or channel up / down) change channel, OK shows what's on, Back leaves.
 */
@Composable
fun LivePlayerScreen(channels: List<LiveChannel>, start: Int, client: JellyfinClient, onDone: () -> Unit) {
    val context = LocalContext.current
    var index by remember { mutableStateOf(start.coerceIn(0, (channels.size - 1).coerceAtLeast(0))) }
    var banner by remember { mutableStateOf(true) }
    var bump by remember { mutableStateOf(0) }
    var message by remember { mutableStateOf<String?>(null) }
    var buffering by remember { mutableStateOf(true) }
    val root = remember { FocusRequester() }
    val scope = androidx.compose.runtime.rememberCoroutineScope()
    val channel = channels.getOrNull(index)

    val player = remember {
        val factory = DefaultRenderersFactory(context).setEnableDecoderFallback(true)
        ExoPlayer.Builder(context, factory).build().apply { playWhenReady = true }
    }
    // The stream Jellyfin has open for the current channel, closed when you change channel or leave.
    val openStream = remember { arrayOfNulls<String>(1) }
    val triedTranscode = remember { booleanArrayOf(false) }
    val currentId = remember { arrayOfNulls<String>(1) }

    suspend fun tune(id: String, transcode: Boolean) {
        val old = openStream[0]
        openStream[0] = null
        if (old != null) client.closeLiveStream(old)
        try {
            val s = client.liveStream(id, transcode)
            openStream[0] = s.liveStreamId
            player.setMediaItem(MediaItem.fromUri(s.url))
            player.prepare()
            player.playWhenReady = true
            message = null
        } catch (e: kotlinx.coroutines.CancellationException) {
            throw e
        } catch (e: Exception) {
            message = e.message ?: "Couldn't start that channel."
        }
    }

    LaunchedEffect(index) {
        val c = channels.getOrNull(index) ?: return@LaunchedEffect
        currentId[0] = c.id
        triedTranscode[0] = false
        banner = true
        bump++
        buffering = true
        tune(c.id, false)
    }
    LaunchedEffect(bump) {
        delay(4500)
        banner = false
    }
    LaunchedEffect(Unit) {
        delay(80)
        try { root.requestFocus() } catch (e: Exception) { /* not ready */ }
    }

    DisposableEffect(player) {
        val activity = context as? android.app.Activity
        activity?.window?.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        val listener = object : Player.Listener {
            override fun onPlaybackStateChanged(state: Int) { buffering = state == Player.STATE_BUFFERING }
            override fun onPlayerError(error: PlaybackException) {
                val id = currentId[0] ?: return
                if (!triedTranscode[0]) {
                    // The TV couldn't play the original stream; ask Jellyfin to convert it.
                    triedTranscode[0] = true
                    message = "Converting the stream…"
                    scope.launch { tune(id, true) }
                } else {
                    message = "This channel won't play (${error.errorCodeName})."
                }
            }
        }
        player.addListener(listener)
        onDispose {
            player.removeListener(listener)
            player.release()
            val old = openStream[0]
            kotlinx.coroutines.CoroutineScope(kotlinx.coroutines.Dispatchers.IO).launch { client.closeLiveStream(old) }
            activity?.window?.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        }
    }

    BackHandler { if (banner && message == null) banner = false else onDone() }

    Box(
        Modifier.fillMaxSize().background(Color.Black).focusRequester(root).focusable()
            .onPreviewKeyEvent { ev ->
                if (ev.type != KeyEventType.KeyDown) return@onPreviewKeyEvent false
                when (ev.key) {
                    Key.DirectionUp, Key.ChannelUp -> { if (index < channels.size - 1) index++ else index = 0; true }
                    Key.DirectionDown, Key.ChannelDown -> { if (index > 0) index-- else index = channels.size - 1; true }
                    Key.DirectionCenter, Key.Enter, Key.NumPadEnter -> { banner = true; bump++; true }
                    else -> false
                }
            },
    ) {
        AndroidView(
            modifier = Modifier.fillMaxSize(),
            factory = { ctx ->
                PlayerView(ctx).apply {
                    this.player = player
                    useController = false
                    setShowBuffering(PlayerView.SHOW_BUFFERING_WHEN_PLAYING)
                    keepScreenOn = true
                    systemUiVisibility = View.SYSTEM_UI_FLAG_HIDE_NAVIGATION or View.SYSTEM_UI_FLAG_FULLSCREEN or
                        View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY
                    isFocusable = false
                }
            },
        )
        message?.let {
            Text(
                it, color = Palette.Accent, fontSize = 12.sp,
                modifier = Modifier.align(Alignment.TopStart).padding(start = 40.dp, top = 28.dp)
                    .background(Color(0x99000000), RoundedCornerShape(8.dp)).padding(horizontal = 12.dp, vertical = 8.dp),
            )
        }
        AnimatedVisibility(visible = banner || buffering, enter = fadeIn(), exit = fadeOut(), modifier = Modifier.align(Alignment.TopEnd)) {
            ClockPill(Modifier.padding(top = 14.dp, end = 20.dp))
        }
        AnimatedVisibility(visible = banner, enter = fadeIn(), exit = fadeOut(), modifier = Modifier.align(Alignment.BottomStart)) {
            Column(
                Modifier.fillMaxWidth()
                    .background(Brush.verticalGradient(listOf(Color.Transparent, Color(0xCC000000))))
                    .padding(start = 40.dp, end = 40.dp, top = 40.dp, bottom = 28.dp),
            ) {
                Text(
                    listOfNotNull(channel?.number, channel?.name).joinToString("  "),
                    color = Palette.Text, fontSize = 22.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis,
                )
                val now = channel?.onNow()
                val next = channel?.upNext()
                Text(
                    now?.let { "On now: ${it.title}" } ?: "No guide information",
                    color = if (now != null) Palette.Text else Palette.TextMuted, fontSize = 13.sp, maxLines = 1,
                    overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(top = 4.dp),
                )
                if (next != null) {
                    Text(
                        "Next: ${next.title}   " + java.text.SimpleDateFormat("h:mm a", java.util.Locale.getDefault()).format(java.util.Date(next.startMs)).lowercase(),
                        color = Palette.TextMuted, fontSize = 11.sp, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(top = 2.dp),
                    )
                }
                Text("▲ ▼ Change channel      Back  Exit", color = Palette.TextMuted, fontSize = 10.sp, modifier = Modifier.padding(top = 6.dp))
            }
        }
    }
}
