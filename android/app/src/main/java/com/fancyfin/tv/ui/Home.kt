package com.fancyfin.tv.ui

import android.graphics.drawable.BitmapDrawable
import androidx.compose.animation.Crossfade
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import coil.imageLoader
import coil.request.ImageRequest
import coil.request.SuccessResult
import com.fancyfin.tv.data.JellyfinClient

/**
 * The main colour of a picture (averaged from a tiny copy of it), nudged so it works as a tint:
 * richer than a plain average, never too dark or too bright. Fades between pictures.
 */
@Composable
fun rememberAmbient(url: String?): Color {
    val context = LocalContext.current
    var target by remember { mutableStateOf(Color(0xFF3A2A22)) }
    LaunchedEffect(url) {
        if (url == null) return@LaunchedEffect
        try {
            val request = ImageRequest.Builder(context).data(url).size(24).allowHardware(false).build()
            val bitmap = ((context.imageLoader.execute(request) as? SuccessResult)?.drawable as? BitmapDrawable)?.bitmap
                ?: return@LaunchedEffect
            var r = 0L
            var g = 0L
            var b = 0L
            var n = 0
            for (y in 0 until bitmap.height) {
                for (x in 0 until bitmap.width) {
                    val p = bitmap.getPixel(x, y)
                    r += (p shr 16) and 255
                    g += (p shr 8) and 255
                    b += p and 255
                    n++
                }
            }
            if (n == 0) return@LaunchedEffect
            val hsv = FloatArray(3)
            android.graphics.Color.RGBToHSV((r / n).toInt(), (g / n).toInt(), (b / n).toInt(), hsv)
            hsv[1] = (hsv[1] * 1.35f).coerceIn(0f, 0.9f)
            hsv[2] = hsv[2].coerceIn(0.38f, 0.7f)
            target = Color(android.graphics.Color.HSVToColor(hsv))
        } catch (e: Exception) {
            // Keep the last colour.
        }
    }
    return animateColorAsState(target, tween(700), label = "ambient").value
}

/** The full-screen picture of whatever you're on, washed with its own colour from the left. */
@Composable
fun HeroBackdrop(entry: HeroEntry?, compact: Boolean = false, picture: Boolean = true) = HeroBackdropUrl(entry?.backdrop ?: entry?.poster, compact, picture = picture)

@Composable
fun HeroBackdropUrl(url: String?, compact: Boolean = false, topInset: androidx.compose.ui.unit.Dp = 0.dp, picture: Boolean = true) {
    // This page is all about the big picture, so it shows whatever the Settings background choice is.
    if (url == null || (UiSettings.blocks && !picture)) {
        Backdrop(null)
        return
    }
    val deep = Palette.Background
    if (UiSettings.blocks) {
        // A hard-edged picture block top right, the rest flat ground.
        Box(Modifier.fillMaxSize().background(Blocks.Ground)) {
            Box(Modifier.align(Alignment.TopEnd).padding(top = 4.dp + topInset, end = 4.dp).fillMaxWidth(if (compact) 0.40f else 0.42f).fillMaxHeight(if (compact) 0.30f else 0.5f).background(Blocks.Soot)) {
                Crossfade(targetState = url, label = "hero") { target ->
                    AsyncImage(model = target, contentDescription = null, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
                }
            }
        }
        return
    }
    Box(Modifier.fillMaxSize().background(deep)) {
        Crossfade(targetState = url, label = "hero") { target ->
            AsyncImage(model = target, contentDescription = null, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
        }
        // Solid picture in the top right corner, fading diagonally into the accent colour toward the bottom left.
        Box(
            Modifier.fillMaxSize().background(
                Brush.linearGradient(
                    0f to Color.Transparent,
                    0.3f to Color.Transparent,
                    0.62f to deep.copy(alpha = 0.78f),
                    1f to deep.copy(alpha = 0.97f),
                    start = androidx.compose.ui.geometry.Offset(Float.POSITIVE_INFINITY, 0f),
                    end = androidx.compose.ui.geometry.Offset(0f, Float.POSITIVE_INFINITY),
                ),
            ),
        )
        // Darker toward the bottom so the rows of posters stay easy to see.
        Box(
            Modifier.fillMaxSize().background(
                Brush.verticalGradient(
                    0.7f to Color.Transparent,
                    1f to Color.Black.copy(alpha = 0.5f),
                ),
            ),
        )
    }
}

/** The Blocks look of the title block: one ocean-blue block with the name, a row of small facts and the description. */
@Composable
private fun BlocksInfo(entry: HeroEntry?, modifier: Modifier) {
    if (entry == null || entry.isMore) return
    BlocksInfoFill(entry, modifier.fillMaxWidth(0.59f).padding(start = 4.dp, top = 4.dp, bottom = 4.dp))
}

/** The blue title block, filling whatever space it is given (and staying blue when there is nothing to show). */
@Composable
fun BlocksInfoFill(entry: HeroEntry?, modifier: Modifier) {
    Box(modifier.background(Blocks.Ocean).padding(horizontal = 18.dp, vertical = 12.dp)) {
        if (entry == null || entry.isMore) return@Box
        val server = entry.onServer
        Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.SpaceBetween) {
            Text(
                (entry.subtitle ?: server?.tagline ?: if (server == null) "Not on your server" else "").uppercase(),
                color = Blocks.Ice, fontSize = 11.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis,
            )
            Text(entry.title.uppercase(), color = Blocks.Cream, fontSize = 38.sp, lineHeight = 36.sp, fontWeight = FontWeight.ExtraBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp), verticalAlignment = Alignment.CenterVertically) {
                val chips = listOfNotNull(
                    entry.year?.toString(),
                    server?.officialRating,
                    server?.runtimeMinutes?.let { runtimeLabel(it) },
                    entry.genres.firstOrNull(),
                )
                chips.forEach {
                    Text(it.uppercase(), color = Blocks.Cream, fontSize = 11.sp, fontWeight = FontWeight.Bold, maxLines = 1, modifier = Modifier.background(Blocks.Charcoal).padding(horizontal = 7.dp, vertical = 2.dp))
                }
                entry.rating?.let {
                    Text("★ " + "%.1f".format(it), color = Blocks.Ink, fontSize = 11.sp, fontWeight = FontWeight.Bold, modifier = Modifier.background(Blocks.Paper).padding(horizontal = 7.dp, vertical = 2.dp))
                }
                if (server == null) {
                    Text((entry.status ?: "Not on your server").uppercase(), color = Blocks.Warn, fontSize = 11.sp, fontWeight = FontWeight.Bold, maxLines = 1, modifier = Modifier.background(Blocks.Ground).padding(horizontal = 7.dp, vertical = 2.dp))
                }
            }
            Text(entry.overview ?: "", color = Blocks.Ice, fontSize = 12.sp, lineHeight = 14.sp, maxLines = 2, overflow = TextOverflow.Ellipsis)
        }
    }
}

