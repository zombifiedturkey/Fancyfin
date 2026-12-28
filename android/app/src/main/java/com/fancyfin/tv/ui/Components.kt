package com.fancyfin.tv.ui

import androidx.compose.foundation.layout.width
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.fancyfin.tv.data.Item
import com.fancyfin.tv.data.JellyfinClient

/**
 * Anything you can move to with the remote. It grows a little and gets a bright edge when focused.
 * The click handler is what the centre button of the remote triggers.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun FocusBox(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    onLongClick: (() -> Unit)? = null,
    shape: RoundedCornerShape = RoundedCornerShape(UiSettings.corner.card),
    focusedScale: Float = 1.08f,
    edge: Boolean = true,
    onFocused: () -> Unit = {},
    content: @Composable BoxScope.(focused: Boolean) -> Unit,
) {
    var focused by remember { mutableStateOf(false) }
    val scale by animateFloatAsState(if (focused && !UiSettings.blocks) focusedScale else 1f, label = "focusScale")
    Box(
        modifier
            .scale(scale)
            .clip(shape)
            .then(
                // The bright ring around whatever you're on always stays; the faint one at rest is optional.
                if (focused) {
                    Modifier.border(BorderStroke(if (UiSettings.blocks) 4.dp else 2.dp, if (UiSettings.blocks) Blocks.Tomato else Palette.Text), shape)
                } else if (edge) {
                    Modifier.border(BorderStroke(1.dp, Palette.GlassEdge), shape)
                } else {
                    Modifier
                },
            )
            .onFocusChanged {
                focused = it.isFocused
                if (it.isFocused) onFocused()
            }
            .combinedClickable(onClick = onClick, onLongClick = onLongClick),
    ) {
        content(focused)
    }
}

/** A frosted button. The primary one is filled with the accent colour. */
@Composable
fun GlassButton(
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    primary: Boolean = false,
    clear: Boolean = false,
    onFocused: () -> Unit = {},
    compact: Boolean = false,
    small: Boolean = false,
) {
    FocusBox(
        onClick = onClick,
        onFocused = onFocused,
        modifier = modifier.height(if (small) 20.dp else if (compact) 26.dp else 36.dp),
        shape = RoundedCornerShape(UiSettings.corner.button),
        focusedScale = 1.06f,
    ) { focused ->
        val blocks = UiSettings.blocks
        val fill = when {
            blocks && primary -> Blocks.Cream
            blocks && clear -> Blocks.Soot
            blocks -> Blocks.Charcoal
            primary && focused -> Palette.Accent
            primary -> Palette.Accent.copy(alpha = 0.85f)
            focused -> Palette.GlassFillStrong
            clear -> Color.White.copy(alpha = 0.06f)
            else -> Palette.GlassFill
        }
        Box(Modifier.fillMaxHeight().background(fill).padding(horizontal = if (small) 9.dp else if (compact) 12.dp else 18.dp), contentAlignment = Alignment.Center) {
            Text(
                label.caps(),
                color = if (primary) (if (blocks) Blocks.Ember else Color.Black) else Palette.Text,
                fontSize = if (small) 9.sp else if (compact) 11.sp else 13.sp,
                fontWeight = FontWeight.SemiBold,
            )
        }
    }
}

@Composable
fun ProgressLine(progress: Float, modifier: Modifier = Modifier) {
    Box(modifier.fillMaxWidth().height(if (UiSettings.blocks) 5.dp else 3.dp).background(if (UiSettings.blocks) Blocks.Ground else Color(0x66000000))) {
        Box(Modifier.fillMaxHeight().fillMaxWidth(progress).background(if (UiSettings.blocks) Blocks.Cream else Palette.Accent))
    }
}

