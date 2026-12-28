package com.fancyfin.tv.ui

import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.type
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.fancyfin.tv.data.Item
import com.fancyfin.tv.data.JellyfinClient
import kotlinx.coroutines.delay

/** The search box and its results, kept so Back from a title returns to them. */
class SearchState {
    var query by mutableStateOf("")
    var results by mutableStateOf<List<Item>>(emptyList())
    var status by mutableStateOf("Press the centre button on the box to type.")
    var searched: String? = null
}

/** Type a title (centre button opens the keyboard) and the matching movies and shows appear. */
@Composable
fun SearchScreen(
    state: SearchState,
    client: JellyfinClient,
    onOpen: (Item) -> Unit,
    onTab: (Tab) -> Unit,
    onSignOut: () -> Unit,
) {
    var query by state::query
    var results by state::results
    var status by state::status

    LaunchedEffect(query) {
        val q = query.trim()
        if (q == state.searched && results.isNotEmpty()) return@LaunchedEffect
        if (q.length < 2) {
            results = emptyList()
            status = "Press the centre button on the box to type."
            return@LaunchedEffect
        }
        delay(400)
        status = "Searching…"
        try {
            results = client.search(q)
            state.searched = q
            status = if (results.isEmpty()) "Nothing found for \"$q\"." else ""
        } catch (e: Exception) {
            status = "Couldn't reach your server."
        }
    }

    Shell(Tab.Search, onTab, onSignOut) { contentModifier ->
        Box(Modifier.fillMaxSize().background(Palette.Background)) {
            if (UiSettings.blocks) {
                val focusMgr = androidx.compose.ui.platform.LocalFocusManager.current
                androidx.compose.foundation.layout.BoxWithConstraints(contentModifier.fillMaxSize().padding(4.dp)) {
                    val tileW = (maxWidth - 20.dp) / 6
                    val posterH = tileW * 3 / 2
                    Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        androidx.compose.foundation.layout.Row(Modifier.fillMaxWidth().height(48.dp), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            Box(Modifier.width(150.dp).fillMaxHeight().background(Blocks.Tomato), contentAlignment = androidx.compose.ui.Alignment.CenterStart) {
                                Text("SEARCH", color = Blocks.Ember, fontSize = 28.sp, fontWeight = androidx.compose.ui.text.font.FontWeight.ExtraBold, modifier = Modifier.padding(start = 14.dp))
                            }
                            androidx.compose.foundation.text.BasicTextField(
                                value = query,
                                onValueChange = { query = it },
                                singleLine = true,
                                textStyle = androidx.compose.ui.text.TextStyle(color = Blocks.Ink, fontSize = 24.sp, fontWeight = androidx.compose.ui.text.font.FontWeight.ExtraBold),
                                cursorBrush = androidx.compose.ui.graphics.SolidColor(Blocks.Tomato),
                                keyboardOptions = androidx.compose.foundation.text.KeyboardOptions(imeAction = androidx.compose.ui.text.input.ImeAction.Next),
                                keyboardActions = androidx.compose.foundation.text.KeyboardActions(onNext = { focusMgr.moveFocus(androidx.compose.ui.focus.FocusDirection.Down) }),
                                modifier = Modifier.weight(1f).fillMaxHeight().onPreviewKeyEvent { ev ->
                                    if (ev.type == androidx.compose.ui.input.key.KeyEventType.KeyDown && ev.key == androidx.compose.ui.input.key.Key.DirectionDown) {
                                        focusMgr.moveFocus(androidx.compose.ui.focus.FocusDirection.Down); true
                                    } else if (ev.type == androidx.compose.ui.input.key.KeyEventType.KeyDown && ev.key == androidx.compose.ui.input.key.Key.DirectionUp) {
                                        focusMgr.moveFocus(androidx.compose.ui.focus.FocusDirection.Up); true
                                    } else false
                                },
                                decorationBox = { inner ->
                                    Box(Modifier.fillMaxSize().background(Blocks.Paper).padding(horizontal = 14.dp), contentAlignment = androidx.compose.ui.Alignment.CenterStart) {
                                        if (query.isEmpty()) Text("TYPE TO SEARCH MOVIES AND SHOWS", color = Blocks.Stone, fontSize = 18.sp, fontWeight = androidx.compose.ui.text.font.FontWeight.ExtraBold)
                                        inner()
                                    }
                                },
                            )
                            Box(Modifier.width(250.dp).fillMaxHeight().background(Blocks.Charcoal), contentAlignment = androidx.compose.ui.Alignment.Center) {
                                Text((status.ifEmpty { "${results.size} results" }).caps(), color = Blocks.Cream, fontSize = 13.sp, fontWeight = androidx.compose.ui.text.font.FontWeight.ExtraBold, maxLines = 2, modifier = Modifier.padding(horizontal = 8.dp))
                            }
                        }
                        LazyVerticalGrid(
                            columns = GridCells.Fixed(6),
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp),
                            modifier = Modifier.fillMaxSize(),
                        ) {
                            items(results) { item -> ItemCard(item, client, tileW, posterH, false, onClick = { onOpen(item) }, blockH = 50.dp) }
                        }
                    }
                }
            } else Column(contentModifier.fillMaxSize()) {
                Column(Modifier.padding(start = 48.dp, top = 24.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Field("Search movies and shows", query, { query = it }, wide = true)
                    if (status.isNotEmpty()) Text(status, color = Palette.TextMuted, fontSize = 12.sp)
                }
                LazyVerticalGrid(
                    columns = GridCells.Fixed(8),
                    contentPadding = PaddingValues(start = 48.dp, end = 48.dp, top = 16.dp, bottom = 32.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp),
                    modifier = Modifier.fillMaxSize(),
                ) {
                    items(results) { item ->
                        ItemCard(item, client, 96.dp, 144.dp, false, onClick = { onOpen(item) })
                    }
                }
            }
        }
    }
}
