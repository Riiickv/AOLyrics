package com.riiick.aolyrics.ui

import com.riiick.aolyrics.R
import androidx.compose.ui.res.stringResource
import com.riiick.aolyrics.BuildConfig
import android.graphics.SurfaceTexture
import android.media.MediaPlayer
import android.view.Surface
import android.view.TextureView
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.Matrix
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.graphics.shapes.Morph
import androidx.graphics.shapes.RoundedPolygon
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.riiick.aolyrics.core.Backdrop
import com.riiick.aolyrics.core.Player
import com.riiick.aolyrics.core.Store
import java.io.File

internal val shapes: Map<String, RoundedPolygon> by lazy {
    with(MaterialShapes) {
        linkedMapOf(
            "Circle" to Circle, "Square" to Square, "Slanted" to Slanted, "Arch" to Arch, "Pill" to Pill, "Oval" to Oval,
            "Cookie4Sided" to Cookie4Sided, "Cookie6Sided" to Cookie6Sided, "Cookie7Sided" to Cookie7Sided, "Cookie9Sided" to Cookie9Sided, "Cookie12Sided" to Cookie12Sided, "Flower" to Flower,
            "Clover4Leaf" to Clover4Leaf, "Clover8Leaf" to Clover8Leaf, "Puffy" to Puffy, "PuffyDiamond" to PuffyDiamond, "Sunny" to Sunny, "VerySunny" to VerySunny,
            "SoftBurst" to SoftBurst, "Burst" to Burst, "SoftBoom" to SoftBoom, "Boom" to Boom, "Pentagon" to Pentagon, "Gem" to Gem,
            "Diamond" to Diamond, "ClamShell" to ClamShell, "Triangle" to Triangle, "Fan" to Fan, "Arrow" to Arrow, "SemiCircle" to SemiCircle,
            "Ghostish" to Ghostish, "Bun" to Bun, "Heart" to Heart, "PixelCircle" to PixelCircle, "PixelTriangle" to PixelTriangle,
        )
    }
}

internal fun Morph.toPath(t: Float): Path = Path().also { p ->
    asCubics(t).forEachIndexed { i, c ->
        if (i == 0) p.moveTo(c.anchor0X, c.anchor0Y)
        p.cubicTo(c.control0X, c.control0Y, c.control1X, c.control1Y, c.anchor1X, c.anchor1Y)
    }
    p.close()
}

private class Cut(val morph: Morph, val t: Float, val turn: Float) : Shape {
    override fun createOutline(size: Size, layoutDirection: LayoutDirection, density: Density): Outline {
        val path: Path = morph.toPath(t)
        path.transform(Matrix().apply {
            translate(size.width / 2, size.height / 2)
            rotateZ(turn)
            scale(size.width, size.height)
            translate(-0.5f, -0.5f)
        })
        return Outline.Generic(path)
    }
}

@Composable
fun Cover(playing: Boolean, modifier: Modifier, onClick: () -> Unit) {
    val look by Store.look.collectAsStateWithLifecycle()
    val sheets = LocalSheets.current
    val grow by animateFloatAsState(if (playing) 1f else 0.9f, spring(0.6f, 120f), label = "grow")
    val pulse = LocalPulse.current
    var turn by remember { mutableFloatStateOf(0f) }
    LaunchedEffect(playing, look.spin) {
        if (!look.spin) { turn = 0f; return@LaunchedEffect }
        var last = pulse.floatValue
        if (playing) snapshotFlow { pulse.floatValue }.collect { turn = (turn + (it - last) * 12f) % 360f; last = it }
    }
    val goal = shapes[look.shape] ?: shapes.getValue("Cookie9Sided")
    var morph by remember { mutableStateOf(Morph(goal, goal)) }
    var was by remember { mutableStateOf(goal) }
    val t = remember { Animatable(1f) }
    LaunchedEffect(goal) {
        if (goal === was) return@LaunchedEffect
        morph = Morph(was, goal)
        was = goal
        t.snapTo(0f)
        t.animateTo(1f, spring(0.7f, 180f))
    }
    val hold = { sheets.show { CoverSheet() } }
    val hint = stringResource(R.string.cover_hint)
    Box(
        modifier.padding(horizontal = 60.dp).aspectRatio(1f).graphicsLayer { scaleX = grow; scaleY = grow }.press(0.96f, onHold = hold, onClick = onClick)
            .semantics { contentDescription = hint },
    ) {
        if (look.backdrop != Backdrop.COVER) Art(playing, Modifier.fillMaxSize().graphicsLayer { shape = Cut(morph, t.value.coerceIn(0f, 1f), turn); clip = true }, look.film)
    }
}