/** A card showing an item's picture, with an optional line of text beneath. */
@Composable
fun ItemCard(
    item: Item,
    client: JellyfinClient,
    width: Dp,
    height: Dp,
    landscape: Boolean,
    onClick: () -> Unit,
    onFocused: () -> Unit = {},
    modifier: Modifier = Modifier,
    blockH: Dp = 38.dp,
) {
    if (UiSettings.blocks && !landscape) {
        androidx.compose.foundation.layout.Column(Modifier.width(width), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            ItemFace(item, client, width, height, false, onClick, onFocused, modifier)
            val tile = Blocks.Tiles[(item.name.hashCode() and 0x7fffffff) % Blocks.Tiles.size]
            val ink = Blocks.onTile(tile)
            androidx.compose.foundation.layout.Column(
                Modifier.fillMaxWidth().height(blockH).background(tile).padding(horizontal = 6.dp, vertical = 3.dp),
                verticalArrangement = Arrangement.Center,
            ) {
                Text((item.seriesName ?: item.name).caps(), color = ink, fontSize = if (blockH > 44.dp) 13.sp else 10.sp, lineHeight = if (blockH > 44.dp) 13.sp else 11.sp, fontWeight = FontWeight.ExtraBold, maxLines = if (blockH > 44.dp) 2 else 1, overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis)
                val sub = listOfNotNull(item.episodeLabel, item.year?.toString()).joinToString(" · ")
                if (sub.isNotEmpty()) Text(sub, color = ink.copy(alpha = 0.75f), fontSize = 9.sp, fontWeight = FontWeight.Bold, maxLines = 1)
            }
        }
        return
    }
    ItemFace(item, client, width, height, landscape, onClick, onFocused, modifier)
}

@Composable
private fun ItemFace(
    item: Item,
    client: JellyfinClient,
    width: Dp,
    height: Dp,
    landscape: Boolean,
    onClick: () -> Unit,
    onFocused: () -> Unit,
    modifier: Modifier,
) {
    val url = if (landscape) client.landscape(item) else client.poster(item) ?: client.landscape(item)
    FocusBox(
        onClick = onClick,
        modifier = modifier.size(width, height),
        onFocused = onFocused,
        edge = UiSettings.posterBorder,
    ) {
        val tile = Blocks.Tiles[(item.name.hashCode() and 0x7fffffff) % Blocks.Tiles.size]
        Box(Modifier.fillMaxWidth().fillMaxHeight().background(if (UiSettings.blocks) (if (url == null) tile else Blocks.Soot) else Palette.GlassFill))
        if (url != null) {
            AsyncImage(
                model = url,
                contentDescription = item.name,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxWidth().fillMaxHeight(),
            )
        } else {
            Text(
                item.name.caps(),
                color = if (UiSettings.blocks) Blocks.onTile(tile) else Palette.TextMuted,
                fontSize = if (UiSettings.blocks) 17.sp else 11.sp,
                fontWeight = if (UiSettings.blocks) FontWeight.ExtraBold else null,
                lineHeight = if (UiSettings.blocks) 17.sp else androidx.compose.ui.unit.TextUnit.Unspecified,
                modifier = Modifier.align(if (UiSettings.blocks) Alignment.BottomStart else Alignment.Center).padding(8.dp),
            )
        }
        item.progress?.let { ProgressLine(it, Modifier.align(Alignment.BottomStart)) }
    }
}

/** A flat filter or sort block (28dp tall); give it a weight to share a row evenly. */
@Composable
internal fun BlockFilter(label: String, on: Boolean, onClick: () -> Unit, modifier: Modifier = Modifier, onFocused: () -> Unit = {}) {
    FocusBox(onClick = onClick, onFocused = onFocused, modifier = modifier.height(28.dp), shape = RoundedCornerShape(0.dp), focusedScale = 1f, edge = false) {
        Box(Modifier.fillMaxSize().background(if (on) Blocks.Cream else Blocks.Charcoal), contentAlignment = Alignment.Center) {
            Text(label.caps(), color = if (on) Blocks.Ember else Blocks.Cream, fontSize = 13.sp, fontWeight = FontWeight.ExtraBold, maxLines = 1)
        }
    }
}

