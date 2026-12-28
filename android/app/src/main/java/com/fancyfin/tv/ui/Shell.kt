package com.fancyfin.tv.ui

import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.Icon
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.foundation.rememberScrollState
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.Crossfade
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.focusGroup
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.size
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
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusDirection
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onKeyEvent
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import kotlinx.coroutines.delay

/** Who is signed in, for the little avatar on the rail and menu. */
object UserState {
    var name by mutableStateOf<String?>(null)
}

/** The wallpaper currently showing, so the menu can frost it. */
object WallpaperState {
    var url by mutableStateOf<String?>(null)
}

enum class Tab(val label: String, val section: String, val inMenu: Boolean = true) {
    Search("Search", "Browse"),
    Home("Home", "Browse"),
    Movies("Movies", "Browse"),
    Shows("TV Shows", "Browse"),
    Collections("Collections", "Browse"),
    Discover("Discover", "Browse"),
    Live("Live TV", "Browse"),
    // Still reachable in code, no longer in the menu.
    AllMovies("All movies", "Library", false),
    AllShows("All shows", "Library", false),
    Attention("Needs attention", "System", false),
    Downloads("Downloads", "System", false),
    Settings("Settings", "System"),
}

/**
 * The wallpaper: a small picture stretched to fill the screen, which blurs it without any blur effect
 * (the Shield's Android version has none), then darkened so text stays readable. Or, if you've chosen
 * it in Settings, a gradient built from your accent colour.
 */
@Composable
fun Backdrop(url: String?) {
    SideEffect { WallpaperState.url = url }
    if (UiSettings.blocks) {
        // Blocks is flat: the ground colour, nothing on it.
        Box(Modifier.fillMaxSize().background(Blocks.Ground))
        return
    }
    Box(Modifier.fillMaxSize().background(Palette.Background)) {
        if (UiSettings.backgroundPicture && url != null) {
            Crossfade(targetState = url, label = "backdrop") { target ->
                AsyncImage(
                    model = target,
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize(),
                )
            }
            Box(Modifier.fillMaxSize().background(Palette.Background.copy(alpha = 0.70f)))
        } else {
            val accent = Palette.Accent
            Box(
                Modifier.fillMaxSize().background(
                    Brush.linearGradient(
                        listOf(
                            lerp(Palette.Background, accent, 0.42f),
                            lerp(Palette.Background, accent, 0.14f),
                            Palette.Background,
                        ),
                    ),
                ),
            )
        }
        Box(
            Modifier.fillMaxSize().background(
                Brush.verticalGradient(0f to Palette.Background.copy(alpha = 0.25f), 1f to Palette.Background.copy(alpha = 0.95f)),
            ),
        )
    }
}

/**
 * Wraps a screen with the side menu. The menu stays out of sight: press left at the far left edge
 * and it slides in; press right (or Back) and it slides away, leaving the whole screen for content.
 * The content gets a modifier that lets the shell put focus back on it.
 */
private fun tabIcon(tab: Tab): ImageVector = when (tab) {
    Tab.Search -> Icons.Filled.Search
    Tab.Home -> Icons.Filled.Home
    Tab.Movies -> Icons.Filled.PlayArrow
    Tab.Collections -> Icons.Filled.Star
    Tab.Discover -> Icons.Filled.Favorite
    Tab.Live -> Icons.Filled.Notifications
    Tab.Settings -> Icons.Filled.Settings
    else -> Icons.Filled.Menu
}

@Composable
private fun Avatar(size: androidx.compose.ui.unit.Dp) {
    Box(Modifier.size(size).background(Palette.Accent, pillShape()), contentAlignment = Alignment.Center) {
        Text(
            (UserState.name?.firstOrNull() ?: 'F').uppercase(),
            color = if (UiSettings.blocks) Blocks.Ember else Color.Black, fontSize = (size.value * 0.5f).sp, fontWeight = FontWeight.Bold,
        )
    }
}