@Composable
private fun Art(playing: Boolean, modifier: Modifier, film: Boolean = true) {
    val cover by Player.cover.collectAsStateWithLifecycle()
    val reel by Player.film.collectAsStateWithLifecycle()
    val c = LocalColours.current
    Box(modifier) {
        Crossfade(cover, Modifier.fillMaxSize(), tween(700), label = "cover") { art ->
            if (art == null) Box(Modifier.fillMaxSize().background(Brush.linearGradient(listOf(c.accent, c.second))))
            else Image(remember(art) { art.asImageBitmap() }, null, Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
        }
        val now = reel
        if (film && now != null) key(now) { Reel(now, playing, Modifier.fillMaxSize()) }
    }
}

@Composable
private fun Reel(file: File, playing: Boolean, modifier: Modifier) {
    var ready by remember { mutableStateOf(false) }
    val seen by animateFloatAsState(if (ready) 1f else 0f, tween(600), label = "reel")
    val held = remember { arrayOfNulls<MediaPlayer>(1) }
    val run = remember { booleanArrayOf(playing) }
    val loaded = remember { booleanArrayOf(false) }
    LaunchedEffect(playing) { run[0] = playing; if (loaded[0]) held[0]?.let { runCatching { if (playing) it.start() else it.pause() } } }
    BoxWithConstraints(modifier.graphicsLayer { alpha = seen }.clipToBounds(), Alignment.Center) {
        val side = maxOf(maxWidth, maxHeight)
        AndroidView(
            { context ->
                TextureView(context).apply {
                    isOpaque = false
                    surfaceTextureListener = object : TextureView.SurfaceTextureListener {
                        override fun onSurfaceTextureAvailable(s: SurfaceTexture, w: Int, h: Int) {
                            runCatching {
                                held[0] = MediaPlayer().apply {
                                    setSurface(Surface(s))
                                    setDataSource(file.path)
                                    isLooping = true
                                    setVolume(0f, 0f)
                                    setOnPreparedListener { loaded[0] = true; it.start(); if (!run[0]) it.pause() }
                                    setOnInfoListener { _, what, _ -> if (what == MediaPlayer.MEDIA_INFO_VIDEO_RENDERING_START) ready = true; false }
                                    setOnErrorListener { _, _, _ -> ready = false; true }
                                    prepareAsync()
                                }
                            }
                        }
                        override fun onSurfaceTextureSizeChanged(s: SurfaceTexture, w: Int, h: Int) = Unit
                        override fun onSurfaceTextureDestroyed(s: SurfaceTexture): Boolean { loaded[0] = false; held[0]?.release(); held[0] = null; return true }
                        override fun onSurfaceTextureUpdated(s: SurfaceTexture) = Unit
                    }
                }
            },
            Modifier.requiredSize(side),
        )
    }
}

@Composable
fun BackdropLayer(shown: Boolean, playing: Boolean, kind: Backdrop? = null, moving: Boolean? = null) {
    val look by Store.look.collectAsStateWithLifecycle()
    val cover by Player.cover.collectAsStateWithLifecycle()
    val seen by animateFloatAsState(if (shown) 1f else 0f, tween(420), label = "backdrop")
    val c = LocalColours.current
    val backdrop = kind ?: look.backdrop
    if (backdrop == Backdrop.NONE || seen == 0f) return
    Box(Modifier.fillMaxSize().graphicsLayer { alpha = seen }) {
        Crossfade(cover, Modifier.fillMaxSize(), tween(900), label = "behind") { art ->
            if (art != null) {
                val small = remember(art) { runCatching { android.graphics.Bitmap.createScaledBitmap(art.copy(android.graphics.Bitmap.Config.ARGB_8888, false), 90, 90, true).asImageBitmap() }.getOrNull() }
                if (small != null) Image(small, null, Modifier.fillMaxSize().graphicsLayer { scaleX = 1.25f; scaleY = 1.25f }.blur(48.dp), contentScale = ContentScale.Crop)
            }
        }
        val tint = lerp(Color.Black, c.accent, 0.12f)
        if (backdrop == Backdrop.BLUR) Box(Modifier.fillMaxSize().background(Brush.verticalGradient(0f to Color.Black.copy(alpha = 0.35f), 0.45f to Color.Black.copy(alpha = 0.5f), 1f to Color.Black.copy(alpha = 0.82f))))
        else {
            Box(Modifier.fillMaxSize().background(Brush.verticalGradient(0f to Color.Black.copy(alpha = 0.3f), 0.5f to tint.copy(alpha = 0.8f), 1f to Color.Black.copy(alpha = 0.92f))))
            Art(
                playing,
                Modifier.fillMaxWidth().fillMaxHeight(0.6f).graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }.drawWithContent {
                    drawContent()
                    drawRect(Brush.verticalGradient(0f to Color.Black, 0.42f to Color.Black, 0.88f to Color.Transparent), blendMode = BlendMode.DstIn)
                },
                moving ?: look.film,
            )
            Box(Modifier.fillMaxWidth().fillMaxHeight(0.6f).background(Brush.verticalGradient(0f to Color.Black.copy(alpha = 0.3f), 0.42f to Color.Black.copy(alpha = 0.3f), 0.88f to Color.Transparent)))
            Box(Modifier.fillMaxWidth().height(110.dp).background(Brush.verticalGradient(listOf(Color.Black.copy(alpha = 0.45f), Color.Transparent))))
        }
    }
}