/** A message in a block, for "Loading…" and "Nothing found" where the Blocks pages would otherwise show black. */
@Composable
internal fun BlocksMessage(text: String, modifier: Modifier = Modifier) {
    Box(modifier.background(Blocks.Charcoal), contentAlignment = Alignment.Center) {
        Text(text.caps(), color = Blocks.Cream, fontSize = 18.sp, fontWeight = FontWeight.ExtraBold)
    }
}

/** Small facts about an item in one line: year, rating, length. */
@Composable
fun MetaLine(item: Item, modifier: Modifier = Modifier) {
    val parts = ArrayList<String>()
    item.episodeLabel?.let { parts.add(it) }
    item.year?.let { parts.add(it.toString()) }
    item.officialRating?.let { parts.add(it) }
    if (item.runtimeMinutes > 0) {
        val h = item.runtimeMinutes / 60
        val m = item.runtimeMinutes % 60
        parts.add(if (h > 0) "${h}h ${m}m" else "${m}m")
    }
    item.rating?.let { parts.add("★ " + "%.1f".format(it)) }
    Row(modifier, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        Text(parts.joinToString("   ·   "), color = Palette.TextMuted, fontSize = 12.sp)
    }
}

/** The small pill on a poster for something that isn't on your server. */
@Composable
fun NotOnServerPill(modifier: Modifier = Modifier) {
    val shape = pillShape()
    Text(
        "Not on server".caps(), color = if (UiSettings.blocks) Blocks.Warn else Palette.Text, fontSize = 8.sp, fontWeight = FontWeight.SemiBold, maxLines = 1,
        modifier = modifier
            .background(if (UiSettings.blocks) Blocks.Ground else Color(0xCC000000), shape)
            .border(1.dp, Palette.GlassEdge, shape)
            .padding(horizontal = 7.dp, vertical = 2.dp),
    )
}

/** The big rounded button on a title page: solid white for the main action, frosted for the rest. */
@Composable
fun PillButton(
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    solid: Boolean = false,
    small: Boolean = false,
) {
    FocusBox(
        onClick = onClick,
        modifier = modifier.height(if (small) 22.dp else 30.dp),
        shape = pillShape(),
        focusedScale = 1.06f,
        edge = false,
    ) { focused ->
        val blocks = UiSettings.blocks
        val ink = if (solid) (if (blocks) Blocks.Ember else Color.Black) else Palette.Text
        Row(
            Modifier.fillMaxHeight()
                .background(
                    if (blocks) (if (solid) Blocks.Cream else Blocks.Charcoal)
                    else if (solid) Color.White.copy(alpha = if (focused) 1f else 0.92f) else Color.White.copy(alpha = if (focused) 0.32f else 0.18f),
                )
                .padding(horizontal = if (small) 11.dp else 16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(if (small) 4.dp else 6.dp),
        ) {
            if (icon != null) Icon(icon, null, tint = ink, modifier = Modifier.size(if (small) 11.dp else 14.dp))
            Text(label.caps(), color = ink, fontSize = if (small) 10.sp else 12.sp, fontWeight = FontWeight.SemiBold)
        }
    }
}

/** A small round button with just an icon (favourite, watched). Filled white when it's switched on. */
@Composable
fun IconCircleButton(icon: ImageVector, on: Boolean, onClick: () -> Unit, modifier: Modifier = Modifier, small: Boolean = false) {
    FocusBox(
        onClick = onClick,
        modifier = modifier.size(if (small) 22.dp else 30.dp),
        shape = pillShape(),
        focusedScale = 1.1f,
        edge = false,
    ) { focused ->
        Box(
            Modifier.fillMaxSize().background(
                if (UiSettings.blocks) (if (on) Blocks.Cream else Blocks.Charcoal)
                else if (on) Color.White else Color.White.copy(alpha = if (focused) 0.32f else 0.18f),
            ),
            contentAlignment = Alignment.Center,
        ) {
            Icon(icon, null, tint = if (on) (if (UiSettings.blocks) Blocks.Ember else Color.Black) else Palette.Text, modifier = Modifier.size(if (small) 12.dp else 15.dp))
        }
    }
}