/** The time, in a small frosted pill at the top right. */
@Composable
fun ClockPill(modifier: Modifier = Modifier) {
    var now by remember { mutableStateOf(System.currentTimeMillis()) }
    LaunchedEffect(Unit) {
        while (true) {
            now = System.currentTimeMillis()
            delay(15_000)
        }
    }
    val text = remember(now / 60_000L) {
        java.text.SimpleDateFormat("h:mm a", java.util.Locale.getDefault()).format(java.util.Date(now))
    }
    if (UiSettings.blocks) {
        Box(modifier.background(Blocks.Paper), contentAlignment = Alignment.Center) {
            Text(text.uppercase(), color = Blocks.Ink, fontSize = 20.sp, fontWeight = FontWeight.ExtraBold)
        }
        return
    }
    Text(
        text, color = Palette.Text, fontSize = 10.sp, fontWeight = FontWeight.SemiBold,
        modifier = modifier.background(Color(0x59000000), RoundedCornerShape(UiSettings.corner.button)).border(1.dp, Palette.GlassEdge, RoundedCornerShape(UiSettings.corner.button)).padding(horizontal = 10.dp, vertical = 4.dp),
    )
}

/**
 * Wraps a screen with the side menu. Press left at the far left and a dark menu panel slides in; press right
 * (or Back) and it slides away. Hold OK on an entry to edit the menu: move it up or down, or unpin it.
 * The content gets a modifier that lets the shell put focus back on it.
 */