@Composable
fun CoverSheet() {
    val look by Store.look.collectAsStateWithLifecycle()
    val film by Player.film.collectAsStateWithLifecycle()
    val c = LocalColours.current
    Column(Modifier.heightIn(max = 640.dp).meltEdges(0.dp, 34.dp).verticalScroll(rememberScrollState()).padding(horizontal = 20.dp).padding(bottom = 30.dp), Arrangement.spacedBy(8.dp)) {
        Txt(stringResource(R.string.cover), Flex.text(26, 750, c.ink), Modifier.padding(start = 8.dp, bottom = 6.dp))
        Cap(stringResource(R.string.background))
        Chips(Backdrop.entries, look.backdrop, { stringResource(it.label) }) { b -> Store.set { it.copy(backdrop = b) } }
        if (!BuildConfig.LRCLIB_ONLY) Tile(stringResource(R.string.film), look.film, Modifier.fillMaxWidth(), if (look.film && film == null) stringResource(R.string.film_none) else "") { Store.set { it.copy(film = !it.film) } }
        if (look.backdrop != Backdrop.COVER) {
            Tile(stringResource(R.string.rotate), look.spin, Modifier.fillMaxWidth()) { Store.set { it.copy(spin = !it.spin) } }
            Cap(stringResource(R.string.shape))
            ShapeGrid(look.shape) { name -> Store.set { it.copy(shape = name) } }
        }
    }
}

@Composable
internal fun ShapeGrid(now: String, pick: (String) -> Unit) {
    val c = LocalColours.current
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        shapes.entries.chunked(6).forEach { row ->
            Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(6.dp)) {
                row.forEach { (name, shape) ->
                    val on = now == name
                    val t by animateFloatAsState(if (on) 1f else 0f, spring(0.6f, 420f), label = "shape")
                    val path = remember(name) { Morph(shape, shape).toPath(0f) }
                    Box(
                        Modifier.weight(1f).press(0.85f) { pick(name) }.aspectRatio(1f).semantics { contentDescription = name; selected = on },
                        contentAlignment = Alignment.Center,
                    ) {
                        Canvas(Modifier.fillMaxSize().padding(6.dp)) {
                            val side = size.minDimension * (0.82f + 0.18f * t)
                            val p = Path().apply { addPath(path); transform(Matrix().apply { translate((size.width - side) / 2, (size.height - side) / 2); scale(side, side) }) }
                            drawPath(p, lerp(Color(0xFF3A3A3A), c.accent, t.coerceIn(0f, 1f)))
                        }
                    }
                }
                repeat(6 - row.size) { Box(Modifier.weight(1f)) }
            }
        }
    }
}
