package com.fancyfin.tv.ui

import androidx.compose.foundation.layout.width
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyGridState
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.fancyfin.tv.data.CollectionTile
import com.fancyfin.tv.data.Item
import com.fancyfin.tv.data.JellyfinClient
import kotlinx.coroutines.delay

/** What the Collections page remembers while you look inside one and come back. */
class CollectionsState {
    var tiles by mutableStateOf<List<CollectionTile>>(emptyList())
    var status by mutableStateOf<String?>("Loading…")
    var scanned = false
    var filter by mutableStateOf(0)
    var query by mutableStateOf("")
    var lastKey: String? = null
    /** A collection to open as soon as it's found (from a pin in the menu). */
    var pendingOpen by mutableStateOf<String?>(null)
    val grid = LazyGridState()
}

private val FILTERS = listOf("All", "Franchises", "Universes", "Studios")

/** Franchises and studios as a grid of poster collages, with how much of each you own. */
@Composable
fun CollectionsScreen(
    client: JellyfinClient,
    state: CollectionsState,
    onOpen: (CollectionTile) -> Unit,
    onTab: (Tab) -> Unit,
    onSignOut: () -> Unit,
) {
    LaunchedEffect(Unit) {
        if (state.scanned) return@LaunchedEffect
        try {
            client.collectionTiles { tiles, status ->
                state.tiles = tiles
                state.status = status
            }
            state.scanned = true
        } catch (e: Exception) {
            if (state.tiles.isEmpty()) state.status = "Couldn't reach your server."
        }
    }

    LaunchedEffect(state.tiles.size, state.pendingOpen, state.scanned) {
        val key = state.pendingOpen ?: return@LaunchedEffect
        val tile = state.tiles.firstOrNull { it.key == key }
        if (tile != null) {
            state.pendingOpen = null
            onOpen(tile)
        } else if (state.scanned) {
            state.pendingOpen = null
        }
    }

    val requesters = remember { HashMap<String, FocusRequester>() }
    LaunchedEffect(Unit) {
        delay(300)
        try { state.lastKey?.let { requesters[it]?.requestFocus() } } catch (e: Exception) { /* not on screen */ }
    }

    val shown = state.tiles.filter {
        (state.filter == 0 || (state.filter == 1 && it.kind == "franchise") || (state.filter == 2 && it.kind == "universe") || (state.filter == 3 && it.kind == "studio")) &&
            true
    }
    val franchises = state.tiles.count { it.kind == "franchise" }
    val universes = state.tiles.count { it.kind == "universe" }
    val studios = state.tiles.count { it.kind == "studio" }

    Shell(Tab.Collections, onTab, onSignOut) { contentModifier ->
        Box(Modifier.fillMaxSize()) {
            Backdrop(null)
            if (UiSettings.blocks) {
                Column(contentModifier.fillMaxSize().padding(4.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        Box(Modifier.width(200.dp).height(28.dp).background(Blocks.Tomato), contentAlignment = Alignment.CenterStart) {
                            Text("${state.tiles.size} COLLECTIONS", color = Blocks.Ember, fontSize = 14.sp, fontWeight = FontWeight.ExtraBold, modifier = Modifier.padding(start = 10.dp))
                        }
                        FILTERS.forEachIndexed { i, label ->
                            val n = when (i) { 0 -> state.tiles.size; 1 -> franchises; 2 -> universes; else -> studios }
                            BlockFilter("$label  $n", state.filter == i, { state.filter = i }, Modifier.weight(1f))
                        }
                    }
                    LazyVerticalGrid(
                        state = state.grid,
                        columns = GridCells.Fixed(6),
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                        modifier = Modifier.fillMaxSize(),
                    ) {
                        items(shown, key = { it.key }) { tile ->
                            CollectionCard(
                                tile,
                                Modifier.focusRequester(requesters.getOrPut(tile.key) { FocusRequester() }),
                                onClick = { state.lastKey = tile.key; onOpen(tile) },
                                onFocused = { state.lastKey = tile.key },
                            )
                        }
                    }
                }
            } else Column(contentModifier.fillMaxSize()) {
                Column(Modifier.padding(start = 40.dp, top = 22.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(14.dp), verticalAlignment = Alignment.Bottom) {
                        Text("Collections", color = Palette.Text, fontSize = 24.sp, fontWeight = FontWeight.Bold)
                        Text(
                            "${state.tiles.size} collections" + (state.status?.let { "  ·  $it" } ?: ""),
                            color = Palette.TextMuted, fontSize = 12.sp, modifier = Modifier.padding(bottom = 4.dp),
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                        FILTERS.forEachIndexed { i, label ->
                            val n = when (i) { 0 -> state.tiles.size; 1 -> franchises; 2 -> universes; else -> studios }
                            GlassButton("$label  $n", { state.filter = i }, primary = state.filter == i, compact = true)
                        }
                    }
                }
                LazyVerticalGrid(
                    state = state.grid,
                    columns = GridCells.Fixed(5),
                    contentPadding = PaddingValues(start = 40.dp, end = 40.dp, top = 16.dp, bottom = 40.dp),
                    horizontalArrangement = Arrangement.spacedBy(16.dp),
                    verticalArrangement = Arrangement.spacedBy(18.dp),
                    modifier = Modifier.fillMaxSize(),
                ) {
                    items(shown, key = { it.key }) { tile ->
                        CollectionCard(
                            tile,
                            Modifier.focusRequester(requesters.getOrPut(tile.key) { FocusRequester() }),
                            onClick = { state.lastKey = tile.key; onOpen(tile) },
                            onFocused = { state.lastKey = tile.key },
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun CollectionCard(tile: CollectionTile, modifier: Modifier, onClick: () -> Unit, onFocused: () -> Unit) {
    if (UiSettings.blocks) {
        val colour = Blocks.Tiles[(tile.name.hashCode() and 0x7fffffff) % Blocks.Tiles.size]
        val ink = Blocks.onTile(colour)
        Column(modifier, verticalArrangement = Arrangement.spacedBy(4.dp)) {
            FocusBox(onClick = onClick, onFocused = onFocused, modifier = Modifier.fillMaxWidth().aspectRatio(2f / 3f), shape = RoundedCornerShape(0.dp), focusedScale = 1f, edge = false) { _ ->
                Column(Modifier.fillMaxSize().background(Blocks.Soot), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    for (row in 0..1) {
                        Row(Modifier.weight(1f).fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                            for (col in 0..1) {
                                val url = tile.posters.getOrNull(row * 2 + col)
                                Box(Modifier.weight(1f).fillMaxHeight().background(Blocks.Charcoal)) {
                                    if (url != null) AsyncImage(model = url, contentDescription = null, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
                                }
                            }
                        }
                    }
                }
            }
            val total = tile.total
            Column(Modifier.fillMaxWidth().height(50.dp).background(colour).padding(horizontal = 8.dp, vertical = 4.dp), verticalArrangement = Arrangement.Center) {
                Text(tile.name.uppercase(), color = ink, fontSize = 13.sp, lineHeight = 13.sp, fontWeight = FontWeight.ExtraBold, maxLines = 2, overflow = TextOverflow.Ellipsis)
                Text(
                    (tile.kind + " · " + if (total != null && total > tile.owned) "${tile.owned} of $total films" else "${tile.owned} films").uppercase(),
                    color = ink.copy(alpha = 0.75f), fontSize = 10.sp, fontWeight = FontWeight.Bold, maxLines = 1,
                )
            }
        }
        return
    }
    Column(modifier, verticalArrangement = Arrangement.spacedBy(4.dp)) {
        FocusBox(
            onClick = onClick,
            onFocused = onFocused,
            modifier = Modifier.fillMaxWidth().aspectRatio(0.68f),
            edge = UiSettings.posterBorder,
            focusedScale = 1.05f,
        ) { _ ->
            Box(Modifier.fillMaxSize().background(Palette.GlassFill)) {
                Column(Modifier.fillMaxSize()) {
                    for (row in 0..1) {
                        Row(Modifier.weight(1f).fillMaxWidth()) {
                            for (col in 0..1) {
                                val url = tile.posters.getOrNull(row * 2 + col)
                                Box(Modifier.weight(1f).fillMaxHeight().background(Color(0x22FFFFFF))) {
                                    if (url != null) AsyncImage(model = url, contentDescription = null, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
                                }
                            }
                        }
                    }
                }
                Text(
                    tile.kind.uppercase(), color = Palette.Text, fontSize = 8.sp, fontWeight = FontWeight.Bold, letterSpacing = 0.8.sp,
                    modifier = Modifier.align(Alignment.TopStart).padding(6.dp)
                        .background(Color(0x99000000), pillShape())
                        .padding(horizontal = 7.dp, vertical = 2.dp),
                )
            }
        }
        // Room for the focused tile to grow into without its border crossing the name.
        Box(Modifier.height(8.dp))
        Text(tile.name, color = Palette.Text, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
        val total = tile.total
        Text(
            if (total != null && total > tile.owned) "${tile.owned} of $total films" else "${tile.owned} films",
            color = Palette.TextMuted, fontSize = 11.sp,
        )
        if (total != null && total > tile.owned) {
            Box(Modifier.fillMaxWidth().height(3.dp).background(Color(0x33FFFFFF), pillShape())) {
                Box(Modifier.fillMaxWidth((tile.owned.toFloat() / total).coerceIn(0f, 1f)).fillMaxHeight().background(Palette.Accent, pillShape()))
            }
        }
    }
}