@OptIn(ExperimentalComposeUiApi::class)
@Composable
fun Shell(
    current: Tab,
    onTab: (Tab) -> Unit,
    onSignOut: () -> Unit,
    content: @Composable (Modifier) -> Unit,
) {
    val focus = LocalFocusManager.current
    var open by remember { mutableStateOf(false) }
    val sidebarFocus = remember { FocusRequester() }
    val contentFocus = remember { FocusRequester() }

    LaunchedEffect(open) {
        delay(80)
        try {
            if (open) sidebarFocus.requestFocus() else contentFocus.requestFocus()
        } catch (e: Exception) {
            // Nothing to focus yet.
        }
    }
    BackHandler(enabled = open) { open = false }
    var editing by remember { mutableStateOf<EditTarget?>(null) }
    // Back from the edit menu puts you back on the menu.
    LaunchedEffect(editing == null) {
        if (open && editing == null) {
            delay(80)
            try { sidebarFocus.requestFocus() } catch (e: Exception) { /* menu not showing */ }
        }
    }

    Box(
        Modifier.fillMaxSize().onKeyEvent { event ->
            // Left with nowhere further left to go: bring the menu in.
            if (!UiSettings.blocks && !open && event.type == KeyEventType.KeyDown && event.key == Key.DirectionLeft) {
                if (!focus.moveFocus(FocusDirection.Left)) open = true
                true
            } else {
                false
            }
        },
    ) {
        if (UiSettings.blocks) {
            val barFocus = remember { FocusRequester() }
            androidx.compose.runtime.CompositionLocalProvider(LocalTopBar provides barFocus) {
                Column(Modifier.fillMaxSize()) {
                    TopBar(current, onTab, barFocus, open) { open = !open }
                    Box(Modifier.weight(1f).fillMaxWidth()) {
                        content(Modifier.focusRequester(contentFocus).focusGroup())
                    }
                }
            }
        } else {
            content(Modifier.focusRequester(contentFocus).focusGroup())
            ClockPill(Modifier.align(Alignment.TopEnd).padding(top = 14.dp, end = 20.dp))
        }

        // Dim what's behind the menu so the text in it stays easy to read.
        AnimatedVisibility(visible = open && !UiSettings.blocks, enter = fadeIn(), exit = fadeOut()) {
            Box(Modifier.fillMaxSize().background(if (UiSettings.blocks) Color(0x99000000) else Color.Transparent).background(Brush.horizontalGradient(0f to Color(0x99000000), 0.5f to Color(0x44000000), 1f to Color(0x00000000))))
        }

        AnimatedVisibility(
            visible = open,
            modifier = Modifier.align(if (UiSettings.blocks) Alignment.TopEnd else Alignment.TopStart),
            enter = slideInHorizontally { if (UiSettings.blocks) it else -it } + fadeIn(),
            exit = slideOutHorizontally { if (UiSettings.blocks) it else -it } + fadeOut(),
        ) {
            val panel = RoundedCornerShape(UiSettings.corner.tile)
            Column(
                (if (UiSettings.blocks) {
                    // Under the top bar, with a black gap above and to the left, and the same gap on the right and bottom.
                    Modifier.padding(top = 54.dp).width(274.dp).fillMaxHeight().background(Blocks.Ground).padding(start = 4.dp, top = 4.dp, end = 4.dp, bottom = 4.dp).background(Blocks.Ocean)
                } else {
                    Modifier
                        .padding(start = 10.dp, top = 10.dp, bottom = 10.dp)
                        .width(190.dp)
                        .fillMaxHeight()
                        .clip(panel)
                        .background(Palette.Panel)
                        .background(Brush.verticalGradient(0f to Color.White.copy(alpha = 0.09f), 1f to Color.White.copy(alpha = 0.02f)))
                        .border(1.dp, Palette.GlassEdge, panel)
                })
                    .focusProperties { exit = { FocusRequester.Cancel } }
                    .focusGroup()
                    .onPreviewKeyEvent { event ->
                        if (event.type == KeyEventType.KeyDown && event.key == (if (UiSettings.blocks) Key.DirectionLeft else Key.DirectionRight)) {
                            open = false
                            true
                        } else {
                            false
                        }
                    }
                    .padding(start = 10.dp, end = 10.dp, top = 12.dp),
                verticalArrangement = Arrangement.spacedBy(if (UiSettings.blocks) 4.dp else 2.dp),
            ) {
                Row(Modifier.padding(start = 6.dp, bottom = 6.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Avatar(20.dp)
                    Text(UserState.name ?: "Fancyfin", color = Palette.Text, fontSize = 12.sp, fontWeight = FontWeight.Bold, maxLines = 1)
                }
                Column(
                    Modifier.weight(1f).verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(if (UiSettings.blocks) 4.dp else 2.dp),
                ) {
                    Pins.tabOrder.toList().filter { !(UiSettings.blocks && it == Tab.Live) }.forEach { tab ->
                        MenuItem(
                            label = tab.label,
                            selected = tab == current,
                            icon = tabIcon(tab),
                            modifier = if (tab == Tab.Search) Modifier.focusRequester(sidebarFocus) else Modifier,
                            onClick = { onTab(tab) },
                            onLongClick = {
                                editing = EditTarget(
                                    label = tab.label, canUnpin = false,
                                    canUp = { Pins.tabOrder.indexOf(tab) > 0 },
                                    canDown = { Pins.tabOrder.indexOf(tab) < Pins.tabOrder.size - 1 },
                                    up = { Pins.moveTab(tab, -1) }, down = { Pins.moveTab(tab, 1) }, unpin = {},
                                )
                            },
                        )
                    }
                    // Your pinned genres and collections, with headings only when something is pinned.
                    if (Pins.genres.isNotEmpty()) {
                        MenuHeading("GENRES")
                        Pins.genres.toList().forEach { g ->
                            MenuItem(
                                g.label, false, Icons.Filled.Star, Modifier, { MenuActions.genre(g.genre, g.types) },
                                onLongClick = {
                                    editing = EditTarget(
                                        label = g.label, canUnpin = true,
                                        canUp = { Pins.genres.indexOf(g) > 0 },
                                        canDown = { Pins.genres.indexOf(g) < Pins.genres.size - 1 },
                                        up = { Pins.moveGenre(g, -1) }, down = { Pins.moveGenre(g, 1) }, unpin = { Pins.removeGenre(g) },
                                    )
                                },
                            )
                        }
                    }
                    if (Pins.collections.isNotEmpty()) {
                        MenuHeading("COLLECTIONS")
                        Pins.collections.toList().forEach { c ->
                            MenuItem(
                                c.name, false, Icons.Filled.Star, Modifier, { MenuActions.collection(c.key) },
                                onLongClick = {
                                    editing = EditTarget(
                                        label = c.name, canUnpin = true,
                                        canUp = { Pins.collections.indexOf(c) > 0 },
                                        canDown = { Pins.collections.indexOf(c) < Pins.collections.size - 1 },
                                        up = { Pins.moveCollection(c, -1) }, down = { Pins.moveCollection(c, 1) }, unpin = { Pins.removeCollection(c) },
                                    )
                                },
                            )
                        }
                    }
                    MenuHeading("SYSTEM")
                    if (UiSettings.advanced) {
                        MenuItem("Needs attention", current == Tab.Attention, Icons.Filled.Warning, Modifier, { onTab(Tab.Attention) })
                        MenuItem("Downloads", current == Tab.Downloads, Icons.Filled.KeyboardArrowDown, Modifier, { onTab(Tab.Downloads) })
                    }
                    if (!UiSettings.blocks) MenuItem("Settings", current == Tab.Settings, tabIcon(Tab.Settings), Modifier, { onTab(Tab.Settings) })
                }
                MenuItem("Sign out", false, null, Modifier, onSignOut)
                Box(Modifier.height(10.dp))
            }
        }

        editing?.let { EditMenu(it) { editing = null } }
    }
}

/** Lets a page send focus up to the current tab of the top bar. */
val LocalTopBar = androidx.compose.runtime.staticCompositionLocalOf<FocusRequester?> { null }

/** The Blocks menu bar across the top: the Fancyfin block, one block per page, and the clock. */
@Composable
private fun TopBar(current: Tab, onTab: (Tab) -> Unit, barFocus: FocusRequester, menuOpen: Boolean, onMenu: () -> Unit) {
    // Settings takes the old Live TV spot at the end; Menu opens the side panel.
    val tabs = Pins.tabOrder.toList().filter { it != Tab.Settings && it != Tab.Live && it != Tab.Collections && it != Tab.Home } + Tab.Settings
    Row(Modifier.fillMaxWidth().height(54.dp).padding(start = 4.dp, end = 4.dp, top = 4.dp), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
        Box(Modifier.width(150.dp).fillMaxHeight().background(Blocks.Tomato), contentAlignment = Alignment.CenterStart) {
            Text("FANCYFIN", color = Blocks.Ember, fontSize = 30.sp, fontWeight = FontWeight.ExtraBold, maxLines = 1, modifier = Modifier.padding(start = 14.dp))
        }
        tabs.forEach { tab ->
            FocusBox(
                onClick = { onTab(tab) },
                modifier = Modifier.weight(1f).fillMaxHeight().then(if (tab == current) Modifier.focusRequester(barFocus) else Modifier),
                shape = RoundedCornerShape(0.dp),
                focusedScale = 1f,
                edge = false,
            ) {
                val on = tab == current
                Box(Modifier.fillMaxSize().background(if (on) Blocks.Cream else Blocks.Charcoal), contentAlignment = Alignment.Center) {
                    Text(tab.label.uppercase(), color = if (on) Blocks.Ember else Blocks.Cream, fontSize = 17.sp, fontWeight = FontWeight.ExtraBold, maxLines = 1)
                }
            }
        }
        FocusBox(onClick = onMenu, modifier = Modifier.weight(1f).fillMaxHeight(), shape = RoundedCornerShape(0.dp), focusedScale = 1f, edge = false) {
            Box(Modifier.fillMaxSize().background(if (menuOpen) Blocks.Cream else Blocks.Charcoal), contentAlignment = Alignment.Center) {
                Text("MENU", color = if (menuOpen) Blocks.Ember else Blocks.Cream, fontSize = 17.sp, fontWeight = FontWeight.ExtraBold, maxLines = 1)
            }
        }
        ClockPill(Modifier.width(110.dp).fillMaxHeight())
    }
}

@Composable
private fun MenuHeading(text: String) {
    Text(text, color = if (UiSettings.blocks) Blocks.Ice else Palette.TextMuted, fontSize = if (UiSettings.blocks) 12.sp else 10.sp, fontWeight = if (UiSettings.blocks) FontWeight.ExtraBold else null, letterSpacing = 1.2.sp, modifier = Modifier.padding(start = 8.dp, top = if (UiSettings.blocks) 6.dp else 12.dp, bottom = 2.dp))
}

@Composable
private fun MenuItem(
    label: String,
    selected: Boolean,
    icon: ImageVector?,
    modifier: Modifier,
    onClick: () -> Unit,
    onLongClick: (() -> Unit)? = null,
) {
    FocusBox(
        onClick = onClick,
        onLongClick = onLongClick,
        modifier = modifier.fillMaxWidth().height(if (UiSettings.blocks) 34.dp else 30.dp),
        shape = pillShape(),
        focusedScale = 1.02f,
        edge = false,
    ) { focused ->
        val blocks = UiSettings.blocks
        val ink = if (selected) (if (blocks) Blocks.Ember else Color.Black) else Palette.Text
        Box(
            Modifier.fillMaxSize()
                .background(
                    when {
                        blocks && selected -> Blocks.Cream
                        blocks -> Blocks.Charcoal
                        selected -> Color.White
                        focused -> Color.White.copy(alpha = 0.22f)
                        else -> Color.Transparent
                    },
                )
                .padding(horizontal = 12.dp),
            contentAlignment = Alignment.CenterStart,
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                if (icon != null) Icon(icon, null, tint = ink, modifier = Modifier.size(13.dp))
                Text(
                    label.caps(), color = ink, fontSize = if (UiSettings.blocks) 15.sp else 12.sp, maxLines = 1,
                    fontWeight = if (UiSettings.blocks) FontWeight.ExtraBold else if (selected || focused) FontWeight.SemiBold else FontWeight.Normal,
                )
            }
        }
    }
}

