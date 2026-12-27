@file:OptIn(ExperimentalFoundationApi::class)

package com.fancyfin.tv.ui

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.LocalBringIntoViewSpec
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.fancyfin.tv.data.JellyfinClient
import com.fancyfin.tv.data.LiveChannel
import com.fancyfin.tv.data.LiveGuide

/** What the Live TV tab was showing, kept so Back from a channel lands where you were. */
class LiveState {
    var guide by mutableStateOf<LiveGuide?>(null)
    var loading by mutableStateOf(true)
    var failed by mutableStateOf<String?>(null)
    var loadedAt = 0L
    /** The source picked in the pills: null is every channel, "" is channels that matched no source. */
    var tuner by mutableStateOf<String?>(null)
    var focused by mutableStateOf<LiveChannel?>(null)
    var focusRow by mutableStateOf(0)
    val listState = LazyListState()
}

private const val LIVE_COLUMNS = 6

private fun clockText(ms: Long): String =
    java.text.SimpleDateFormat("h:mm a", java.util.Locale.getDefault()).format(java.util.Date(ms)).lowercase()

@Composable
fun LiveScreen(
    state: LiveState,
    client: JellyfinClient,
    onPlay: (List<LiveChannel>, Int) -> Unit,
    onTab: (Tab) -> Unit,
    onSignOut: () -> Unit,
) {
    // Load once, and again when it has been a few minutes (what is on now changes).
    LaunchedEffect(Unit) {
        if (state.guide != null && System.currentTimeMillis() - state.loadedAt < 300_000) {
            state.loading = false
            return@LaunchedEffect
        }
        if (state.guide == null) state.loading = true
        try {
            state.guide = client.liveGuide()
            state.loadedAt = System.currentTimeMillis()
            state.failed = null
        } catch (e: kotlinx.coroutines.CancellationException) {
            throw e
        } catch (e: Exception) {
            if (state.guide == null) state.failed = e.message ?: "Couldn't load Live TV."
        }
        state.loading = false
    }

    val guide = state.guide
    val shown = guide?.channels?.filter {
        when (state.tuner) {
            null -> true
            "" -> it.tunerId == null
            else -> it.tunerId == state.tuner
        }
    } ?: emptyList()
    LaunchedEffect(state.tuner, guide) {
        state.focused = shown.firstOrNull()
        state.focusRow = 0
        try { state.listState.scrollToItem(0) } catch (e: Exception) { /* nothing to scroll */ }
    }
    LaunchedEffect(state.focusRow) { try { state.listState.animateScrollToItem(state.focusRow) } catch (e: Exception) { /* leaving */ } }

    Shell(Tab.Live, onTab, onSignOut) { contentModifier ->
        Box(Modifier.fillMaxSize()) {
            CompositionLocalProvider(LocalBringIntoViewSpec provides NoAutoScroll) {
                BoxWithConstraints(contentModifier.fillMaxSize()) {
                    Column(
                        (if (UiSettings.blocks) {
                            Modifier.align(Alignment.TopStart).fillMaxWidth(0.59f)
                                .height((maxHeight - ROW_VIEW_H).coerceAtLeast(120.dp))
                                .padding(start = 4.dp, top = 4.dp, bottom = 4.dp)
                                .background(Blocks.Ocean)
                                .padding(horizontal = 18.dp, vertical = 12.dp)
                        } else {
                            Modifier.align(Alignment.TopStart).fillMaxWidth()
                                .height((maxHeight - ROW_VIEW_H).coerceAtLeast(120.dp))
                                .padding(start = 20.dp, end = 60.dp, bottom = 10.dp)
                        }),
                        verticalArrangement = Arrangement.Bottom,
                    ) {
                        val c = state.focused
                        val sourceName = guide?.tuners?.firstOrNull { it.id == c?.tunerId }?.name
                        Text((c?.name ?: "Live TV").caps(), color = Palette.Text, fontSize = if (UiSettings.blocks) 34.sp else 28.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        val facts = listOfNotNull(c?.number?.let { "Channel $it" }, sourceName).joinToString("   ")
                        if (facts.isNotEmpty()) Text(facts, color = Palette.Text, fontSize = 10.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.padding(top = 6.dp))
                        val now = c?.onNow()
                        val next = c?.upNext()
                        if (now != null) {
                            val span = if (now.endMs > now.startMs) "   ${clockText(now.startMs)} – ${clockText(now.endMs)}" else ""
                            Text("On now: ${now.title}$span", color = Palette.Text, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(top = 6.dp))
                            now.description?.let { Text(it, color = Palette.Text, fontSize = 11.sp, maxLines = 2, overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(top = 3.dp).width(520.dp)) }
                            if (next != null) Text("Next: ${next.title}   ${clockText(next.startMs)}", color = Palette.TextMuted, fontSize = 11.sp, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(top = 4.dp))
                        } else if (c != null) {
                            Text("No guide information yet", color = Palette.TextMuted, fontSize = 11.sp, modifier = Modifier.padding(top = 6.dp))
                        }
                    }
                    Column(Modifier.align(Alignment.BottomStart).fillMaxWidth().height(ROW_VIEW_H).clipToBounds()) {
                        Column(Modifier.padding(top = VIEW_HEADROOM, bottom = 4.dp)) {
                            Row(Modifier.padding(start = 20.dp, bottom = 8.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                Text("Live TV", color = Palette.Text, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                                if (guide != null) {
                                    Text(
                                        "${shown.size} channels" + if (guide.guideCount >= 0) " · guide for ${shown.count { it.programmes.isNotEmpty() }}" else "",
                                        color = Palette.TextMuted, fontSize = 10.sp,
                                    )
                                }
                            }
                            if (guide != null && (guide.tuners.size > 1 || guide.channels.any { it.tunerId == null })) {
                                Row(Modifier.padding(start = 20.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                    SortPill("All", state.tuner == null, { state.tuner = null })
                                    guide.tuners.forEach { t ->
                                        if (guide.channels.any { it.tunerId == t.id }) SortPill(t.name, state.tuner == t.id, { state.tuner = t.id })
                                    }
                                    if (guide.tuners.isNotEmpty() && guide.channels.any { it.tunerId == null }) {
                                        SortPill("Other", state.tuner == "", { state.tuner = "" })
                                    }
                                }
                            }
                        }
                        when {
                            state.loading && guide == null -> Text("Loading…", color = Palette.TextMuted, fontSize = 13.sp, modifier = Modifier.padding(start = 20.dp, top = 12.dp))
                            state.failed != null -> Text(
                                "Couldn't load Live TV: ${state.failed}",
                                color = Palette.Accent, fontSize = 13.sp, modifier = Modifier.padding(start = 20.dp, top = 12.dp),
                            )
                            shown.isEmpty() -> Text(
                                "No channels yet. Add an M3U playlist under Live TV in the Jellyfin dashboard.",
                                color = Palette.TextMuted, fontSize = 13.sp, modifier = Modifier.padding(start = 20.dp, top = 12.dp),
                            )
                            else -> LazyColumn(Modifier.fillMaxWidth().weight(1f), state = state.listState) {
                                itemsIndexed(shown.chunked(LIVE_COLUMNS)) { r, chunk ->
                                    Row(Modifier.padding(start = 20.dp, top = 6.dp, bottom = 4.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                        chunk.forEachIndexed { k, ch ->
                                            ChannelTile(
                                                ch,
                                                onClick = { onPlay(shown, r * LIVE_COLUMNS + k) },
                                                onFocused = { state.focusRow = r; state.focused = ch },
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                    guide?.note?.let {
                        Text(
                            it, color = Palette.Text, fontSize = 10.sp,
                            modifier = Modifier.align(Alignment.TopStart).padding(top = 52.dp, start = 20.dp, end = 20.dp)
                                .background(if (UiSettings.blocks) Blocks.Charcoal else androidx.compose.ui.graphics.Color(0xB3000000), RoundedCornerShape(UiSettings.corner.button))
                                .padding(horizontal = 14.dp, vertical = 8.dp),
                        )
                    }
                }
            }
        }
    }
}

/** A channel's logo on glass, with its name (and what is on) underneath. */
@Composable
private fun ChannelTile(c: LiveChannel, onClick: () -> Unit, onFocused: () -> Unit) {
    Column(Modifier.width(140.dp), verticalArrangement = Arrangement.spacedBy(if (UiSettings.blocks) 4.dp else 8.dp)) {
        FocusBox(
            onClick = onClick,
            onFocused = onFocused,
            modifier = Modifier.width(140.dp).height(78.dp),
            edge = UiSettings.posterBorder,
            focusedScale = 1.06f,
        ) { _ ->
            Box(Modifier.fillMaxSize().background(Palette.GlassFill), contentAlignment = Alignment.Center) {
                if (c.logo != null) {
                    AsyncImage(model = c.logo, contentDescription = c.name, contentScale = ContentScale.Fit, modifier = Modifier.fillMaxSize().padding(10.dp))
                } else {
                    Text(c.name, color = Palette.Text, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, maxLines = 2, overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(8.dp))
                }
            }
        }
        if (UiSettings.blocks) {
            val tile = Blocks.Tiles[(c.name.hashCode() and 0x7fffffff) % Blocks.Tiles.size]
            Text(
                listOfNotNull(c.number, c.name).joinToString(" · ").caps(),
                color = Blocks.onTile(tile), fontSize = 10.sp, fontWeight = FontWeight.ExtraBold, maxLines = 1, overflow = TextOverflow.Ellipsis,
                modifier = Modifier.fillMaxWidth().background(tile).padding(horizontal = 6.dp, vertical = 6.dp),
            )
        } else Text(
            listOfNotNull(c.number, c.name).joinToString(" · "),
            color = Palette.Text, fontSize = 10.sp, maxLines = 1, overflow = TextOverflow.Ellipsis,
        )
    }
}