private fun runtimeLabel(minutes: Int): String? =
    if (minutes <= 0) null else if (minutes >= 60) "${minutes / 60}h ${minutes % 60}m" else "${minutes}m"

/** The title block above the rows: logo or name, a line of facts, and the description. */
@Composable
fun InfoBlock(entry: HeroEntry?, client: JellyfinClient, modifier: Modifier = Modifier) {
    if (UiSettings.blocks) {
        BlocksInfo(entry, modifier)
        return
    }
    Column(
        modifier.fillMaxWidth().padding(start = 20.dp, end = 60.dp, bottom = 10.dp),
        verticalArrangement = Arrangement.Bottom,
    ) {
        if (entry == null || entry.isMore) return@Column
        val server = entry.onServer
        val logo = server?.let { client.logo(it) }
        if (logo != null) {
            AsyncImage(
                model = logo, contentDescription = entry.title, contentScale = ContentScale.Fit,
                alignment = Alignment.CenterStart, modifier = Modifier.height(64.dp).width(280.dp),
            )
        } else {
            if (UiSettings.blocks) {
                Text(entry.title.caps(), color = Palette.Text, fontSize = 44.sp, lineHeight = 40.sp, fontWeight = FontWeight.ExtraBold, maxLines = 2, overflow = TextOverflow.Ellipsis, modifier = Modifier.width(520.dp))
            } else {
                Text(entry.title, color = Palette.Text, fontSize = 30.sp, fontWeight = FontWeight.Bold, maxLines = 2, overflow = TextOverflow.Ellipsis, modifier = Modifier.width(520.dp))
            }
        }
        (entry.subtitle ?: server?.tagline)?.let {
            Text(it.caps(), color = if (UiSettings.blocks) Blocks.Ice else Palette.Text, fontSize = 12.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(top = 6.dp))
        }
        Row(Modifier.padding(top = 6.dp), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
            val facts = listOfNotNull(
                entry.year?.toString(),
                server?.runtimeMinutes?.let { runtimeLabel(it) },
                entry.genres.takeIf { it.isNotEmpty() }?.joinToString(", "),
            )
            if (facts.isNotEmpty()) Text(facts.joinToString("   "), color = Palette.Text, fontSize = 10.sp, fontWeight = FontWeight.SemiBold, maxLines = 1)
            server?.officialRating?.let {
                Text(
                    it, color = Palette.Text, fontSize = 9.sp, fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.background(if (UiSettings.blocks) Blocks.Charcoal else Color(0x33FFFFFF), RoundedCornerShape(if (UiSettings.blocks) 0.dp else 4.dp)).padding(horizontal = 5.dp, vertical = 1.dp),
                )
            }
            entry.rating?.let { Text("★ " + "%.1f".format(it), color = Palette.Text, fontSize = 10.sp, fontWeight = FontWeight.SemiBold) }
            if (server == null) {
                Text(
                    entry.status?.let { "Not on your server · $it" } ?: "Not on your server",
                    color = Palette.Text, fontSize = 9.sp, fontWeight = FontWeight.SemiBold,
                    modifier = (if (UiSettings.blocks) Modifier.background(Blocks.Ground) else Modifier.border(1.dp, Palette.GlassEdge, pillShape())).padding(horizontal = 7.dp, vertical = 1.dp),
                )
            }
        }
        entry.overview?.let {
            Text(it, color = Palette.Text, fontSize = 12.sp, maxLines = 2, overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(top = 6.dp).width(520.dp))
        }
    }
}