/** What the edit menu is working on: one entry of the menu and what can be done to it. */
private class EditTarget(
    val label: String,
    val canUnpin: Boolean,
    val canUp: () -> Boolean,
    val canDown: () -> Boolean,
    val up: () -> Unit,
    val down: () -> Unit,
    val unpin: () -> Unit,
)

/** Opens when you hold OK on a menu entry. Stays open while you move it so you can keep nudging it. */
@OptIn(ExperimentalComposeUiApi::class)
@Composable
private fun EditMenu(target: EditTarget, onClose: () -> Unit) {
    val first = remember { FocusRequester() }
    BackHandler { onClose() }
    LaunchedEffect(Unit) {
        delay(80)
        try { first.requestFocus() } catch (e: Exception) { /* not laid out yet */ }
    }
    val panel = RoundedCornerShape(UiSettings.corner.tile)
    Box(Modifier.fillMaxSize().background(Color(0x99000000)), contentAlignment = Alignment.Center) {
        Column(
            Modifier
                .width(250.dp)
                .clip(panel)
                .background(Palette.Panel)
                .border(1.dp, Palette.GlassEdge, panel)
                .focusProperties { exit = { FocusRequester.Cancel } }
                .focusGroup()
                .padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Text("EDIT MENU", color = Palette.TextMuted, fontSize = 9.sp, letterSpacing = 1.2.sp)
            Text(target.label, color = Palette.Text, fontSize = 15.sp, fontWeight = FontWeight.Bold, maxLines = 2)
            GlassButton("Move up", { if (target.canUp()) target.up() }, modifier = Modifier.fillMaxWidth().focusRequester(first), compact = true)
            GlassButton("Move down", { if (target.canDown()) target.down() }, modifier = Modifier.fillMaxWidth(), compact = true)
            if (target.canUnpin) {
                GlassButton("Unpin from menu", { target.unpin(); onClose() }, modifier = Modifier.fillMaxWidth(), compact = true)
            }
            GlassButton("Done", onClose, modifier = Modifier.fillMaxWidth(), primary = true, compact = true)
        }
    }
}
