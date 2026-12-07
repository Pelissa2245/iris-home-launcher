package tv.calmglass.launcher

import android.content.Intent
import android.content.ComponentName
import android.annotation.SuppressLint
import android.graphics.BitmapFactory
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.os.Process
import android.provider.Settings
import android.app.AppOpsManager
import android.app.usage.UsageStatsManager
import android.net.Uri
import android.net.wifi.WifiManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.LocalActivity
import androidx.activity.compose.setContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.MutableTransitionState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.expandVertically
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.key.*
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInWindow
import androidx.compose.ui.window.Popup
import androidx.compose.ui.window.PopupPositionProvider
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.semantics
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import kotlinx.coroutines.delay
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.text.SimpleDateFormat
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId
import java.util.Date
import java.util.Locale
import java.util.concurrent.atomic.AtomicInteger
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

internal data class ThemePalette(
    val tint: Color,
    val highlight: Color,
    val glass: Color,
    val line: Color,
    val focusFill: Color,
    val iconPlate: Color,
    val text: Color,
    val muted: Color,
    val light: Boolean = false
)

internal fun tr(language: String, english: String, portuguese: String): String = if (language == "pt") portuguese else english

private enum class InterfaceMode(val id: String) {
    AUTO("auto"), LIGHT("light"), DARK("dark");
    companion object { fun from(id: String) = entries.firstOrNull { it.id == id } ?: AUTO }
}

private enum class VisualStyle(val id: String, val english: String, val portuguese: String) {
    GLASS("glass", "Glass", "Vidro"),
    SOLID("solid", "Solid", "Sólido"),
    LOW_PROFILE("low_profile", "Low Profile", "Discreto");
    companion object { fun from(id: String) = entries.firstOrNull { it.id == id } ?: GLASS }
}

private data class AccentChoice(val id: String, val english: String, val portuguese: String, val color: Color?)
private val accentChoices = listOf(
    AccentChoice("default", "Default blue", "Azul padrão", null),
    AccentChoice("blue", "Blue", "Azul", Color(0xFF4CA8E8)),
    AccentChoice("sky", "Sky", "Céu", Color(0xFF62C4F3)),
    AccentChoice("cyan", "Cyan", "Ciano", Color(0xFF21C6D9)),
    AccentChoice("teal", "Teal", "Verde-azulado", Color(0xFF20B6A7)),
    AccentChoice("mint", "Mint", "Menta", Color(0xFF45CDB5)),
    AccentChoice("green", "Green", "Verde", Color(0xFF4CAF50)),
    AccentChoice("lime", "Lime", "Lima", Color(0xFF9CCB38)),
    AccentChoice("yellow", "Yellow", "Amarelo", Color(0xFFE3C842)),
    AccentChoice("amber", "Amber", "Âmbar", Color(0xFFF0B85F)),
    AccentChoice("orange", "Orange", "Laranja", Color(0xFFF08A45)),
    AccentChoice("coral", "Coral", "Coral", Color(0xFFE97967)),
    AccentChoice("red", "Red", "Vermelho", Color(0xFFE65B63)),
    AccentChoice("rose", "Rose", "Rosa", Color(0xFFD978A7)),
    AccentChoice("pink", "Pink", "Pink", Color(0xFFEC6CCB)),
    AccentChoice("violet", "Violet", "Violeta", Color(0xFFAE91F5))
)

private fun paletteFor(styleId: String, isDaytime: Boolean, accent: Color): ThemePalette {
    val style = VisualStyle.from(styleId)
    val backgroundTint = if (isDaytime) Color(0x18FFFFFF) else Color(0x180B61A0)
    return when (style) {
        VisualStyle.GLASS -> ThemePalette(
            backgroundTint, accent,
            if (isDaytime) Color(0x75FFFFFF) else Color(0x2EFFFFFF),
            if (isDaytime) Color(0xA8FFFFFF) else Color(0x55FFFFFF),
            accent.copy(alpha = if (isDaytime) 0.23f else 0.30f),
            if (isDaytime) Color(0x66FFFFFF) else Color(0x26FFFFFF),
            if (isDaytime) Color(0xFF18263F) else Color(0xFFF6F8FF),
            if (isDaytime) Color(0xFF52627C) else Color(0xFFBBC8E5),
            light = isDaytime
        )
        VisualStyle.SOLID -> ThemePalette(
            backgroundTint, accent,
            if (isDaytime) Color(0xE8F3F6FC) else Color(0xD91B2940),
            if (isDaytime) Color(0xFFCCD7E7) else Color(0xFF42516A),
            accent.copy(alpha = if (isDaytime) 0.22f else 0.29f),
            if (isDaytime) Color(0xD8FFFFFF) else Color(0x703B4A62),
            if (isDaytime) Color(0xFF17243A) else Color(0xFFF6F8FF),
            if (isDaytime) Color(0xFF52627C) else Color(0xFFBBC8E5),
            light = isDaytime
        )
        VisualStyle.LOW_PROFILE -> ThemePalette(
            backgroundTint, accent,
            if (isDaytime) Color(0xFFF1F3F6) else Color(0xFF17202D),
            if (isDaytime) Color(0xFFCAD0D8) else Color(0xFF303A49),
            accent.copy(alpha = if (isDaytime) 0.16f else 0.24f),
            if (isDaytime) Color(0xFFF1F3F6) else Color(0xFF17202D),
            if (isDaytime) Color(0xFF1C2532) else Color(0xFFE6EAF0),
            if (isDaytime) Color(0xFF586270) else Color(0xFFAAB4C1),
            light = isDaytime
        )
    }
}

internal fun isLightForMode(modeId: String, localTime: LocalTime): Boolean = when (InterfaceMode.from(modeId)) {
    InterfaceMode.LIGHT -> true
    InterfaceMode.DARK -> false
    InterfaceMode.AUTO -> localTime.hour in 7..18
}

private fun displayLabel(app: TvApp, language: String): String =
    when (app.pkg) {
        IRIS_SETTINGS_PACKAGE -> tr(language, "Íris Home Settings", "Configurações do Íris Home")
        "com.android.tv.settings" -> tr(language, "Android TV Settings", "Configurações da TV")
        else -> app.label
    }
private const val MAX_FAVORITES = 5
private val wallpaperFileNames = (1..5).map { index -> "wallpaper-%02d.jpg".format(Locale.US, index) }
private const val IRIS_SETTINGS_PACKAGE = "tv.calmglass.launcher.settings"

private enum class WallpaperMode(val id: String) {
    STATIC("static"), DAILY_PHOTO("daily_photo"), FIXED_PHOTO("fixed_photo"), RIBBONS("ribbons"), STARS("stars");

    companion object {
        fun from(id: String) = entries.firstOrNull { it.id == id } ?: STATIC
    }
}

private data class RibbonColorChoice(val id: String, val english: String, val portuguese: String, val color: Color)
private val ribbonColorChoices = listOf(
    RibbonColorChoice("default", "Default", "Padrão", Color(0xFF4C9CCB)),
    RibbonColorChoice("ocean", "Ocean", "Oceano", Color(0xFF29A9DF)),
    RibbonColorChoice("violet", "Violet", "Violeta", Color(0xFF9A7AE6)),
    RibbonColorChoice("mint", "Mint", "Menta", Color(0xFF36B89B)),
    RibbonColorChoice("amber", "Amber", "Âmbar", Color(0xFFE4A847)),
    RibbonColorChoice("rose", "Rose", "Rosa", Color(0xFFD978A7))
)

private enum class DockSize(val id: String, val factor: Float) {
    SMALL("small", 0.82f), MEDIUM("medium", 1f), LARGE("large", 1.14f);
    companion object { fun from(id: String) = entries.firstOrNull { it.id == id } ?: MEDIUM }
}

private enum class LauncherSettingsCategory {
    APPEARANCE, BACKGROUND, FAVORITES, WIDGETS, APP_USAGE, MEDIA, ABOUT
}

internal fun wallpaperIndexFor(date: LocalDate, imageCount: Int = 10): Int =
    Math.floorMod(date.toEpochDay(), imageCount.toLong()).toInt()

internal fun migratedWallpaperModeId(id: String): String = if (id == "sun") WallpaperMode.STATIC.id else WallpaperMode.from(id).id

private object WallpaperBitmapCache {
    private val bitmaps = LinkedHashMap<String, android.graphics.Bitmap>(4, 0.75f, true)

    @Synchronized
    fun load(path: String, isDaytime: Boolean): android.graphics.Bitmap? {
        val cacheKey = "$path|${if (isDaytime) "day" else "night"}"
        bitmaps[cacheKey]?.let { return it }
        val source = runCatching { decodeSampledBitmap(path, 1360, 768) }.getOrNull() ?: return null
        val width = source.width
        val height = source.height
        val pixels = IntArray(width * height)
        source.getPixels(pixels, 0, width, 0, 0, width, height)
        val whiteScrim = isDaytime
        val baseAlpha = if (whiteScrim) 0.46f else 0.36f
        val inverseBase = 1f - baseAlpha
        for (y in 0 until height) {
            val position = y.toFloat() / (height - 1).coerceAtLeast(1)
            val gradientAlpha = if (position < 0.5f) {
                (if (whiteScrim) 0.30f else 0.18f) * (1f - position * 2f)
            } else {
                (if (whiteScrim) 0.34f else 0.22f) * ((position - 0.5f) * 2f)
            }
            val inverseGradient = 1f - gradientAlpha
            val baseWhite = if (whiteScrim) 255f * baseAlpha else 0f
            val gradientWhite = if (whiteScrim) 255f * gradientAlpha else 0f
            val rowStart = y * width
            for (x in 0 until width) {
                val index = rowStart + x
                val pixel = pixels[index]
                val red = (android.graphics.Color.red(pixel) * inverseBase * inverseGradient + baseWhite * inverseGradient + gradientWhite).toInt().coerceIn(0, 255)
                val green = (android.graphics.Color.green(pixel) * inverseBase * inverseGradient + baseWhite * inverseGradient + gradientWhite).toInt().coerceIn(0, 255)
                val blue = (android.graphics.Color.blue(pixel) * inverseBase * inverseGradient + baseWhite * inverseGradient + gradientWhite).toInt().coerceIn(0, 255)
                pixels[index] = android.graphics.Color.rgb(red, green, blue)
            }
        }
        val toned = android.graphics.Bitmap.createBitmap(width, height, android.graphics.Bitmap.Config.ARGB_8888)
        toned.setPixels(pixels, 0, width, 0, 0, width, height)
        source.recycle()
        val downsampled = android.graphics.Bitmap.createScaledBitmap(toned, (width / 3).coerceAtLeast(1), (height / 3).coerceAtLeast(1), true)
        val softened = android.graphics.Bitmap.createScaledBitmap(downsampled, width, height, true)
        downsampled.recycle()
        toned.recycle()
        bitmaps[cacheKey] = softened
        while (bitmaps.size > 2) bitmaps.remove(bitmaps.keys.first())
        return softened
    }
}

private object WallpaperThumbnailCache {
    private val bitmaps = LinkedHashMap<String, android.graphics.Bitmap>(12, 0.75f, true)

    @Synchronized
    fun load(path: String): android.graphics.Bitmap? {
        bitmaps[path]?.let { return it }
        val decoded = runCatching { decodeSampledBitmap(path, 256, 144) }.getOrNull()
        if (decoded != null) {
            bitmaps[path] = decoded
            while (bitmaps.size > 10) bitmaps.remove(bitmaps.keys.first())
        }
        return decoded
    }
}

private fun decodeSampledBitmap(path: String, targetWidth: Int, targetHeight: Int): android.graphics.Bitmap? {
    val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
    BitmapFactory.decodeFile(path, bounds)
    if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null
    var sample = 1
    val maxPixels = targetWidth.toLong() * targetHeight
    while ((bounds.outWidth.toLong() / (sample * 2)) * (bounds.outHeight.toLong() / (sample * 2)) > maxPixels) sample *= 2
    return BitmapFactory.decodeFile(path, BitmapFactory.Options().apply {
        inSampleSize = sample
        inPreferredConfig = android.graphics.Bitmap.Config.ARGB_8888
    })
}

@Composable
internal fun Modifier.registerDpadAction(action: () -> Unit, debugLabel: String = "focus target", longAction: (() -> Boolean)? = null): Modifier {
    val activity = LocalActivity.current as? MainActivity
    val currentAction = rememberUpdatedState(action)
    val owner = remember { Any() }
    return onFocusChanged {
        if (it.isFocused) {
            android.util.Log.i("IrisHomeFocus", "focused $debugLabel")
            activity?.setRemoteConfirmAction(owner, { currentAction.value(); true }, longAction)
        }
        else activity?.clearRemoteConfirmAction(owner)
    }
}

@Composable
private fun wallpaperPhase(isForeground: Boolean): androidx.compose.runtime.State<Float> {
    val phase = remember { mutableFloatStateOf(0f) }
    LaunchedEffect(isForeground) {
        if (!isForeground) return@LaunchedEffect
        var lastFrameNanos = 0L
        while (true) {
            withFrameNanos { frameNanos ->
                if (lastFrameNanos == 0L) {
                    lastFrameNanos = frameNanos
                } else if (frameNanos - lastFrameNanos >= 33_333_333L) {
                    val elapsed = (frameNanos - lastFrameNanos).coerceAtMost(100_000_000L)
                    phase.floatValue = (phase.floatValue + elapsed / 24_000_000_000f) % 1f
                    lastFrameNanos = frameNanos
                }
            }
        }
    }
    return phase
}

@Composable
private fun StaticBackdrop(isDaytime: Boolean, accent: Color, tint: Color) {
    Canvas(Modifier.fillMaxSize()) {
        val colors = if (isDaytime) {
            listOf(Color(0xFFE5EDF9), Color(0xFFF7F9FE), Color(0xFFD0DEF1))
        } else {
            listOf(Color(0xFF030817), Color(0xFF0A1530), Color(0xFF02050F))
        }
        drawRect(Brush.verticalGradient(colors, startY = 0f, endY = size.height))
        drawRect(tint)
        val left = Offset(size.width * 0.16f, size.height * 0.28f)
        val right = Offset(size.width * 0.92f, size.height * 0.70f)
        val radius = size.width * 0.54f
        drawCircle(Brush.radialGradient(listOf(accent.copy(alpha = if (isDaytime) 0.12f else 0.10f), Color.Transparent), left, radius), radius, left)
        drawCircle(Brush.radialGradient(listOf(Color(0xFF63BFE8).copy(alpha = 0.08f), Color.Transparent), right, radius), radius, right)
    }
}

@Composable
private fun RibbonBackdrop(isDaytime: Boolean, accent: Color, ribbonColor: Color, tint: Color, isForeground: Boolean) {
    StaticBackdrop(isDaytime, accent, tint)
    val phaseState = wallpaperPhase(isForeground)
    fun adjust(amount: Float) = Color(
        if (amount >= 0f) ribbonColor.red + (1f - ribbonColor.red) * amount else ribbonColor.red * (1f + amount),
        if (amount >= 0f) ribbonColor.green + (1f - ribbonColor.green) * amount else ribbonColor.green * (1f + amount),
        if (amount >= 0f) ribbonColor.blue + (1f - ribbonColor.blue) * amount else ribbonColor.blue * (1f + amount),
        ribbonColor.alpha
    )
    val colors = if (isDaytime) listOf(adjust(0.42f), adjust(0.25f), ribbonColor, adjust(-0.14f))
        else listOf(adjust(-0.12f), ribbonColor, adjust(0.22f), adjust(0.42f))
    val bases = floatArrayOf(0.24f, 0.38f, 0.52f, 0.66f)
    val speeds = floatArrayOf(1f, 2f, 3f, 2f)
    val widths = floatArrayOf(2.1f, 2.6f, 2.3f, 2.0f)
    val paths = remember { Array(bases.size) { Path() } }
    Canvas(Modifier.fillMaxSize()) {
        val w = size.width
        val h = size.height
        val phase = phaseState.value
        val angle = phase * 2f * PI.toFloat()
        val frequency = 2f * PI.toFloat() * 1.35f
        val cross = frequency * 2.1f
        val soft = frequency * 0.55f
        val strokeAlpha = if (isDaytime) 0.14f else 0.16f
        for (i in bases.indices) {
            val p = angle * speeds[i] + i * 1.13f
            fun yAt(t: Float): Float = h * (bases[i] +
                sin(t * frequency + p) * 0.066f +
                sin(t * cross - p * 2f + i * 0.47f) * 0.031f +
                sin(t * soft + p * 3f - i * 0.31f) * 0.013f)
            fun slopeAt(t: Float): Float = h * (
                cos(t * frequency + p) * frequency * 0.066f +
                cos(t * cross - p * 2f + i * 0.47f) * cross * 0.031f +
                cos(t * soft + p * 3f - i * 0.31f) * soft * 0.013f)
            val path = paths[i]
            path.reset()
            val segmentCount = 3
            for (segment in 0 until segmentCount) {
                val start = -0.09f + 1.18f * segment / segmentCount
                val end = -0.09f + 1.18f * (segment + 1) / segmentCount
                val x0 = start * w
                val x1 = end * w
                val y0 = yAt(start)
                val y1 = yAt(end)
                val dt = (end - start) / 3f
                if (segment == 0) path.moveTo(x0, y0)
                path.cubicTo(x0 + (x1 - x0) / 3f, y0 + slopeAt(start) * dt,
                    x1 - (x1 - x0) / 3f, y1 - slopeAt(end) * dt, x1, y1)
            }
            val widthPulse = 0.88f + 0.20f * (0.5f + 0.5f * sin(p))
            drawPath(path, colors[i].copy(alpha = strokeAlpha), style = Stroke(width = widths[i].dp.toPx() * widthPulse,
                cap = androidx.compose.ui.graphics.StrokeCap.Round))
        }
    }
}

private data class StarPoint(val x: Float, val y: Float, val radius: Float, val phase: Float, val speed: Float)

@Composable
private fun StarsBackdrop(isDaytime: Boolean, accent: Color, tint: Color, isForeground: Boolean) {
    val phaseState = wallpaperPhase(isForeground)
    val stars = remember {
        val random = Random(4721)
        List(44) { StarPoint(random.nextFloat(), random.nextFloat(), 0.8f + random.nextFloat() * 1.8f,
            random.nextFloat() * 2f * PI.toFloat(), 0.35f + random.nextFloat() * 0.85f) }
    }
    Canvas(Modifier.fillMaxSize()) {
        val phase = phaseState.value
        drawRect(if (isDaytime) Color.White else Color.Black)
        stars.forEach { star ->
            val pulse = (sin(phase * 2f * PI.toFloat() * star.speed + star.phase) + 1f) * 0.5f
            val alpha = 0.12f + pulse * 0.60f
            val center = Offset(star.x * size.width, star.y * size.height)
            val starColor = when {
                !isDaytime -> Color.White
                (star.x * 11f).toInt() % 3 == 0 -> Color(0xFF4D88C9)
                else -> Color(0xFF111827)
            }
            drawCircle(starColor.copy(alpha = alpha), star.radius.dp.toPx() * (0.7f + pulse * 0.45f), center)
        }
    }
}

@Composable
private fun DailyPhotoBackdrop(isDaytime: Boolean, accent: Color, tint: Color, index: Int, photoFiles: List<File>) {
    val file = photoFiles.getOrNull(index)
    val bitmap by produceState<android.graphics.Bitmap?>(initialValue = null, file?.absolutePath, isDaytime) {
        value = withContext(Dispatchers.IO) {
            if (file?.isFile == true) WallpaperBitmapCache.load(file.absolutePath, isDaytime) else null
        }
    }
    val image = remember(bitmap) { bitmap?.asImageBitmap() }
    if (image == null) {
        StaticBackdrop(isDaytime, accent, tint)
    } else {
        Image(image, contentDescription = null, modifier = Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
    }
}

@Composable
private fun WallpaperBackground(mode: WallpaperMode, isDaytime: Boolean, accent: Color, tint: Color,
    isForeground: Boolean, localDate: LocalDate, photoFiles: List<File>, fixedPhotoIndex: Int, ribbonColor: Color) {
    when (mode) {
        WallpaperMode.STATIC -> StaticBackdrop(isDaytime, accent, tint)
        WallpaperMode.DAILY_PHOTO -> if (photoFiles.isNotEmpty()) DailyPhotoBackdrop(isDaytime, accent, tint, wallpaperIndexFor(localDate, photoFiles.size), photoFiles) else StaticBackdrop(isDaytime, accent, tint)
        WallpaperMode.FIXED_PHOTO -> if (photoFiles.isNotEmpty()) DailyPhotoBackdrop(isDaytime, accent, tint, fixedPhotoIndex.coerceIn(0, photoFiles.lastIndex), photoFiles) else StaticBackdrop(isDaytime, accent, tint)
        WallpaperMode.RIBBONS -> RibbonBackdrop(isDaytime, accent, ribbonColor, tint, isForeground)
        WallpaperMode.STARS -> StarsBackdrop(isDaytime, accent, tint, isForeground)
    }
}

data class TvApp(
    val label: String,
    val pkg: String,
    val icon: android.graphics.drawable.Drawable,
    val launchIntent: Intent,
    val iconImage: androidx.compose.ui.graphics.ImageBitmap? = null
)

private fun hasUsageAccess(context: android.content.Context): Boolean = runCatching {
    val appOps = context.getSystemService(android.content.Context.APP_OPS_SERVICE) as AppOpsManager
    appOps.checkOpNoThrow(AppOpsManager.OPSTR_GET_USAGE_STATS, Process.myUid(), context.packageName) == AppOpsManager.MODE_ALLOWED
}.getOrDefault(false)

private fun loadWallpaperFiles(context: android.content.Context, directory: File): List<File> {
    directory.mkdirs()
    wallpaperFileNames.forEach { name ->
        val destination = File(directory, name)
        if (!destination.isFile) runCatching {
            context.assets.open("wallpapers/$name").use { input -> destination.outputStream().use(input::copyTo) }
        }
    }
    val defaults = wallpaperFileNames.map { File(directory, it) }.filter(File::isFile)
    val imported = File(directory, "imported").listFiles().orEmpty()
        .filter { it.isFile && it.extension.lowercase(Locale.US) in setOf("jpg", "jpeg", "png", "webp") }
        .sortedBy { it.name.lowercase(Locale.US) }
    return defaults + imported
}

private fun importWallpaperFolder(context: android.content.Context, treeUri: Uri, directory: File): Int = runCatching {
    val root = androidx.documentfile.provider.DocumentFile.fromTreeUri(context, treeUri) ?: return@runCatching 0
    val destination = File(directory, "imported").apply { mkdirs() }
    var copied = 0
    var nextIndex = destination.listFiles().orEmpty().count { it.isFile }
    fun copyImages(folder: androidx.documentfile.provider.DocumentFile, depth: Int) {
        if (depth < 0 || nextIndex >= 100) return
        folder.listFiles().sortedBy { it.name?.lowercase(Locale.US).orEmpty() }.forEach { item ->
            if (nextIndex >= 100) return@forEach
            if (item.isDirectory) {
                copyImages(item, depth - 1)
            } else if (item.isFile && item.type?.startsWith("image/") == true) {
                val extension = when (item.type?.lowercase(Locale.US)) {
                    "image/png" -> "png"
                    "image/webp" -> "webp"
                    else -> "jpg"
                }
                val safeName = item.name.orEmpty().substringBeforeLast('.', "photo")
                    .replace(Regex("[^A-Za-z0-9_-]"), "_").take(48).ifBlank { "photo" }
                val output = File(destination, "%03d_%s.%s".format(Locale.US, nextIndex + 1, safeName, extension))
                runCatching {
                    context.contentResolver.openInputStream(item.uri)?.use { input -> output.outputStream().use(input::copyTo) }
                        ?: return@runCatching
                    copied++
                    nextIndex++
                }
            }
        }
    }
    copyImages(root, 3)
    copied
}.getOrDefault(0)

private fun systemRecentPackages(context: android.content.Context, installed: List<TvApp>, limit: Int = 5): List<String> {
    if (!hasUsageAccess(context)) return emptyList()
    val installedPackages = installed.mapTo(HashSet()) { it.pkg }
    val start = System.currentTimeMillis() - 30L * 24 * 60 * 60 * 1000
    return runCatching {
        val manager = context.getSystemService(android.content.Context.USAGE_STATS_SERVICE) as UsageStatsManager
        manager.queryUsageStats(UsageStatsManager.INTERVAL_DAILY, start, System.currentTimeMillis())
            .asSequence()
            .filter { it.packageName in installedPackages && it.lastTimeUsed > 0L }
            .groupBy { it.packageName }
            .mapValues { (_, samples) -> samples.maxOf { it.lastTimeUsed } }
            .entries.sortedByDescending { it.value }
            .map { it.key }
            .distinct()
            .take(limit)
    }.getOrDefault(emptyList())
}

class MainActivity : ComponentActivity() {
    private var keepWifiLock: WifiManager.WifiLock? = null
    var remoteConfirmAction: (() -> Boolean)? = null
    var remoteLongConfirmAction: (() -> Boolean)? = null
    var remoteHomeAction: (() -> Boolean)? = null
    private var remoteConfirmOwner: Any? = null
    private var remoteConfirmDown = false
    private var remoteConfirmLongTriggered = false
    private val mainHandler = Handler(Looper.getMainLooper())
    private val longConfirmRunnable = Runnable {
        if (remoteConfirmDown) remoteConfirmLongTriggered = remoteLongConfirmAction?.invoke() == true
    }
    private var homeHandledForKey = false
    private val inputProbeSequence = AtomicInteger()
    private var inputProbeEnabled = false

    private fun setLatencyProbeEnabled(enabled: Boolean) {
        inputProbeEnabled = enabled
        if (!enabled) inputProbeSequence.set(0)
        android.util.Log.i("IrisInputLatency", "key timestamp probe ${if (enabled) "enabled" else "disabled"}")
    }

    fun setRemoteConfirmAction(owner: Any, action: () -> Boolean, longAction: (() -> Boolean)? = null) {
        remoteConfirmOwner = owner
        remoteConfirmAction = action
        remoteLongConfirmAction = longAction
    }

    fun clearRemoteConfirmAction(owner: Any) {
        if (remoteConfirmOwner === owner) {
            remoteConfirmOwner = null
            remoteConfirmAction = null
            remoteLongConfirmAction = null
            if (!remoteConfirmLongTriggered) {
                mainHandler.removeCallbacks(longConfirmRunnable)
                remoteConfirmDown = false
            }
        }
    }

    fun clearRemoteConfirmAction() {
        remoteConfirmOwner = null
        remoteConfirmAction = null
        remoteLongConfirmAction = null
        if (!remoteConfirmLongTriggered) {
            mainHandler.removeCallbacks(longConfirmRunnable)
            remoteConfirmDown = false
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.addFlags(android.view.WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        window.decorView.systemUiVisibility = 5894 or 1024 or 512
        setLatencyProbeEnabled(intent.getBooleanExtra("iris_latency_probe", false))
        setContent { MaterialTheme { LauncherScreen() } }
    }

    @Suppress("DEPRECATION")
    override fun onStart() {
        super.onStart()
        runCatching {
            val wifi = applicationContext.getSystemService(WIFI_SERVICE) as? WifiManager
            if (wifi != null) {
                val lock = keepWifiLock ?: wifi.createWifiLock(WifiManager.WIFI_MODE_FULL, "$packageName:keepWifiActive")
                    .apply { setReferenceCounted(false) }
                    .also { keepWifiLock = it }
                if (!lock.isHeld) lock.acquire()
            }
        }.onFailure { android.util.Log.w("IrisKeepAwake", "Could not hold Wi-Fi active", it) }
    }

    override fun onStop() {
        runCatching { keepWifiLock?.takeIf { it.isHeld }?.release() }
            .onFailure { android.util.Log.w("IrisKeepAwake", "Could not release Wi-Fi lock", it) }
        super.onStop()
    }

    override fun onDestroy() {
        runCatching { keepWifiLock?.takeIf { it.isHeld }?.release() }
        keepWifiLock = null
        super.onDestroy()
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        setLatencyProbeEnabled(intent.getBooleanExtra("iris_latency_probe", false))
        if (intent.action == Intent.ACTION_MAIN && intent.categories?.contains(Intent.CATEGORY_HOME) == true) {
            remoteHomeAction?.invoke()
        }
    }

    @SuppressLint("RestrictedApi")
    override fun dispatchKeyEvent(event: android.view.KeyEvent): Boolean {
        if (inputProbeEnabled && event.action == android.view.KeyEvent.ACTION_DOWN &&
            event.keyCode in setOf(
                android.view.KeyEvent.KEYCODE_DPAD_UP,
                android.view.KeyEvent.KEYCODE_DPAD_DOWN,
                android.view.KeyEvent.KEYCODE_DPAD_LEFT,
                android.view.KeyEvent.KEYCODE_DPAD_RIGHT,
                android.view.KeyEvent.KEYCODE_DPAD_CENTER,
                android.view.KeyEvent.KEYCODE_ENTER,
                android.view.KeyEvent.KEYCODE_HOME
            )) {
            android.util.Log.i("IrisInputLatency", "sequence=${inputProbeSequence.incrementAndGet()} key=${android.view.KeyEvent.keyCodeToString(event.keyCode)} receivedNs=${System.nanoTime()} repeat=${event.repeatCount}")
        }
        if (event.keyCode == android.view.KeyEvent.KEYCODE_HOME) {
            if (event.action == android.view.KeyEvent.ACTION_DOWN) {
                homeHandledForKey = remoteHomeAction?.invoke() == true
                if (homeHandledForKey) return true
            } else if (event.action == android.view.KeyEvent.ACTION_UP && homeHandledForKey) {
                homeHandledForKey = false
                return true
            }
        }
        val isConfirm = event.keyCode == android.view.KeyEvent.KEYCODE_DPAD_CENTER ||
            event.keyCode == android.view.KeyEvent.KEYCODE_ENTER ||
            event.keyCode == android.view.KeyEvent.KEYCODE_NUMPAD_ENTER
        if (isConfirm && event.action == android.view.KeyEvent.ACTION_UP && remoteConfirmLongTriggered) {
            mainHandler.removeCallbacks(longConfirmRunnable)
            remoteConfirmDown = false
            remoteConfirmLongTriggered = false
            return true
        }
        if (isConfirm && remoteConfirmAction != null) {
            if (event.action == android.view.KeyEvent.ACTION_DOWN) {
                if (!remoteConfirmDown) {
                    remoteConfirmDown = true
                    remoteConfirmLongTriggered = false
                    if (remoteLongConfirmAction != null) mainHandler.postDelayed(longConfirmRunnable, 520L)
                }
                return true
            }
            if (event.action == android.view.KeyEvent.ACTION_UP) {
                mainHandler.removeCallbacks(longConfirmRunnable)
                val wasLongPress = remoteConfirmLongTriggered
                remoteConfirmDown = false
                remoteConfirmLongTriggered = false
                if (wasLongPress) return true
                return remoteConfirmAction?.invoke() == true
            }
        }
        return super.dispatchKeyEvent(event)
    }
}

@Composable
private fun LauncherScreen() {
    val context = LocalContext.current
    val prefs = remember { context.getSharedPreferences("launcher", 0) }
    val scope = rememberCoroutineScope()
    val lifecycleOwner = LocalLifecycleOwner.current
    var apps by remember { mutableStateOf(emptyList<TvApp>()) }
    var favorites by remember { mutableStateOf(prefs.getString("favorites", "").orEmpty().split('|').filter(String::isNotBlank).take(MAX_FAVORITES)) }
    var hidden by remember { mutableStateOf(prefs.getString("hidden", "").orEmpty().split('|').filter(String::isNotBlank).toSet()) }
    var language by remember { mutableStateOf(prefs.getString("language", "en") ?: "en") }
    var interfaceModeId by remember { mutableStateOf(prefs.getString("interface_mode", InterfaceMode.AUTO.id) ?: InterfaceMode.AUTO.id) }
    var visualStyleId by remember { mutableStateOf(prefs.getString("visual_style", VisualStyle.GLASS.id) ?: VisualStyle.GLASS.id) }
    var accentColorId by remember { mutableStateOf(prefs.getString("accent_color", "default") ?: "default") }
    var wallpaperModeId by remember { mutableStateOf(migratedWallpaperModeId(prefs.getString("wallpaper_mode", WallpaperMode.STATIC.id) ?: WallpaperMode.STATIC.id)) }
    var ribbonColorId by remember { mutableStateOf(prefs.getString("ribbon_color", "default") ?: "default") }
    var dockSizeId by remember { mutableStateOf(prefs.getString("dock_size", DockSize.MEDIUM.id) ?: DockSize.MEDIUM.id) }
    var fixedPhotoIndex by remember { mutableIntStateOf(prefs.getInt("fixed_photo_index", 0)) }
    var photoFiles by remember { mutableStateOf(emptyList<File>()) }
    var resourceWidgets by remember { mutableStateOf(prefs.getString("home_widgets", "").orEmpty().split('|').mapNotNull(ResourceWidgetType::fromId).distinct()) }
    var mediaWidgetEnabled by remember { mutableStateOf(prefs.getBoolean("media_widget_enabled", true)) }
    var recentPackages by remember { mutableStateOf(prefs.getString("recent_packages", "").orEmpty().split('|').filter(String::isNotBlank)) }
    var appsLevel by remember { mutableStateOf(false) }
    var launcherSettings by remember { mutableStateOf(false) }
    var settingsCategory by remember { mutableStateOf<LauncherSettingsCategory?>(null) }
    var settingsReturnToApps by remember { mutableStateOf(true) }
    var photoPickerOpen by remember { mutableStateOf(false) }
    var quickActionsOpen by remember { mutableStateOf(false) }
    val quickActionsFocusRequester = remember { FocusRequester() }
    var actionMenuPackage by remember { mutableStateOf<String?>(null) }
    var query by remember { mutableStateOf("") }
    var catalogRefreshRevision by remember { mutableIntStateOf(0) }
    var initialFavoriteFocusPlaced by remember { mutableStateOf(false) }
    var homeFocusTarget by remember { mutableStateOf(prefs.getString("home_focus", "").orEmpty()) }
    var clock by remember { mutableStateOf("") }
    var localDate by remember { mutableStateOf(LocalDate.now(ZoneId.systemDefault())) }
    var localTime by remember { mutableStateOf(LocalTime.now(ZoneId.systemDefault())) }
    var isForeground by remember { mutableStateOf(true) }
    val wallpaperDirectory = remember(context) { File(context.filesDir, "wallpapers") }
    val wallpaperMode = WallpaperMode.from(wallpaperModeId)
    val ribbonColor = ribbonColorChoices.firstOrNull { it.id == ribbonColorId }?.color ?: ribbonColorChoices.first().color
    val dockSize = DockSize.from(dockSizeId)
    val selectedAccent = accentChoices.firstOrNull { it.id == accentColorId }?.color ?: Color(0xFF4CA8E8)
    val isDaytime = isLightForMode(interfaceModeId, localTime)
    val palette = paletteFor(visualStyleId, isDaytime, selectedAccent)

    val photoFolderPicker = androidx.activity.compose.rememberLauncherForActivityResult(
        androidx.activity.result.contract.ActivityResultContracts.OpenDocumentTree()
    ) { uri ->
        if (uri != null) scope.launch {
            val copied = withContext(Dispatchers.IO) { importWallpaperFolder(context, uri, wallpaperDirectory) }
            photoFiles = withContext(Dispatchers.IO) { loadWallpaperFiles(context, wallpaperDirectory) }
            if (photoFiles.isNotEmpty()) fixedPhotoIndex = fixedPhotoIndex.coerceIn(0, photoFiles.lastIndex)
            if (copied > 0) android.widget.Toast.makeText(context,
                tr(language, "$copied photos added", "$copied fotos adicionadas"), android.widget.Toast.LENGTH_SHORT).show()
        }
    }

    val homeFocusRequesters = remember(apps) { apps.associate { it.pkg to FocusRequester() } }
    val irisSettingsApp = remember(context, language) {
        val icon = context.getDrawable(R.drawable.ic_iris_mark)
            ?: context.getDrawable(android.R.drawable.ic_menu_manage)
            ?: android.graphics.drawable.ColorDrawable(android.graphics.Color.GRAY)
        TvApp(
            label = tr(language, "Íris Home Settings", "Configurações do Íris Home"),
            pkg = IRIS_SETTINGS_PACKAGE,
            icon = icon,
            launchIntent = Intent(Intent.ACTION_MAIN)
        ).copy(iconImage = runCatching { icon.toBitmapImage() }.getOrNull())
    }
    val gridApps = remember(apps, hidden, irisSettingsApp, language) {
        listOf(irisSettingsApp) + apps.asSequence()
            .filterNot { it.pkg == "tv.calmglass.launcher" || it.pkg == IRIS_SETTINGS_PACKAGE || it.pkg in hidden }
            .sortedBy { displayLabel(it, language).lowercase(Locale.ROOT) }
            .toList()
    }

    LaunchedEffect(Unit) {
        while (true) {
            clock = SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date())
            val zone = ZoneId.systemDefault()
            localTime = LocalTime.now(zone)
            localDate = LocalDate.now(zone)
            delay(15_000)
        }
    }
    LaunchedEffect(wallpaperDirectory) {
        photoFiles = withContext(Dispatchers.IO) { loadWallpaperFiles(context, wallpaperDirectory) }
        fixedPhotoIndex = fixedPhotoIndex.coerceIn(0, (photoFiles.lastIndex).coerceAtLeast(0))
    }
    LaunchedEffect(catalogRefreshRevision) {
        val catalog = withContext(Dispatchers.IO) {
            val pm = context.packageManager
            val launcherQueries = listOf(
                Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER) to Intent.CATEGORY_LAUNCHER,
                Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LEANBACK_LAUNCHER) to Intent.CATEGORY_LEANBACK_LAUNCHER
            )
            val launcherResults = pm.queryIntentActivities(launcherQueries[0].first, 0)
            val leanbackResults = pm.queryIntentActivities(launcherQueries[1].first, 0)
            val leanbackByPackage = leanbackResults.groupByNotNull { it.activityInfo?.packageName }
            val launcherByPackage = launcherResults.groupByNotNull { it.activityInfo?.packageName }
            val found = (leanbackByPackage.keys + launcherByPackage.keys).distinct().mapNotNull { packageName ->
                val (resolveInfo, category) = leanbackByPackage[packageName]?.firstOrNull()?.let { it to Intent.CATEGORY_LEANBACK_LAUNCHER }
                    ?: launcherByPackage[packageName]?.firstOrNull()?.let { it to Intent.CATEGORY_LAUNCHER }
                    ?: return@mapNotNull null
                val activity = resolveInfo.activityInfo ?: return@mapNotNull null
                val launchIntent = Intent(Intent.ACTION_MAIN).addCategory(category)
                    .setComponent(ComponentName(activity.packageName, activity.name))
                TvApp(resolveInfo.loadLabel(pm).toString(), activity.packageName, resolveInfo.loadIcon(pm), launchIntent)
            }.toMutableList()
            val tvSettings = found.firstOrNull { it.pkg == "com.android.tv.settings" }
            found.removeAll { it.pkg == "com.android.tv.settings" }
            val settingsIcon = context.getDrawable(android.R.drawable.ic_menu_manage)
                ?: android.graphics.drawable.ColorDrawable(android.graphics.Color.GRAY)
            found += tvSettings?.copy(label = "Android TV Settings", launchIntent = Intent(Settings.ACTION_SETTINGS))
                ?: TvApp("Android TV Settings", "com.android.tv.settings", settingsIcon, Intent(Settings.ACTION_SETTINGS))
            found.map { app -> app.copy(iconImage = runCatching { app.icon.toBitmapImage() }.getOrNull()) }
                .sortedBy { it.label.lowercase(Locale.ROOT) }
        }
        apps = catalog
        if ("org.smarttube.stable" in favorites && catalog.any { it.pkg == "org.smarttube.beta" }) {
            favorites = favorites.map { if (it == "org.smarttube.stable") "org.smarttube.beta" else it }.distinct().take(MAX_FAVORITES)
        }
        favorites = favorites.filter { pkg -> catalog.any { it.pkg == pkg } }.take(MAX_FAVORITES)
        if (favorites.isEmpty()) favorites = listOf("com.google.android.youtube.tv", "org.smarttube.beta", "org.smarttube.stable")
            .filter { pkg -> catalog.any { it.pkg == pkg } }.take(MAX_FAVORITES)
        prefs.edit().putString("favorites", favorites.joinToString("|")).apply()
    }
    LaunchedEffect(appsLevel, catalogRefreshRevision, apps) {
        if (appsLevel) {
            recentPackages = withContext(Dispatchers.IO) {
                val systemRecent = systemRecentPackages(context, apps)
                val localRecent = prefs.getString("recent_packages", "").orEmpty().split('|').filter(String::isNotBlank)
                (systemRecent + localRecent).distinct().filter { pkg -> apps.any { it.pkg == pkg } }.take(5)
            }
        }
    }
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_START) {
                isForeground = true
                val zone = ZoneId.systemDefault()
                localTime = LocalTime.now(zone)
                localDate = LocalDate.now(zone)
            } else if (event == Lifecycle.Event.ON_STOP) isForeground = false
            else if (event == Lifecycle.Event.ON_RESUME) catalogRefreshRevision++
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }
    LaunchedEffect(appsLevel, launcherSettings, favorites, homeFocusTarget) {
        if (!appsLevel && !launcherSettings && favorites.isNotEmpty()) {
            withFrameNanos { }
            val target = homeFocusTarget.takeIf { it in favorites } ?: favorites.first()
            runCatching { homeFocusRequesters[target]?.requestFocus() }
            homeFocusTarget = target
            initialFavoriteFocusPlaced = true
        }
    }

    fun saveFavorites(next: List<String>) {
        favorites = next.take(MAX_FAVORITES)
        prefs.edit().putString("favorites", favorites.joinToString("|")).apply()
    }

    fun goHome(): Boolean {
        var handled = false
        if (actionMenuPackage != null) { actionMenuPackage = null; handled = true }
        if (quickActionsOpen) { quickActionsOpen = false; handled = true }
        if (photoPickerOpen) { photoPickerOpen = false; handled = true }
        if (launcherSettings) {
            launcherSettings = false
            settingsCategory = null
            appsLevel = false
            handled = true
        } else if (appsLevel) {
            appsLevel = false
            query = ""
            handled = true
        }
        if (handled) (context as? MainActivity)?.clearRemoteConfirmAction()
        return handled
    }
    val currentHomeAction = rememberUpdatedState<() -> Boolean> { goHome() }
    DisposableEffect(context) {
        val activity = context as? MainActivity
        activity?.remoteHomeAction = { currentHomeAction.value() }
        onDispose { activity?.remoteHomeAction = null }
    }

    BackHandler(enabled = actionMenuPackage != null || photoPickerOpen || launcherSettings || appsLevel) {
        when {
            photoPickerOpen -> photoPickerOpen = false
            actionMenuPackage != null -> actionMenuPackage = null
            launcherSettings && settingsCategory != null -> settingsCategory = null
            launcherSettings -> { launcherSettings = false; appsLevel = settingsReturnToApps; settingsCategory = null }
            appsLevel -> { appsLevel = false; query = "" }
        }
    }

    Box(
        Modifier.fillMaxSize().background(if (palette.light) Color(0xFFCAD9F2) else Color(0xFF08142F))
            .onPreviewKeyEvent { event ->
                if (event.type == KeyEventType.KeyDown && event.key == Key.DirectionUp && !appsLevel && !launcherSettings && !quickActionsOpen) {
                    runCatching { quickActionsFocusRequester.requestFocus() }
                    true
                } else if (event.type == KeyEventType.KeyDown && event.nativeKeyEvent.keyCode in setOf(android.view.KeyEvent.KEYCODE_MOVE_HOME, android.view.KeyEvent.KEYCODE_HOME)) {
                    goHome(); true
                } else if (event.type == KeyEventType.KeyUp && event.key == Key.Escape &&
                    (appsLevel || launcherSettings || actionMenuPackage != null || photoPickerOpen || quickActionsOpen)) {
                    goHome(); true
                } else if (event.type == KeyEventType.KeyDown && event.key == Key.DirectionDown && !appsLevel && !launcherSettings) {
                    appsLevel = true
                    query = ""
                    true
                } else if (event.type == KeyEventType.KeyUp && event.key == Key.Back && appsLevel) {
                    appsLevel = false
                    query = ""
                    true
                } else false
            }
    ) {
        val wallpaperAccent = palette.highlight
        WallpaperBackground(wallpaperMode, isDaytime, wallpaperAccent, palette.tint,
            isForeground, localDate, photoFiles, fixedPhotoIndex, ribbonColor)

        AnimatedVisibility(
            visible = !appsLevel && !launcherSettings,
            modifier = Modifier.fillMaxSize(),
            enter = fadeIn(tween(100)), exit = fadeOut(tween(80))
        ) {
            Box(Modifier.fillMaxSize().focusProperties { canFocus = !appsLevel && !launcherSettings }) {
                Column(Modifier.align(Alignment.Center).offset(y = (-155).dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    val locale = if (language == "pt") Locale("pt", "BR") else Locale.US
                    val datePattern = if (language == "pt") "EEEE, d 'de' MMMM" else "EEEE, MMMM d"
                    Text(clock, style = TextStyle(color = palette.text, fontSize = 86.sp, fontWeight = FontWeight.Medium,
                        letterSpacing = (-2).sp, fontFeatureSettings = "tnum"))
                    Spacer(Modifier.height(2.dp))
                    Text(SimpleDateFormat(datePattern, locale).format(Date()).replaceFirstChar { it.uppercase(locale) }, color = palette.muted, fontSize = 21.sp)
                }
                HomeMediaPlayer(
                    enabled = mediaWidgetEnabled,
                    language = language,
                    palette = palette,
                    onOpenAccessSettings = { runCatching { context.startActivity(Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS)) } }
                )
                Column(Modifier.align(Alignment.BottomCenter).fillMaxWidth(0.94f).padding(bottom = 23.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    if (resourceWidgets.isNotEmpty()) {
                        HomeResourceWidgets(resourceWidgets, language,
                            surface = palette.glass, line = palette.line, text = palette.text, muted = palette.muted, highlight = palette.highlight)
                        Spacer(Modifier.height(10.dp))
                    }
                    Row(
                        Modifier.fillMaxWidth().height((174.dp * dockSize.factor).coerceAtLeast(142.dp))
                            .clip(RoundedCornerShape(30.dp)).background(palette.glass)
                            .border(1.dp, palette.line.copy(alpha = 0.85f), RoundedCornerShape(30.dp)).padding(horizontal = 12.dp, vertical = 12.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically
                    ) {
                        val favoriteApps = favorites.mapNotNull { pkg -> apps.firstOrNull { it.pkg == pkg } }.take(MAX_FAVORITES)
                        favoriteApps.forEach { app ->
                            HomeFavoriteCard(
                                app = app,
                                modifier = Modifier.weight(1f).fillMaxHeight(),
                                dockScale = dockSize.factor,
                                requestFocus = false,
                                focusRequester = homeFocusRequesters[app.pkg] ?: remember { FocusRequester() },
                                language = language,
                                palette = palette,
                                onFocus = { hasFocus -> if (hasFocus) {
                                    homeFocusTarget = app.pkg
                                    prefs.edit().putString("home_focus", app.pkg).apply()
                                    initialFavoriteFocusPlaced = true
                                } },
                                onClick = { launch(context, app) }
                            )
                        }
                        if (favoriteApps.isEmpty()) Text(tr(language, "No favorites pinned", "Nenhum favorito fixado"), color = palette.muted, fontSize = 20.sp)
                    }
                    Spacer(Modifier.height(10.dp))
                    Text(tr(language, "↓  Browse apps", "↓  Ver apps"), color = palette.muted.copy(alpha = 0.9f), fontSize = 16.sp,
                        modifier = Modifier.clip(RoundedCornerShape(12.dp)).clickable { appsLevel = true }.padding(horizontal = 18.dp, vertical = 4.dp))
                }
                HomeQuickActionsButton(
                    open = quickActionsOpen,
                    clock = clock,
                    language = language,
                    palette = palette,
                    focusRequester = quickActionsFocusRequester,
                    onToggle = { quickActionsOpen = !quickActionsOpen },
                    onClose = { quickActionsOpen = false },
                    onAskPermissions = { catalogRefreshRevision++ }
                )
            }
        }

        AnimatedVisibility(
            visible = appsLevel && !launcherSettings,
            modifier = Modifier.fillMaxSize(),
            enter = fadeIn(tween(130)) + slideInVertically(initialOffsetY = { it / 18 }, animationSpec = tween(150)),
            exit = fadeOut(tween(90)) + slideOutVertically(targetOffsetY = { it / 22 }, animationSpec = tween(110))
        ) {
            HomeAppsGrid(
                apps = gridApps,
                recentPackages = recentPackages,
                favorites = favorites,
                hidden = hidden,
                query = query,
                onQueryChange = { query = it },
                language = language,
                palette = palette,
                actionMenuPackage = actionMenuPackage,
                onOpenMenu = { actionMenuPackage = it.pkg },
                onCloseMenu = { actionMenuPackage = null },
                onOpen = { app ->
                    if (app.pkg == IRIS_SETTINGS_PACKAGE) {
                        actionMenuPackage = null
                        launcherSettings = true
                        settingsCategory = null
                        settingsReturnToApps = true
                    } else launch(context, app)
                },
                onFavorite = { app ->
                    if (app.pkg !in favorites && favorites.size >= MAX_FAVORITES) {
                        android.widget.Toast.makeText(context, tr(language, "Favorites dock is full (5 apps)", "A dock de favoritos está cheia (5 apps)"), android.widget.Toast.LENGTH_SHORT).show()
                    } else saveFavorites(if (app.pkg in favorites) favorites - app.pkg else favorites + app.pkg)
                    actionMenuPackage = null
                },
                onHide = { app ->
                    hidden = hidden + app.pkg
                    prefs.edit().putString("hidden", hidden.joinToString("|")).apply()
                    actionMenuPackage = null
                },
                onUninstall = { app -> requestUninstall(context, app, language); actionMenuPackage = null },
                onMoveFavorite = { app, direction ->
                    val current = favorites.indexOf(app.pkg)
                    val target = (current + direction).coerceIn(0, favorites.lastIndex)
                    if (current >= 0 && target != current) {
                        val reordered = favorites.toMutableList().apply { add(target, removeAt(current)) }
                        saveFavorites(reordered)
                    }
                    actionMenuPackage = null
                },
                onBackHome = { appsLevel = false; query = "" }
            )
        }

        if (launcherSettings) {
            LauncherSettingsPage(
                language = language,
                palette = palette,
                category = settingsCategory,
                onOpenCategory = { settingsCategory = it },
                onBack = {
                    if (settingsCategory != null) settingsCategory = null
                    else { launcherSettings = false; appsLevel = settingsReturnToApps }
                },
                onLanguageChange = { language = it; prefs.edit().putString("language", it).apply() },
                interfaceModeId = interfaceModeId,
                onInterfaceModeChange = { interfaceModeId = it; prefs.edit().putString("interface_mode", it).apply() },
                visualStyleId = visualStyleId,
                onVisualStyleChange = { visualStyleId = it; prefs.edit().putString("visual_style", it).apply() },
                accentColorId = accentColorId,
                onAccentColorChange = { accentColorId = it; prefs.edit().putString("accent_color", it).apply() },
                dockSizeId = dockSizeId,
                onDockSizeChange = { dockSizeId = it; prefs.edit().putString("dock_size", it).apply() },
                wallpaperMode = wallpaperMode,
                onWallpaperChange = { wallpaperModeId = it.id; prefs.edit().putString("wallpaper_mode", it.id).apply() },
                ribbonColorId = ribbonColorId,
                onRibbonColorChange = { ribbonColorId = it; prefs.edit().putString("ribbon_color", it).apply() },
                photoFiles = photoFiles,
                fixedPhotoIndex = fixedPhotoIndex.coerceIn(0, (photoFiles.lastIndex).coerceAtLeast(0)),
                onChoosePhoto = { index ->
                    fixedPhotoIndex = index.coerceIn(0, (photoFiles.lastIndex).coerceAtLeast(0))
                    prefs.edit().putInt("fixed_photo_index", fixedPhotoIndex).putString("wallpaper_mode", WallpaperMode.FIXED_PHOTO.id).apply()
                    wallpaperModeId = WallpaperMode.FIXED_PHOTO.id
                    photoPickerOpen = false
                },
                onOpenPhotoPicker = { photoPickerOpen = true },
                onOpenFolderPicker = { photoFolderPicker.launch(null) },
                favorites = favorites,
                apps = apps,
                onMoveFavorite = { pkg, direction ->
                    val current = favorites.indexOf(pkg)
                    val target = (current + direction).coerceIn(0, favorites.lastIndex)
                    if (current >= 0 && target != current) saveFavorites(favorites.toMutableList().apply { add(target, removeAt(current)) })
                },
                onRemoveFavorite = { pkg -> saveFavorites(favorites - pkg) },
                resourceWidgets = resourceWidgets,
                onAddWidget = { type ->
                    if (type !in resourceWidgets) {
                        resourceWidgets = resourceWidgets + type
                        prefs.edit().putString("home_widgets", resourceWidgets.joinToString("|") { it.id }).apply()
                    }
                },
                onMoveWidget = { type, direction ->
                    val current = resourceWidgets.indexOf(type)
                    val target = (current + direction).coerceIn(0, resourceWidgets.lastIndex)
                    if (current >= 0 && target != current) {
                        resourceWidgets = resourceWidgets.toMutableList().apply { add(target, removeAt(current)) }
                        prefs.edit().putString("home_widgets", resourceWidgets.joinToString("|") { it.id }).apply()
                    }
                },
                onRemoveWidget = { type ->
                    resourceWidgets = resourceWidgets - type
                    prefs.edit().putString("home_widgets", resourceWidgets.joinToString("|") { it.id }).apply()
                },
                mediaWidgetEnabled = mediaWidgetEnabled,
                onMediaWidgetEnabledChange = { mediaWidgetEnabled = it; prefs.edit().putBoolean("media_widget_enabled", it).apply() },
                onOpenUsageAccess = { runCatching { context.startActivity(Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS)) } },
                onOpenMediaAccess = { runCatching { context.startActivity(Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS)) } },
                wallpaperCount = photoFiles.size
            )
        }

        if (photoPickerOpen && launcherSettings) {
            FixedPhotoPickerOverlay(
                selectedIndex = fixedPhotoIndex.coerceIn(0, (photoFiles.lastIndex).coerceAtLeast(0)),
                photoFiles = photoFiles,
                language = language,
                palette = palette,
                onImportFolder = { photoFolderPicker.launch(null) },
                onChoose = { index ->
                    fixedPhotoIndex = index
                    prefs.edit().putInt("fixed_photo_index", index).putString("wallpaper_mode", WallpaperMode.FIXED_PHOTO.id).apply()
                    wallpaperModeId = WallpaperMode.FIXED_PHOTO.id
                    photoPickerOpen = false
                }
            )
        }
    }
}

private data class GridTilePosition(val section: Int, val row: Int, val column: Int, val lazyIndex: Int)

@Composable
private fun HomeAppsGrid(
    apps: List<TvApp>,
    recentPackages: List<String>,
    favorites: List<String>,
    hidden: Set<String>,
    query: String,
    onQueryChange: (String) -> Unit,
    language: String,
    palette: ThemePalette,
    actionMenuPackage: String?,
    onOpenMenu: (TvApp) -> Unit,
    onCloseMenu: () -> Unit,
    onOpen: (TvApp) -> Unit,
    onFavorite: (TvApp) -> Unit,
    onHide: (TvApp) -> Unit,
    onUninstall: (TvApp) -> Unit,
    onMoveFavorite: (TvApp, Int) -> Unit,
    onBackHome: () -> Unit
) {
    val appByPackage = remember(apps) { apps.associateBy { it.pkg } }
    val filtered = remember(apps, query, language) {
        apps.filter { displayLabel(it, language).contains(query, ignoreCase = true) }
    }
    val visibleRecents = remember(recentPackages, filtered) {
        val filteredPackages = filtered.mapTo(HashSet()) { it.pkg }
        recentPackages.mapNotNull(appByPackage::get).filter { it.pkg in filteredPackages && it.pkg != IRIS_SETTINGS_PACKAGE }.take(5)
    }
    val irisSettings = filtered.firstOrNull { it.pkg == IRIS_SETTINGS_PACKAGE }
    val allApps = remember(filtered, visibleRecents, hidden, irisSettings, language) {
        buildList {
            irisSettings?.let(::add)
            filtered.asSequence()
                .filterNot { it.pkg == IRIS_SETTINGS_PACKAGE || it.pkg == "tv.calmglass.launcher" || it.pkg in hidden }
                .filterNot { app -> visibleRecents.any { it.pkg == app.pkg } }
                .sortedBy { displayLabel(it, language).lowercase(Locale.ROOT) }
                .forEach(::add)
        }
    }
    val gridState = androidx.compose.foundation.lazy.grid.rememberLazyGridState()
    val scope = rememberCoroutineScope()
    val searchRequester = remember { FocusRequester() }
    val tileRequesters = remember(apps) { apps.associate { it.pkg to FocusRequester() } }
    var selectedPackage by remember { mutableStateOf(visibleRecents.firstOrNull()?.pkg ?: allApps.firstOrNull()?.pkg.orEmpty()) }
    var searchFocused by remember { mutableStateOf(false) }
    val recentPositions = remember(visibleRecents.size) {
        visibleRecents.mapIndexed { index, app -> app.pkg to GridTilePosition(0, 0, index, index + 1) }.toMap()
    }
    val allStartLazyIndex = if (visibleRecents.isNotEmpty()) visibleRecents.size + 2 else 1
    val allRowOffset = if (visibleRecents.isNotEmpty()) 2 else 0
    val allPositions = remember(allApps, visibleRecents.size) {
        allApps.mapIndexed { index, app ->
            app.pkg to GridTilePosition(1, allRowOffset + index / 5, index % 5, allStartLazyIndex + index)
        }.toMap()
    }
    val positions = remember(recentPositions, allPositions) { recentPositions + allPositions }

    suspend fun requestTile(pkg: String) {
        val position = positions[pkg] ?: return
        runCatching { gridState.animateScrollToItem(position.lazyIndex) }
        withFrameNanos { }
        runCatching { tileRequesters[pkg]?.requestFocus() }
        selectedPackage = pkg
    }

    LaunchedEffect(visibleRecents, allApps, query, actionMenuPackage) {
        if (actionMenuPackage != null) return@LaunchedEffect
        val target = selectedPackage.takeIf { positions.containsKey(it) }
            ?: visibleRecents.firstOrNull()?.pkg ?: allApps.firstOrNull()?.pkg
        if (target != null) requestTile(target) else searchRequester.requestFocus()
    }

    fun focusInSection(section: Int, row: Int, column: Int): Boolean {
        val sectionPositions = if (section == 0) recentPositions else allPositions
        val candidates = sectionPositions.entries.filter { it.value.row == row }.sortedBy { it.value.column }
        if (candidates.isEmpty()) return false
        val candidate = candidates.minByOrNull { kotlin.math.abs(it.value.column - column) } ?: return false
        scope.launch { requestTile(candidate.key) }
        return true
    }

    Column(
        Modifier.fillMaxSize().focusProperties { canFocus = true }
            .onPreviewKeyEvent { event ->
                if (event.type == KeyEventType.KeyUp && event.key in setOf(Key.Back, Key.Escape)) { onBackHome(); true }
                else if (event.type == KeyEventType.KeyDown && event.nativeKeyEvent.keyCode == android.view.KeyEvent.KEYCODE_HOME) { onBackHome(); true }
                else if (actionMenuPackage != null) {
                    if (event.type == KeyEventType.KeyDown && event.key in setOf(Key.Back, Key.Escape)) { onCloseMenu(); true } else false
                } else if (event.type == KeyEventType.KeyDown && searchFocused && event.key == Key.DirectionDown) {
                    val first = visibleRecents.firstOrNull()?.pkg ?: allApps.firstOrNull()?.pkg
                    if (first != null) scope.launch { requestTile(first) }
                    true
                } else if (event.type == KeyEventType.KeyDown && event.key in setOf(Key.DirectionLeft, Key.DirectionRight, Key.DirectionUp, Key.DirectionDown)) {
                    val current = positions[selectedPackage]
                    if (current == null) {
                        if (event.key == Key.DirectionDown) { val first = visibleRecents.firstOrNull()?.pkg ?: allApps.firstOrNull()?.pkg; if (first != null) scope.launch { requestTile(first) } }
                        true
                    } else when (event.key) {
                        Key.DirectionLeft -> focusInSection(current.section, current.row, current.column - 1) || true
                        Key.DirectionRight -> focusInSection(current.section, current.row, current.column + 1) || true
                        Key.DirectionUp -> {
                            when {
                                current.section == 0 -> { searchFocused = true; scope.launch { searchRequester.requestFocus() } }
                                current.row > (if (visibleRecents.isNotEmpty()) 2 else 0) -> focusInSection(1, current.row - 1, current.column)
                                visibleRecents.isNotEmpty() -> focusInSection(0, 0, current.column)
                                else -> { searchFocused = true; scope.launch { searchRequester.requestFocus() } }
                            }
                            true
                        }
                        Key.DirectionDown -> {
                            if (current.section == 0 && allApps.isNotEmpty()) focusInSection(1, 2, current.column)
                            else if (current.section == 1) focusInSection(1, current.row + 1, current.column)
                            true
                        }
                        else -> false
                    }
                } else false
            }
            .padding(start = 42.dp, end = 42.dp, top = 24.dp, bottom = 24.dp)
    ) {
        Row(Modifier.fillMaxWidth().height(74.dp), horizontalArrangement = Arrangement.spacedBy(14.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.width(250.dp)) {
                Text(tr(language, "Apps", "Apps"), color = palette.text, fontSize = 30.sp, fontWeight = FontWeight.SemiBold)
                Text(tr(language, "Hold OK for options · Back or Home returns to favorites", "Segure OK para opções · Voltar ou Home retorna aos favoritos"), color = palette.muted, fontSize = 12.sp, maxLines = 1)
            }
            DrawerSearchField(
                value = query,
                onValueChange = onQueryChange,
                requester = searchRequester,
                palette = palette,
                language = language,
                modifier = Modifier.weight(1f),
                onFocus = { searchFocused = it }
            )
            Text("${allApps.size + visibleRecents.size}", color = palette.muted, fontSize = 18.sp)
        }
        Spacer(Modifier.height(4.dp))
        androidx.compose.foundation.lazy.grid.LazyVerticalGrid(
            columns = GridCells.Fixed(5),
            state = gridState,
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 8.dp, end = 8.dp, top = 8.dp, bottom = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            if (visibleRecents.isNotEmpty()) {
                item(span = { androidx.compose.foundation.lazy.grid.GridItemSpan(maxLineSpan) }, key = "recent-header") {
                    Text(tr(language, "Recently used", "Usados recentemente"), color = palette.muted, fontSize = 17.sp,
                        modifier = Modifier.fillMaxWidth().padding(start = 8.dp, top = 6.dp, bottom = 0.dp))
                }
                items(visibleRecents, key = { "recent:${it.pkg}" }) { app ->
                    AppGridCard(
                        app = app, language = language, palette = palette,
                        selected = selectedPackage == app.pkg, isFavorite = app.pkg in favorites,
                        menuOpen = actionMenuPackage == app.pkg, requester = tileRequesters[app.pkg] ?: remember { FocusRequester() },
                        onFocus = { if (it) { selectedPackage = app.pkg; searchFocused = false } },
                        onOpen = { onOpen(app) }, onLongPress = { onOpenMenu(app) },
                        onCloseMenu = onCloseMenu, onFavorite = { onFavorite(app) }, onHide = { onHide(app) },
                        onUninstall = { onUninstall(app) }, onMoveFavorite = { direction -> onMoveFavorite(app, direction) }
                    )
                }
            }
            item(span = { androidx.compose.foundation.lazy.grid.GridItemSpan(maxLineSpan) }, key = "apps-header") {
                Text(tr(language, "All apps", "Todos os apps"), color = palette.muted, fontSize = 17.sp,
                    modifier = Modifier.fillMaxWidth().padding(start = 8.dp, top = 10.dp, bottom = 0.dp))
            }
            items(allApps, key = { "all:${it.pkg}" }) { app ->
                AppGridCard(
                    app = app, language = language, palette = palette,
                    selected = selectedPackage == app.pkg, isFavorite = app.pkg in favorites,
                    menuOpen = actionMenuPackage == app.pkg, requester = tileRequesters[app.pkg] ?: remember { FocusRequester() },
                    onFocus = { if (it) { selectedPackage = app.pkg; searchFocused = false } },
                    onOpen = { onOpen(app) }, onLongPress = { if (app.pkg != IRIS_SETTINGS_PACKAGE) onOpenMenu(app) },
                    onCloseMenu = onCloseMenu, onFavorite = { onFavorite(app) }, onHide = { onHide(app) },
                    onUninstall = { onUninstall(app) }, onMoveFavorite = { direction -> onMoveFavorite(app, direction) }
                )
            }
        }
    }
}

@Composable
private fun AppGridCard(
    app: TvApp,
    language: String,
    palette: ThemePalette,
    selected: Boolean,
    isFavorite: Boolean,
    menuOpen: Boolean,
    requester: FocusRequester,
    onFocus: (Boolean) -> Unit,
    onOpen: () -> Unit,
    onLongPress: () -> Unit,
    onCloseMenu: () -> Unit,
    onFavorite: () -> Unit,
    onHide: () -> Unit,
    onUninstall: () -> Unit,
    onMoveFavorite: (Int) -> Unit
) {
    val scale by animateFloatAsState(if (selected) 1.055f else 1f,
        animationSpec = spring(dampingRatio = Spring.DampingRatioNoBouncy, stiffness = Spring.StiffnessMediumLow), label = "homeGridFocus")
    var opensRight by remember { mutableStateOf(true) }
    val density = androidx.compose.ui.platform.LocalDensity.current
    val screenWidthDp = androidx.compose.ui.platform.LocalConfiguration.current.screenWidthDp
    val screenWidthPx = with(density) { screenWidthDp.dp.toPx() }
    val menuProvider = remember(density) { AppContextPopupPositionProvider(with(density) { 12.dp.roundToPx() }, with(density) { 12.dp.roundToPx() }) }
    Column(
        Modifier.fillMaxWidth().height(154.dp).graphicsLayer { scaleX = scale; scaleY = scale }.zIndex(if (selected) 1f else 0f)
            .focusRequester(requester).onFocusChanged { onFocus(it.isFocused) }
            .registerDpadAction(onOpen, "home app ${app.pkg}", longAction = { onLongPress(); true })
            .focusable().combinedClickable(onClick = onOpen, onLongClick = onLongPress)
            .onGloballyPositioned { coords -> opensRight = coords.positionInWindow().x + coords.size.width + with(density) { 300.dp.toPx() } < screenWidthPx }
            .clip(RoundedCornerShape(22.dp)).background(if (selected) palette.focusFill else palette.glass)
            .border(if (selected) 2.5.dp else 1.dp, if (selected) palette.highlight else palette.line, RoundedCornerShape(22.dp))
            .semantics(mergeDescendants = true) { contentDescription = displayLabel(app, language); role = Role.Button },
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Box(Modifier.fillMaxWidth().height(112.dp), contentAlignment = Alignment.Center) {
            app.iconImage?.let { image ->
                Image(image, null, Modifier.fillMaxSize().blur(14.dp).graphicsLayer { scaleX = 1.45f; scaleY = 1.45f; alpha = 0.46f }, contentScale = ContentScale.Crop)
            }
            Box(Modifier.fillMaxSize().background(if (palette.light) Color.White.copy(alpha = 0.54f) else Color.Black.copy(alpha = 0.50f)))
            Box(Modifier.size(70.dp).clip(RoundedCornerShape(16.dp)).background(palette.iconPlate.copy(alpha = 0.8f)), contentAlignment = Alignment.Center) {
                TvAppIcon(app, Modifier.fillMaxSize().padding(7.dp), palette.text)
            }
        }
        Text(displayLabel(app, language), color = palette.text, fontSize = 15.sp, fontWeight = FontWeight.Medium,
            maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 8.dp), textAlign = TextAlign.Center)
        if (menuOpen) {
            Popup(popupPositionProvider = menuProvider, onDismissRequest = onCloseMenu) {
                AppContextMenu(
                    app = app, language = language, palette = palette, isFavorite = isFavorite,
                    arrow = if (opensRight) "◀" else "▶",
                    onClose = onCloseMenu, onFavorite = onFavorite, onHide = onHide, onUninstall = onUninstall,
                    onMoveLeft = { onMoveFavorite(-1) }, onMoveRight = { onMoveFavorite(1) }
                )
            }
        }
    }
}

private class AppContextPopupPositionProvider(private val gap: Int, private val margin: Int) : PopupPositionProvider {
    override fun calculatePosition(
        anchorBounds: androidx.compose.ui.unit.IntRect,
        windowSize: androidx.compose.ui.unit.IntSize,
        layoutDirection: androidx.compose.ui.unit.LayoutDirection,
        popupContentSize: androidx.compose.ui.unit.IntSize
    ): androidx.compose.ui.unit.IntOffset {
        val rightX = anchorBounds.right + gap
        val leftX = anchorBounds.left - popupContentSize.width - gap
        val x = if (rightX + popupContentSize.width <= windowSize.width - margin) rightX else leftX
        val y = (anchorBounds.top + anchorBounds.height / 2 - popupContentSize.height / 2)
            .coerceIn(margin, (windowSize.height - popupContentSize.height - margin).coerceAtLeast(margin))
        return androidx.compose.ui.unit.IntOffset(x.coerceIn(margin, (windowSize.width - popupContentSize.width - margin).coerceAtLeast(margin)), y)
    }
}

@Composable
private fun AppContextMenu(
    app: TvApp,
    language: String,
    palette: ThemePalette,
    isFavorite: Boolean,
    arrow: String,
    onClose: () -> Unit,
    onFavorite: () -> Unit,
    onHide: () -> Unit,
    onUninstall: () -> Unit,
    onMoveLeft: () -> Unit,
    onMoveRight: () -> Unit
) {
    val context = LocalContext.current
    val protected = remember(app.pkg) { isProtectedSystemApp(context, app) }
    val firstFocus = remember { FocusRequester() }
    LaunchedEffect(Unit) { withFrameNanos { }; runCatching { firstFocus.requestFocus() } }
    Column(Modifier.width(228.dp).clip(RoundedCornerShape(20.dp)).background(palette.glass)
        .border(1.dp, palette.line, RoundedCornerShape(20.dp)).padding(10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text(arrow, color = palette.highlight, fontSize = 18.sp, modifier = Modifier.padding(end = 7.dp))
            Text(displayLabel(app, language), color = palette.text, fontSize = 15.sp, fontWeight = FontWeight.SemiBold,
                maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
            GlassAction("×", tr(language, "Close", "Fechar"), Modifier.size(32.dp), palette, action = onClose)
        }
        if (isFavorite) {
            GlassAction("←", tr(language, "Move favorite left", "Mover favorito para a esquerda"), Modifier.fillMaxWidth().height(38.dp), palette, focusRequester = firstFocus, action = onMoveLeft)
            GlassAction("→", tr(language, "Move favorite right", "Mover favorito para a direita"), Modifier.fillMaxWidth().height(38.dp), palette, action = onMoveRight)
        } else {
            GlassAction("☆", tr(language, "Add to favorites", "Adicionar aos favoritos"), Modifier.fillMaxWidth().height(38.dp), palette, focusRequester = firstFocus, action = onFavorite)
        }
        if (isFavorite) GlassAction("★", tr(language, "Remove from favorites", "Remover dos favoritos"), Modifier.fillMaxWidth().height(38.dp), palette, action = onFavorite)
        GlassAction("⌑", tr(language, "Hide from apps", "Ocultar dos apps"), Modifier.fillMaxWidth().height(38.dp), palette, action = onHide)
        if (!protected) GlassAction("⌫", tr(language, "Uninstall", "Desinstalar"), Modifier.fillMaxWidth().height(38.dp), palette, action = onUninstall)
    }
}

@Composable
private fun AppDrawerPage(
    apps: List<TvApp>,
    hidden: Set<String>,
    order: List<String>,
    favorites: List<String>,
    initialScrollIndex: Int,
    language: String,
    palette: ThemePalette,
    inputActive: Boolean,
    actionMenuPackage: String?,
    movingPackage: String?,
    restoreFocusPackage: String?,
    query: String,
    onQueryChange: (String) -> Unit,
    onFocus: (TvApp) -> Unit,
    pendingNavigationKeys: List<Key>,
    onPendingNavigationConsumed: () -> Unit,
    onScrollIndexChange: (Int) -> Unit,
    onSearchFocusChange: (Boolean) -> Unit,
    onOpen: (TvApp) -> Unit,
    onActionMenuChange: (String?) -> Unit,
    onRestoreFocusConsumed: () -> Unit,
    onStartMove: (TvApp) -> Unit,
    onFinishMove: () -> Unit,
    onAndroidSettings: () -> Unit,
    onCloseDrawer: () -> Unit,
    onLauncherSettings: () -> Unit,
    onHide: (TvApp) -> Unit,
    onUninstall: (TvApp) -> Unit,
    onReorder: (TvApp, TvApp) -> Unit,
    onToggleFavorite: (TvApp) -> Unit
) {
    val context = LocalContext.current
    val appByPackage = remember(apps) { apps.associateBy { it.pkg } }
    val orderedApps = remember(apps, hidden, order, query, language) {
        (order.mapNotNull { appByPackage[it] } + apps.filterNot { it.pkg in order })
            .distinctBy { it.pkg }
            .filterNot { it.pkg == "com.android.tv.settings" || it.pkg == "tv.calmglass.launcher" }
            .filter { it.pkg !in hidden && displayLabel(it, language).contains(query, ignoreCase = true) }
    }
    val restoreIndex = orderedApps.indexOfFirst { it.pkg == restoreFocusPackage }
        .takeIf { it >= 0 } ?: initialScrollIndex
    val listState = rememberLazyListState(
        initialFirstVisibleItemIndex = restoreIndex.coerceIn(0, (orderedApps.size - 1).coerceAtLeast(0))
    )
    val scope = rememberCoroutineScope()
    var pendingFocusJob by remember { mutableStateOf<Job?>(null) }
    val tileFocusRequesters = remember(apps) { apps.associate { it.pkg to FocusRequester() } }
    val headerFocusRequesters = remember { List(3) { FocusRequester() } }
    var headerFocusIndex by remember { mutableIntStateOf(0) }
    var tileFocusPackage by remember { mutableStateOf("") }
    var lastTileFocusPackage by remember { mutableStateOf(restoreFocusPackage.orEmpty()) }
    var searchFocused by remember { mutableStateOf(false) }
    var pendingReturnFocusPackage by remember { mutableStateOf<String?>(null) }

    fun appIndex(pkg: String?): Int = pkg?.let { value -> orderedApps.indexOfFirst { it.pkg == value } } ?: -1

    suspend fun requestAppFocus(index: Int) {
        val app = orderedApps.getOrNull(index) ?: return
        val visibleItem = listState.layoutInfo.visibleItemsInfo.firstOrNull { it.index == index }
        val fullyVisible = visibleItem != null &&
            visibleItem.offset >= listState.layoutInfo.viewportStartOffset &&
            visibleItem.offset + visibleItem.size <= listState.layoutInfo.viewportEndOffset
        if (!fullyVisible) {
            listState.scrollToItem(index)
            withFrameNanos { }
        }
        val requester = tileFocusRequesters[app.pkg]
        val requested = runCatching { requester?.requestFocus() == true }.getOrDefault(false)
        if (!requested) {
            withFrameNanos { }
            runCatching { requester?.requestFocus() }
        }
    }

    fun focusAppIndex(index: Int): Boolean {
        if (index !in orderedApps.indices) return false
        val app = orderedApps[index]
        tileFocusPackage = app.pkg
        lastTileFocusPackage = app.pkg
        onFocus(app)
        pendingFocusJob?.cancel()
        pendingFocusJob = scope.launch { requestAppFocus(index) }
        return true
    }

    fun focusHeader(index: Int): Boolean {
        if (index !in headerFocusRequesters.indices) return false
        headerFocusIndex = index
        val requested = runCatching { headerFocusRequesters[index].requestFocus() }.getOrDefault(false)
        if (!requested) scope.launch {
            withFrameNanos { }
            runCatching { headerFocusRequesters[index].requestFocus() }
        }
        return true
    }

    fun focusLastApp(): Boolean {
        val preferred = appIndex(lastTileFocusPackage).takeIf { it >= 0 }
            ?: appIndex(restoreFocusPackage).takeIf { it >= 0 }
            ?: listState.firstVisibleItemIndex.coerceIn(0, (orderedApps.lastIndex).coerceAtLeast(0))
        return focusAppIndex(preferred)
    }

    fun closeActions() {
        val selected = actionMenuPackage ?: return
        pendingReturnFocusPackage = selected
        onActionMenuChange(null)
    }

    fun closeDrawer() {
        (context as? MainActivity)?.clearRemoteConfirmAction()
        onCloseDrawer()
    }

    LaunchedEffect(inputActive, orderedApps, restoreFocusPackage) {
        if (!inputActive || actionMenuPackage != null) return@LaunchedEffect
        if (orderedApps.isEmpty()) {
            focusHeader(0)
            return@LaunchedEffect
        }
        val preferred = appIndex(restoreFocusPackage).takeIf { it >= 0 }
            ?: appIndex(lastTileFocusPackage).takeIf { it >= 0 }
            ?: orderedApps.indices.firstOrNull()
        if (preferred != null) focusAppIndex(preferred) else focusHeader(0)
        if (!restoreFocusPackage.isNullOrBlank()) onRestoreFocusConsumed()
    }
    LaunchedEffect(pendingNavigationKeys, inputActive, actionMenuPackage, orderedApps) {
        if (pendingNavigationKeys.isEmpty() || tileFocusPackage.isBlank() || !inputActive || actionMenuPackage != null) return@LaunchedEffect
        val keys = pendingNavigationKeys
        var currentIndex = appIndex(tileFocusPackage).coerceAtLeast(0)
        var onAppLane = true
        var currentHeaderIndex = headerFocusIndex
        for (key in keys) {
            when (key) {
                Key.DirectionLeft -> {
                    if (onAppLane) { currentIndex = (currentIndex - 1).coerceAtLeast(0); focusAppIndex(currentIndex) }
                    else { currentHeaderIndex = (currentHeaderIndex - 1).coerceAtLeast(0); focusHeader(currentHeaderIndex) }
                }
                Key.DirectionRight -> {
                    if (onAppLane) { currentIndex = (currentIndex + 1).coerceAtMost(orderedApps.lastIndex); focusAppIndex(currentIndex) }
                    else { currentHeaderIndex = (currentHeaderIndex + 1).coerceAtMost(2); focusHeader(currentHeaderIndex) }
                }
                Key.DirectionUp -> if (onAppLane) { onAppLane = false; focusHeader(currentHeaderIndex) }
                Key.DirectionDown -> if (!onAppLane) { onAppLane = true; focusAppIndex(currentIndex) }
                    else { orderedApps.getOrNull(currentIndex)?.let { onActionMenuChange(it.pkg) }; break }
                Key.DirectionCenter, Key.Enter -> { orderedApps.getOrNull(currentIndex)?.let(onOpen); break }
                else -> Unit
            }
        }
        onPendingNavigationConsumed()
    }
    LaunchedEffect(query) {
        if (query.isNotEmpty()) listState.scrollToItem(0)
    }
    LaunchedEffect(listState) {
        androidx.compose.runtime.snapshotFlow { listState.firstVisibleItemIndex }
            .collect(onScrollIndexChange)
    }
    LaunchedEffect(pendingReturnFocusPackage, inputActive, orderedApps) {
        val pending = pendingReturnFocusPackage ?: return@LaunchedEffect
        if (!inputActive || actionMenuPackage != null) return@LaunchedEffect
        val index = appIndex(pending).takeIf { it >= 0 }
            ?: appIndex(lastTileFocusPackage).takeIf { it >= 0 }
            ?: orderedApps.indices.firstOrNull()
        if (index != null) focusAppIndex(index)
        pendingReturnFocusPackage = null
    }

    BackHandler(enabled = inputActive) {
        if (actionMenuPackage != null) closeActions() else closeDrawer()
    }

    val actionApp = actionMenuPackage?.let { pkg -> apps.firstOrNull { it.pkg == pkg } }
    val canScrollBack by remember(listState) { androidx.compose.runtime.derivedStateOf { listState.firstVisibleItemIndex > 0 } }
    val canScrollForward by remember(listState, orderedApps.lastIndex) {
        androidx.compose.runtime.derivedStateOf {
            listState.layoutInfo.visibleItemsInfo.lastOrNull()?.index?.let { it < orderedApps.lastIndex } ?: (orderedApps.size > 1)
        }
    }
    val focusedIndex = appIndex(tileFocusPackage).takeIf { it >= 0 }

    Column(
        Modifier.fillMaxSize()
            .focusProperties { canFocus = inputActive }
            .onPreviewKeyEvent { event ->
                if (!inputActive) return@onPreviewKeyEvent false
                if (actionMenuPackage != null) {
                    when {
                        event.type == KeyEventType.KeyDown && event.key == Key.DirectionUp -> { closeActions(); true }
                        event.type == KeyEventType.KeyUp && event.key == Key.Back -> { closeActions(); true }
                        event.type == KeyEventType.KeyDown && event.key == Key.DirectionDown -> true
                        event.key == Key.DirectionLeft || event.key == Key.DirectionRight -> false
                        else -> false
                    }
                } else if (event.type == KeyEventType.KeyUp && event.key == Key.Back) {
                    closeDrawer()
                    true
                } else if (event.type == KeyEventType.KeyDown && tileFocusPackage.isNotBlank()) {
                    val current = appIndex(tileFocusPackage)
                    when {
                        event.key == Key.DirectionUp -> { focusHeader(headerFocusIndex); true }
                        event.key == Key.DirectionDown -> { onActionMenuChange(tileFocusPackage); true }
                        movingPackage == tileFocusPackage && (event.key == Key.DirectionLeft || event.key == Key.DirectionRight) -> {
                            val next = (current + if (event.key == Key.DirectionLeft) -1 else 1).coerceIn(0, orderedApps.lastIndex)
                            if (current >= 0 && next != current) {
                                val first = orderedApps[current]
                                val second = orderedApps[next]
                                onReorder(first, second)
                                scope.launch { withFrameNanos { }; requestAppFocus(next) }
                            }
                            true
                        }
                        event.key == Key.DirectionLeft && current > 0 -> focusAppIndex(current - 1)
                        event.key == Key.DirectionRight && current < orderedApps.lastIndex -> focusAppIndex(current + 1)
                        event.key == Key.DirectionLeft || event.key == Key.DirectionRight -> true
                        else -> false
                    }
                } else if (event.type == KeyEventType.KeyDown && !searchFocused && tileFocusPackage.isBlank()) {
                    when (event.key) {
                        Key.DirectionLeft -> { focusHeader((headerFocusIndex - 1).coerceAtLeast(0)); true }
                        Key.DirectionRight -> { focusHeader((headerFocusIndex + 1).coerceAtMost(2)); true }
                        Key.DirectionDown -> { focusLastApp(); true }
                        Key.DirectionUp -> true
                        else -> false
                    }
                } else if (event.type == KeyEventType.KeyDown && searchFocused && event.key == Key.DirectionDown) {
                    focusLastApp()
                } else {
                    false
                }
            }
            .padding(horizontal = 48.dp, vertical = 28.dp)
    ) {
        Row(
            Modifier.fillMaxWidth().height(78.dp)
                .focusProperties { canFocus = inputActive && actionMenuPackage == null },
            horizontalArrangement = Arrangement.spacedBy(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            DrawerSearchField(
                value = query,
                onValueChange = onQueryChange,
                requester = headerFocusRequesters[0],
                palette = palette,
                language = language,
                modifier = Modifier.weight(1f),
                onFocus = { focused ->
                    searchFocused = focused
                    onSearchFocusChange(focused)
                    if (focused) headerFocusIndex = 0
                }
            )
            DrawerHeaderAction(
                icon = "⚙",
                label = tr(language, "Android settings", "Configurações do Android"),
                requester = headerFocusRequesters[1],
                palette = palette,
                modifier = Modifier.width(242.dp),
                onFocus = { focused -> if (focused) { headerFocusIndex = 1; searchFocused = false; onSearchFocusChange(false) } },
                onClick = onAndroidSettings
            )
            DrawerHeaderAction(
                icon = "◇",
                label = tr(language, "Íris settings", "Ajustes da Íris"),
                requester = headerFocusRequesters[2],
                palette = palette,
                modifier = Modifier.width(242.dp),
                onFocus = { focused -> if (focused) { headerFocusIndex = 2; searchFocused = false; onSearchFocusChange(false) } },
                onClick = onLauncherSettings
            )
        }
        Spacer(Modifier.height(32.dp))
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Column {
                Text(tr(language, "Apps", "Aplicativos"), color = palette.text, fontSize = 30.sp, fontWeight = FontWeight.SemiBold)
                Text(
                    when {
                        actionMenuPackage != null -> tr(language, "Choose an action for the selected app", "Escolha uma ação para o aplicativo selecionado")
                        else -> tr(language, "A single row. Keep moving to browse.", "Uma faixa contínua. Continue avançando para navegar.")
                    },
                    color = palette.muted, fontSize = 15.sp
                )
            }
            Spacer(Modifier.weight(1f))
            if (focusedIndex != null && orderedApps.isNotEmpty()) {
                Text("${focusedIndex + 1} / ${orderedApps.size}", color = palette.muted, fontSize = 17.sp)
            } else {
                Text("${orderedApps.size} ${tr(language, "apps", "apps")}", color = palette.muted, fontSize = 17.sp)
            }
        }
        Spacer(Modifier.weight(1f))
        Box(Modifier.fillMaxWidth().height(270.dp)) {
            LazyRow(
                state = listState,
                modifier = Modifier.fillMaxSize()
                    .focusProperties { canFocus = inputActive && actionMenuPackage == null },
                contentPadding = PaddingValues(horizontal = 44.dp, vertical = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(20.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                items(orderedApps, key = { it.pkg }) { app ->
                    WideAppCard(
                        app = app,
                        language = language,
                        palette = palette,
                        requester = tileFocusRequesters[app.pkg] ?: remember(app.pkg) { FocusRequester() },
                        isFocused = tileFocusPackage == app.pkg,
                        actionOpen = actionMenuPackage == app.pkg,
                        canFocus = inputActive && actionMenuPackage == null,
                        onFocus = { hasFocus ->
                            if (hasFocus) {
                                tileFocusPackage = app.pkg
                                lastTileFocusPackage = app.pkg
                                onFocus(app)
                            } else if (tileFocusPackage == app.pkg) {
                                tileFocusPackage = ""
                            }
                        },
                        onOpen = { if (movingPackage == app.pkg) onFinishMove() else onOpen(app) }
                    )
                }
            }
            if (canScrollBack) {
                Text("‹", color = palette.text, fontSize = 48.sp, modifier = Modifier.align(Alignment.CenterStart)
                    .clip(RoundedCornerShape(18.dp)).background(palette.glass).padding(horizontal = 10.dp, vertical = 4.dp))
            }
            if (canScrollForward) {
                Text("›", color = palette.text, fontSize = 48.sp, modifier = Modifier.align(Alignment.CenterEnd)
                    .clip(RoundedCornerShape(18.dp)).background(palette.glass).padding(horizontal = 10.dp, vertical = 4.dp))
            }
        }
        Spacer(Modifier.height(20.dp))
        Row(Modifier.fillMaxWidth().height(30.dp), verticalAlignment = Alignment.CenterVertically) {
            Text(
                when {
                    actionMenuPackage != null -> tr(language, "← / → choose action  ·  ↑ / Back close  ·  OK confirm", "← / → escolher ação  ·  ↑ / Voltar fechar  ·  OK confirmar")
                    movingPackage != null -> tr(language, "← / → move app  ·  OK finish  ·  ↑ top bar", "← / → mover app  ·  OK concluir  ·  ↑ cabeçalho")
                    else -> tr(language, "← / → browse apps  ·  ↓ actions  ·  ↑ top bar  ·  OK open  ·  Home home", "← / → navegar apps  ·  ↓ ações  ·  ↑ cabeçalho  ·  OK abrir  ·  Home inicial")
                },
                color = palette.muted, fontSize = 14.sp
            )
            Spacer(Modifier.weight(1f))
            if (canScrollBack || canScrollForward) Text("‹  ›", color = palette.highlight, fontSize = 17.sp)
        }
    }

    AnimatedVisibility(
        visible = actionApp != null,
        modifier = Modifier.fillMaxSize(),
        enter = fadeIn(tween(160)) + slideInVertically(initialOffsetY = { it / 12 }, animationSpec = tween(190, easing = FastOutSlowInEasing)),
        exit = fadeOut(tween(130)) + slideOutVertically(targetOffsetY = { it / 12 }, animationSpec = tween(150, easing = FastOutSlowInEasing))
    ) {
        Box(
            Modifier.fillMaxSize().background(Color.Black.copy(alpha = 0.20f)),
            contentAlignment = Alignment.BottomCenter
        ) {
            val selectedApp = actionApp
            if (selectedApp != null) {
                val protectedApp = remember(selectedApp.pkg) { isProtectedSystemApp(context, selectedApp) }
                Row(
                    Modifier.fillMaxWidth(0.88f).padding(bottom = 78.dp).height(104.dp)
                        .clip(RoundedCornerShape(28.dp)).background(palette.glass)
                        .border(1.dp, palette.line, RoundedCornerShape(28.dp))
                        .focusProperties { canFocus = inputActive && actionMenuPackage != null }
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    DrawerAction.entries.forEachIndexed { index, action ->
                        val label = when (action) {
                            DrawerAction.MOVE -> tr(language, "Move", "Mover")
                            DrawerAction.HIDE -> tr(language, "Hide", "Ocultar")
                            DrawerAction.FAVORITE -> if (selectedApp.pkg in favorites) tr(language, "Unfavorite", "Desfavoritar") else tr(language, "Favorite", "Favoritar")
                            DrawerAction.UNINSTALL -> if (protectedApp) tr(language, "Protected", "Protegido") else tr(language, "Uninstall", "Desinstalar")
                        }
                        DrawerActionButton(
                            action = action,
                            description = label,
                            selected = action == DrawerAction.FAVORITE && selectedApp.pkg in favorites,
                            unavailable = action == DrawerAction.UNINSTALL && protectedApp,
                            requestFocus = index == 0,
                            palette = palette,
                            modifier = Modifier.weight(1f)
                        ) {
                            when (action) {
                                DrawerAction.MOVE -> {
                                    onStartMove(selectedApp)
                                    pendingReturnFocusPackage = selectedApp.pkg
                                    onActionMenuChange(null)
                                }
                                DrawerAction.HIDE -> {
                                    val indexOfApp = orderedApps.indexOfFirst { it.pkg == selectedApp.pkg }
                                    pendingReturnFocusPackage = orderedApps.getOrNull(indexOfApp + 1)?.pkg
                                        ?: orderedApps.getOrNull(indexOfApp - 1)?.pkg
                                    onHide(selectedApp)
                                    onActionMenuChange(null)
                                }
                                DrawerAction.FAVORITE -> {
                                    onToggleFavorite(selectedApp)
                                    pendingReturnFocusPackage = selectedApp.pkg
                                    onActionMenuChange(null)
                                }
                                DrawerAction.UNINSTALL -> {
                                    if (protectedApp) {
                                        android.widget.Toast.makeText(context, label, android.widget.Toast.LENGTH_SHORT).show()
                                    } else {
                                        onUninstall(selectedApp)
                                        pendingReturnFocusPackage = selectedApp.pkg
                                        onActionMenuChange(null)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun DrawerSearchField(
    value: String,
    onValueChange: (String) -> Unit,
    requester: FocusRequester,
    palette: ThemePalette,
    language: String,
    modifier: Modifier = Modifier,
    onFocus: (Boolean) -> Unit
) {
    Row(
        modifier.height(74.dp).clip(RoundedCornerShape(22.dp)).background(palette.glass)
            .border(1.dp, palette.line, RoundedCornerShape(22.dp)).padding(horizontal = 22.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Text("⌕", color = palette.muted, fontSize = 30.sp)
        Box(Modifier.weight(1f)) {
            BasicTextField(
                value = value,
                onValueChange = onValueChange,
                singleLine = true,
                textStyle = TextStyle(color = palette.text, fontSize = 20.sp),
                modifier = Modifier.fillMaxWidth().focusRequester(requester)
                    .onFocusChanged { onFocus(it.isFocused) },
                decorationBox = { inner ->
                    Box {
                        if (value.isEmpty()) Text(tr(language, "Search apps", "Buscar aplicativos"), color = palette.muted, fontSize = 20.sp)
                        inner()
                    }
                }
            )
        }
    }
}

@Composable
private fun DrawerHeaderAction(
    icon: String,
    label: String,
    requester: FocusRequester,
    palette: ThemePalette,
    modifier: Modifier,
    onFocus: (Boolean) -> Unit,
    onClick: () -> Unit
) {
    var focused by remember { mutableStateOf(false) }
    val scale by animateFloatAsState(if (focused) 1.045f else 1f, animationSpec = spring(stiffness = Spring.StiffnessMediumLow), label = "drawerHeaderAction")
    Row(
        modifier = modifier.height(74.dp).graphicsLayer { scaleX = scale; scaleY = scale }.zIndex(if (focused) 1f else 0f)
            .clip(RoundedCornerShape(22.dp)).background(if (focused) palette.focusFill else palette.glass)
            .border(if (focused) 2.5.dp else 1.dp, if (focused) palette.highlight else palette.line, RoundedCornerShape(22.dp))
            .focusRequester(requester).onFocusChanged { focused = it.isFocused; onFocus(it.isFocused) }
            .registerDpadAction(onClick, label).focusable().clickable(onClick = onClick)
            .padding(horizontal = 16.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text(icon, color = if (focused) palette.highlight else palette.text, fontSize = 26.sp)
        Text(label, color = palette.text, fontSize = 16.sp, fontWeight = FontWeight.Medium, maxLines = 2, overflow = TextOverflow.Ellipsis)
    }
}

@Composable
private fun WideAppCard(
    app: TvApp,
    language: String,
    palette: ThemePalette,
    requester: FocusRequester,
    isFocused: Boolean,
    actionOpen: Boolean,
    canFocus: Boolean,
    onFocus: (Boolean) -> Unit,
    onOpen: () -> Unit
) {
    val scale by animateFloatAsState(if (isFocused) 1.055f else 1f, animationSpec = spring(dampingRatio = Spring.DampingRatioNoBouncy, stiffness = Spring.StiffnessMedium), label = "wideAppFocus")
    Column(
        Modifier.width(252.dp).height(224.dp).graphicsLayer { scaleX = scale; scaleY = scale }.zIndex(if (isFocused) 1f else 0f)
            .semantics(mergeDescendants = true) { contentDescription = displayLabel(app, language); role = Role.Button }
            .focusProperties { this.canFocus = canFocus }
            .focusRequester(requester).onFocusChanged { onFocus(it.isFocused) }
            .registerDpadAction(onOpen, "app ${app.pkg}").focusable().clickable(onClick = onOpen)
            .clip(RoundedCornerShape(24.dp))
            .background(if (isFocused) palette.focusFill else palette.glass)
            .border(if (isFocused) 3.dp else 1.dp, if (isFocused) palette.highlight else palette.line, RoundedCornerShape(24.dp))
            .padding(horizontal = 20.dp, vertical = 18.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Box(
            Modifier.size(120.dp).clip(RoundedCornerShape(26.dp)).background(palette.iconPlate),
            contentAlignment = Alignment.Center
        ) {
            TvAppIcon(app, Modifier.fillMaxSize().padding(12.dp), palette.text)
        }
        Spacer(Modifier.height(16.dp))
        Text(displayLabel(app, language), color = palette.text, fontSize = 19.sp, fontWeight = FontWeight.Medium,
            maxLines = 2, overflow = TextOverflow.Ellipsis, textAlign = TextAlign.Center)
        if (actionOpen) Spacer(Modifier.height(2.dp))
    }
}

@Composable
private fun LegacyGridAppDrawerPage(
    apps: List<TvApp>,
    hidden: Set<String>,
    order: List<String>,
    favorites: List<String>,
    initialScrollIndex: Int,
    language: String,
    palette: ThemePalette,
    inputActive: Boolean,
    headerFocusRequester: FocusRequester,
    actionMenuPackage: String?,
    movingPackage: String?,
    restoreFocusPackage: String?,
    query: String,
    onQueryChange: (String) -> Unit,
    onFocus: (TvApp) -> Unit,
    onScrollIndexChange: (Int) -> Unit,
    onSearchFocusChange: (Boolean) -> Unit,
    onOpen: (TvApp) -> Unit,
    onActionMenuChange: (String?) -> Unit,
    onRestoreFocusConsumed: () -> Unit,
    onStartMove: (TvApp) -> Unit,
    onFinishMove: () -> Unit,
    onLauncherSettings: () -> Unit,
    onHide: (TvApp) -> Unit,
    onUninstall: (TvApp) -> Unit,
    onReorder: (TvApp, TvApp) -> Unit,
    onToggleFavorite: (TvApp) -> Unit
) {
    val context = LocalContext.current
    val appByPackage = remember(apps) { apps.associateBy { it.pkg } }
    val orderedApps = remember(apps, hidden, order, query, language) {
        (order.mapNotNull { appByPackage[it] } + apps.filterNot { it.pkg in order })
            .distinctBy { it.pkg }
            .filter { it.pkg !in hidden && displayLabel(it, language).contains(query, ignoreCase = true) }
    }
    val columnCount = 4
    val gridState = rememberLazyGridState(
        initialFirstVisibleItemIndex = initialScrollIndex.coerceIn(0, (orderedApps.size - 1).coerceAtLeast(0))
    )
    val coroutineScope = rememberCoroutineScope()
    val tileFocusRequesters = remember(apps) { apps.associate { it.pkg to FocusRequester() } }
    val drawerFallbackFocusRequester = remember { FocusRequester() }
    var focusTargetPackage by remember { mutableStateOf<String?>(null) }
    var tileFocusPackage by remember { mutableStateOf("") }
    var searchFocused by remember { mutableStateOf(false) }
    var lastTileFocusPackage by remember { mutableStateOf(restoreFocusPackage.orEmpty()) }
    var pendingReturnFocusPackage by remember { mutableStateOf<String?>(null) }
    var fallbackFocusRequested by remember { mutableStateOf(false) }
    var fallbackHasFocus by remember { mutableStateOf(false) }

    fun tileIsFullyVisible(index: Int): Boolean {
        val layoutInfo = gridState.layoutInfo
        val item = layoutInfo.visibleItemsInfo.firstOrNull { it.index == index } ?: return false
        return item.offset.y >= layoutInfo.viewportStartOffset &&
            item.offset.y + item.size.height <= layoutInfo.viewportEndOffset
    }

    suspend fun restoreTileFocus(packageName: String?) {
        val preferred = packageName?.takeIf { pkg -> orderedApps.any { it.pkg == pkg } }
            ?: lastTileFocusPackage.takeIf { pkg -> orderedApps.any { it.pkg == pkg } }
            ?: orderedApps.getOrNull(gridState.firstVisibleItemIndex)?.pkg
            ?: orderedApps.firstOrNull()?.pkg
            ?: return
        val index = orderedApps.indexOfFirst { it.pkg == preferred }
        if (index >= 0) {
            gridState.scrollToItem((index / columnCount) * columnCount)
            focusTargetPackage = preferred
            withFrameNanos { }
            tileFocusRequesters[preferred]?.let { requester -> runCatching { requester.requestFocus() } }
        }
    }

    SideEffect {
        if (!inputActive) fallbackFocusRequested = false
        else if (!fallbackFocusRequested && tileFocusPackage.isEmpty()) {
            fallbackFocusRequested = true
            runCatching { drawerFallbackFocusRequester.requestFocus() }
        }
    }

    LaunchedEffect(query) {
        if (query.isNotEmpty()) gridState.scrollToItem(0)
    }
    LaunchedEffect(gridState) {
        androidx.compose.runtime.snapshotFlow { gridState.firstVisibleItemIndex }
            .collect(onScrollIndexChange)
    }
    LaunchedEffect(inputActive, orderedApps) {
        if (!inputActive) return@LaunchedEffect
        restoreTileFocus(restoreFocusPackage)
        if (restoreFocusPackage != null) onRestoreFocusConsumed()
    }
    LaunchedEffect(inputActive, pendingReturnFocusPackage, orderedApps) {
        val pending = pendingReturnFocusPackage ?: return@LaunchedEffect
        if (!inputActive) return@LaunchedEffect
        restoreTileFocus(pending)
        pendingReturnFocusPackage = null
    }
    LaunchedEffect(movingPackage, orderedApps) {
        val moving = movingPackage ?: return@LaunchedEffect
        val index = orderedApps.indexOfFirst { it.pkg == moving }
        if (index >= 0) {
            if (!tileIsFullyVisible(index)) gridState.animateScrollToItem((index / columnCount) * columnCount)
            focusTargetPackage = moving
        }
    }

    fun focusAppIndex(index: Int): Boolean {
        if (index !in orderedApps.indices) return false
        val targetPackage = orderedApps[index].pkg
        coroutineScope.launch {
            if (!tileIsFullyVisible(index)) gridState.animateScrollToItem((index / columnCount) * columnCount)
            focusTargetPackage = targetPackage
        }
        return true
    }

    fun focusAppPackage(packageName: String): Boolean {
        val index = orderedApps.indexOfFirst { it.pkg == packageName }
        return index >= 0 && focusAppIndex(index)
    }

    LaunchedEffect(actionMenuPackage, orderedApps) {
        val selectedPackage = actionMenuPackage ?: return@LaunchedEffect
        val index = orderedApps.indexOfFirst { it.pkg == selectedPackage }
        if (index >= 0) {
            withFrameNanos { }
            gridState.animateScrollToItem((index / columnCount) * columnCount)
        }
    }

    fun handleFallbackKey(event: androidx.compose.ui.input.key.KeyEvent): Boolean {
        if (!inputActive || !fallbackHasFocus || tileFocusPackage.isNotEmpty()) return false
        val preferred = focusTargetPackage ?: restoreFocusPackage ?: lastTileFocusPackage
        val current = orderedApps.indexOfFirst { it.pkg == preferred }.takeIf { it >= 0 }
            ?: orderedApps.getOrNull(gridState.firstVisibleItemIndex)?.let { orderedApps.indexOf(it) }
            ?: 0
        val selected = orderedApps.getOrNull(current) ?: return true
        android.util.Log.i("IrisHomeInput", "temporary drawer focus routes ${event.key} to ${selected.pkg}")
        return when {
            event.key == Key.DirectionLeft && event.type == KeyEventType.KeyDown -> { focusAppIndex((current - 1).coerceAtLeast(0)); true }
            event.key == Key.DirectionRight && event.type == KeyEventType.KeyDown -> { focusAppIndex((current + 1).coerceAtMost(orderedApps.lastIndex)); true }
            event.key == Key.DirectionUp && event.type == KeyEventType.KeyDown -> { runCatching { headerFocusRequester.requestFocus() }; true }
            event.key == Key.DirectionDown && event.type == KeyEventType.KeyDown -> { focusTargetPackage = selected.pkg; onActionMenuChange(selected.pkg); true }
            (event.key == Key.DirectionCenter || event.key == Key.Enter) && event.type == KeyEventType.KeyDown -> { onOpen(selected); true }
            event.type == KeyEventType.KeyDown -> true
            else -> true
        }
    }

    Column(Modifier.fillMaxSize().focusProperties { canFocus = inputActive }.onPreviewKeyEvent { event ->
        if (actionMenuPackage != null) {
            when {
                event.type == KeyEventType.KeyDown && event.key == Key.DirectionUp -> {
                    pendingReturnFocusPackage = actionMenuPackage
                    onActionMenuChange(null)
                    true
                }
                event.type == KeyEventType.KeyUp && event.key == Key.Back -> {
                    pendingReturnFocusPackage = actionMenuPackage
                    onActionMenuChange(null)
                    true
                }
                event.type == KeyEventType.KeyDown && event.key == Key.DirectionDown -> {
                    val current = orderedApps.indexOfFirst { it.pkg == actionMenuPackage }
                    val nextRowIndex = current + columnCount
                    if (nextRowIndex in orderedApps.indices) focusAppIndex(nextRowIndex)
                    else pendingReturnFocusPackage = actionMenuPackage
                    onActionMenuChange(null)
                    true
                }
                else -> false
            }
        } else if (handleFallbackKey(event)) {
            true
        } else if (event.type == KeyEventType.KeyDown && tileFocusPackage.isNotEmpty() && event.key == Key.DirectionDown) {
            onActionMenuChange(tileFocusPackage)
            true
        } else if (event.type == KeyEventType.KeyDown && tileFocusPackage.isNotEmpty() && event.key == Key.DirectionUp) {
            val current = orderedApps.indexOfFirst { it.pkg == tileFocusPackage }
            if (current >= columnCount) focusAppIndex(current - columnCount)
            else runCatching { headerFocusRequester.requestFocus() }
            true
        } else if (event.type == KeyEventType.KeyDown && movingPackage != null && tileFocusPackage == movingPackage &&
            (event.key == Key.DirectionLeft || event.key == Key.DirectionRight)) {
            val currentIndex = orderedApps.indexOfFirst { it.pkg == movingPackage }
            val neighborIndex = (currentIndex + if (event.key == Key.DirectionLeft) -1 else 1).coerceIn(0, orderedApps.lastIndex)
            if (currentIndex >= 0 && neighborIndex != currentIndex) onReorder(orderedApps[currentIndex], orderedApps[neighborIndex])
            true
        } else if (event.type == KeyEventType.KeyDown && tileFocusPackage.isNotEmpty()) {
            val currentIndex = orderedApps.indexOfFirst { it.pkg == tileFocusPackage }
            when {
                currentIndex < 0 -> false
                event.key == Key.DirectionRight && currentIndex < orderedApps.lastIndex -> focusAppIndex(currentIndex + 1)
                event.key == Key.DirectionLeft && currentIndex > 0 -> focusAppIndex(currentIndex - 1)
                else -> false
            }
        } else {
            false
        }
    }.padding(start = 48.dp, end = 48.dp, top = 24.dp, bottom = 18.dp)) {
        Box(Modifier.size(1.dp).focusRequester(drawerFallbackFocusRequester)
            .onFocusChanged { fallbackHasFocus = it.isFocused; if (it.isFocused) android.util.Log.i("IrisHomeFocus", "drawer temporary focus target") }
            .onPreviewKeyEvent(::handleFallbackKey).focusable())
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column {
                Text(tr(language, "Apps", "Apps"), color = palette.text, fontSize = 32.sp, fontWeight = FontWeight.SemiBold)
                Text(tr(language, "Your apps, ready to watch", "Seus aplicativos, prontos para usar"), color = palette.muted, fontSize = 14.sp)
            }
            Spacer(Modifier.weight(1f))
            GlassAction(
                "⚙", tr(language, "Launcher settings", "Configurações da launcher"),
                Modifier.size(48.dp).focusRequester(headerFocusRequester), palette,
                onPreviewKeyEvent = { event ->
                    if (event.type == KeyEventType.KeyDown && event.key == Key.DirectionDown) {
                        val preferred = lastTileFocusPackage.takeIf { pkg -> orderedApps.any { it.pkg == pkg } }
                            ?: restoreFocusPackage?.takeIf { pkg -> orderedApps.any { it.pkg == pkg } }
                            ?: orderedApps.getOrNull(gridState.firstVisibleItemIndex)?.pkg.orEmpty()
                        if (preferred.isNotBlank()) focusAppPackage(preferred)
                        else orderedApps.firstOrNull()?.let { focusAppPackage(it.pkg) }
                        true
                    } else false
                },
                action = onLauncherSettings
            )
            Spacer(Modifier.width(18.dp))
            BasicTextField(
                value = query,
                onValueChange = onQueryChange,
                singleLine = true,
                textStyle = TextStyle(color = palette.text, fontSize = 18.sp),
                modifier = Modifier.width(330.dp).graphicsLayer { scaleX = if (searchFocused) 1.04f else 1f; scaleY = if (searchFocused) 1.04f else 1f }.zIndex(if (searchFocused) 1f else 0f)
                    .clip(RoundedCornerShape(18.dp))
                    .background(if (searchFocused) palette.focusFill else palette.glass)
                    .border(if (searchFocused) 2.5.dp else 1.dp, if (searchFocused) palette.highlight else palette.line.copy(alpha = 0.62f), RoundedCornerShape(18.dp))
                    .padding(horizontal = 22.dp, vertical = 14.dp)
                    .onFocusChanged { searchFocused = it.isFocused; onSearchFocusChange(it.isFocused); if (it.isFocused) (context as? MainActivity)?.clearRemoteConfirmAction() }
                    .focusable(),
                decorationBox = { inner ->
                    Box {
                        if (query.isEmpty()) Text(tr(language, "⌕  Search apps", "⌕  Buscar aplicativos"), color = palette.muted, fontSize = 18.sp)
                        inner()
                    }
                }
            )
        }
        Spacer(Modifier.height(12.dp))
        Text(tr(language, "Pinned favorites", "Favoritos fixados"), color = palette.muted, fontSize = 14.sp, fontWeight = FontWeight.Medium)
        Spacer(Modifier.height(7.dp))
        Row(
            Modifier.fillMaxWidth().height(92.dp).clip(RoundedCornerShape(22.dp))
                .background(palette.glass).border(1.dp, palette.line.copy(alpha = 0.7f), RoundedCornerShape(22.dp))
                .clearAndSetSemantics { },
            horizontalArrangement = Arrangement.spacedBy(10.dp, Alignment.CenterHorizontally),
            verticalAlignment = Alignment.CenterVertically
        ) {
            favorites.mapNotNull { pkg -> appByPackage[pkg] }.take(MAX_FAVORITES).forEach { app ->
                Row(
                    Modifier.weight(1f).height(74.dp).clip(RoundedCornerShape(16.dp))
                        .background(palette.iconPlate).padding(horizontal = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    TvAppIcon(app, Modifier.size(54.dp), palette.text)
                    Text(displayLabel(app, language), color = palette.text, fontSize = 15.sp,
                        maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }
        }
        Spacer(Modifier.height(12.dp))
        Text(tr(language, "All apps", "Todos os aplicativos"), color = palette.text, fontSize = 20.sp, fontWeight = FontWeight.SemiBold)
        Spacer(Modifier.height(8.dp))
        if (orderedApps.isEmpty()) {
            Box(Modifier.fillMaxWidth().weight(1f), contentAlignment = Alignment.Center) {
                Text(tr(language, "No apps found", "Nenhum aplicativo encontrado"), color = palette.muted, fontSize = 20.sp)
            }
        } else {
            LazyVerticalGrid(
                columns = GridCells.Fixed(columnCount),
                state = gridState,
                modifier = Modifier.fillMaxWidth().weight(1f),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
                contentPadding = PaddingValues(
                    start = 4.dp,
                    end = 4.dp,
                    top = 6.dp,
                    bottom = if (actionMenuPackage != null) 170.dp else 8.dp
                )
            ) {
                items(orderedApps.size, key = { index -> orderedApps[index].pkg }) { index ->
                    val app = orderedApps[index]
                    DrawerGridTile(
                        app = app,
                        showChevron = tileFocusPackage == app.pkg && actionMenuPackage == null,
                        selectedForAction = actionMenuPackage == app.pkg,
                        requestFocus = focusTargetPackage == app.pkg,
                        focusRequester = tileFocusRequesters[app.pkg] ?: remember(app.pkg) { FocusRequester() },
                        language = language,
                        palette = palette,
                        onFocus = { hasFocus ->
                            if (hasFocus) {
                                android.util.Log.i("IrisHomeFocus", "drawer focused ${app.pkg}")
                                tileFocusPackage = app.pkg
                                lastTileFocusPackage = app.pkg
                                focusTargetPackage = null
                                onFocus(app)
                            } else if (tileFocusPackage == app.pkg) tileFocusPackage = ""
                        },
                        onOpen = { if (movingPackage == app.pkg) onFinishMove() else onOpen(app) }
                    )
                }
            }
        }

        val actionApp = actionMenuPackage?.let { pkg -> apps.firstOrNull { it.pkg == pkg } }
        AnimatedVisibility(
            visible = actionApp != null,
            enter = expandVertically(expandFrom = Alignment.CenterVertically, animationSpec = tween(180, easing = FastOutSlowInEasing)) +
                slideInVertically(initialOffsetY = { it / 4 }, animationSpec = tween(180, easing = FastOutSlowInEasing)) + fadeIn(tween(150)),
            exit = shrinkVertically(shrinkTowards = Alignment.CenterVertically, animationSpec = tween(150, easing = FastOutSlowInEasing)) +
                slideOutVertically(targetOffsetY = { it / 4 }, animationSpec = tween(150, easing = FastOutSlowInEasing)) + fadeOut(tween(130))
        ) {
            if (actionApp != null) {
                val protectedApp = remember(actionApp.pkg, context) { isProtectedSystemApp(context, actionApp) }
                Row(
                    Modifier.fillMaxWidth().height(74.dp).clip(RoundedCornerShape(26.dp))
                        .background(palette.glass).border(1.dp, palette.line.copy(alpha = 0.62f), RoundedCornerShape(26.dp)),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    DrawerAction.entries.forEachIndexed { index, action ->
                        if (index > 0) Spacer(Modifier.width(14.dp))
                        val label = when (action) {
                            DrawerAction.MOVE -> tr(language, "Move", "Mover")
                            DrawerAction.HIDE -> tr(language, "Hide", "Ocultar")
                            DrawerAction.FAVORITE -> if (actionApp.pkg in favorites) tr(language, "Remove from favorites", "Remover dos favoritos") else tr(language, "Add to favorites", "Favoritar")
                            DrawerAction.UNINSTALL -> if (protectedApp) tr(language, "Uninstall unavailable: protected system app", "Desinstalação indisponível: app do sistema protegido") else tr(language, "Uninstall", "Desinstalar")
                        }
                        DrawerActionButton(
                            action = action,
                            description = label,
                            selected = action == DrawerAction.FAVORITE && actionApp.pkg in favorites,
                            unavailable = action == DrawerAction.UNINSTALL && protectedApp,
                            requestFocus = index == 0,
                            palette = palette
                        ) {
                            when (action) {
                                DrawerAction.MOVE -> {
                                    onStartMove(actionApp)
                                    pendingReturnFocusPackage = actionApp.pkg
                                    onActionMenuChange(null)
                                }
                                DrawerAction.HIDE -> {
                                    val current = orderedApps.indexOfFirst { it.pkg == actionApp.pkg }
                                    val returnPackage = orderedApps.getOrNull(current + 1)?.pkg ?: orderedApps.getOrNull(current - 1)?.pkg
                                    pendingReturnFocusPackage = returnPackage
                                    onHide(actionApp)
                                    onActionMenuChange(null)
                                }
                                DrawerAction.FAVORITE -> {
                                    onToggleFavorite(actionApp)
                                    pendingReturnFocusPackage = actionApp.pkg
                                    onActionMenuChange(null)
                                }
                                DrawerAction.UNINSTALL -> {
                                    if (protectedApp) {
                                        android.widget.Toast.makeText(context, label, android.widget.Toast.LENGTH_SHORT).show()
                                    } else {
                                        onUninstall(actionApp)
                                        pendingReturnFocusPackage = actionApp.pkg
                                        onActionMenuChange(null)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth().height(28.dp)) {
            Text(
                when {
                    actionMenuPackage != null -> tr(language, "← / → choose action  •  ↑ / Back close  •  ↓ next row", "← / → escolher ação  •  ↑ / Voltar fechar  •  ↓ próxima fileira")
                    movingPackage != null -> tr(language, "← / → reorder  •  OK finish  •  ↑ row / settings", "← / → reordenar  •  OK concluir  •  ↑ fileira / ajustes")
                    else -> tr(language, "← / → move  •  ↓ actions  •  ↑ row / settings  •  OK open", "← / → mover  •  ↓ ações  •  ↑ fileira / ajustes  •  OK abrir")
                },
                color = palette.muted,
                fontSize = 14.sp
            )
            Spacer(Modifier.weight(1f))
            Text(tr(language, "${orderedApps.size} apps", "${orderedApps.size} apps"), color = palette.muted, fontSize = 14.sp)
        }
    }
}

@Composable
private fun HomeFavoriteCard(
    app: TvApp,
    modifier: Modifier,
    dockScale: Float,
    requestFocus: Boolean,
    focusRequester: FocusRequester,
    language: String,
    palette: ThemePalette,
    onFocus: (Boolean) -> Unit,
    onClick: () -> Unit
) {
    var isFocused by remember(app.pkg) { mutableStateOf(false) }
    LaunchedEffect(requestFocus) {
        if (requestFocus) {
            val requested = runCatching { focusRequester.requestFocus() }.getOrDefault(false)
            if (!requested) {
                withFrameNanos { }
                runCatching { focusRequester.requestFocus() }
            }
        }
    }
    val size by animateFloatAsState(if (isFocused) 1.055f else 1f,
        animationSpec = spring(dampingRatio = Spring.DampingRatioNoBouncy, stiffness = Spring.StiffnessMedium), label = "homeFavoriteFocus")
    Column(
        modifier.then(Modifier.graphicsLayer { scaleX = size; scaleY = size }.zIndex(if (isFocused) 1f else 0f)
            .focusRequester(focusRequester).onFocusChanged { isFocused = it.isFocused; onFocus(it.isFocused) }
            .registerDpadAction(onClick, "home favorite ${app.pkg}").focusable().clickable(onClick = onClick)
            .clip(RoundedCornerShape(23.dp))
            .background(if (isFocused) palette.focusFill else palette.iconPlate.copy(alpha = 0.72f))
            .border(if (isFocused) 3.dp else 1.dp, if (isFocused) palette.highlight else palette.line.copy(alpha = 0.8f), RoundedCornerShape(23.dp))
            .padding(horizontal = 12.dp, vertical = 9.dp)),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Box(Modifier.size((96.dp * dockScale).coerceIn(76.dp, 112.dp)), contentAlignment = Alignment.Center) {
            TvAppIcon(app, Modifier.fillMaxSize().padding(5.dp), palette.text)
        }
        Spacer(Modifier.height(8.dp))
        Text(displayLabel(app, language), color = palette.text, fontSize = 19.sp * dockScale,
            maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

@Composable
private fun HomeQuickAction(symbol: String, label: String, requester: FocusRequester, palette: ThemePalette,
    onFocus: (Boolean) -> Unit, onClick: () -> Unit) {
    var focused by remember { mutableStateOf(false) }
    val scale by animateFloatAsState(if (focused) 1.08f else 1f,
        animationSpec = spring(dampingRatio = Spring.DampingRatioNoBouncy, stiffness = Spring.StiffnessMedium), label = "homeQuickAction")
    Column(
        Modifier.width(102.dp).height(86.dp).graphicsLayer { scaleX = scale; scaleY = scale }.zIndex(if (focused) 1f else 0f)
            .focusRequester(requester).onFocusChanged { focused = it.isFocused; onFocus(it.isFocused) }
            .registerDpadAction(onClick, label).focusable().clickable(onClick = onClick),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(Modifier.size(50.dp).clip(CircleShape)
            .background(if (focused) palette.focusFill else palette.glass)
            .border(if (focused) 2.dp else 1.dp, if (focused) palette.highlight else palette.line, CircleShape), contentAlignment = Alignment.Center) {
            Text(symbol, color = if (focused) palette.highlight else palette.text, fontSize = 25.sp)
        }
        Spacer(Modifier.height(5.dp))
        Text(label, color = if (focused) palette.text else palette.muted, fontSize = 11.sp,
            maxLines = 1, overflow = TextOverflow.Ellipsis, textAlign = TextAlign.Center)
    }
}

@Composable
private fun TvAppIcon(app: TvApp, modifier: Modifier, tint: Color) {
    val icon = app.iconImage ?: return
    androidx.compose.foundation.Image(icon, null, modifier, contentScale = ContentScale.Fit)
}

@Composable
private fun DrawerGridTile(
    app: TvApp,
    showChevron: Boolean,
    selectedForAction: Boolean,
    requestFocus: Boolean,
    focusRequester: FocusRequester,
    language: String,
    palette: ThemePalette,
    onFocus: (Boolean) -> Unit,
    onOpen: () -> Unit
) {
    var isFocused by remember { mutableStateOf(false) }
    LaunchedEffect(requestFocus) {
        if (requestFocus) {
            withFrameNanos { }
            runCatching { focusRequester.requestFocus() }
        }
    }
    val scale by animateFloatAsState(if (isFocused) 1.055f else 1f, animationSpec = spring(dampingRatio = Spring.DampingRatioNoBouncy, stiffness = Spring.StiffnessMedium), label = "drawerFocus")
    val highlighted = isFocused && !selectedForAction
    val contextualSelection = selectedForAction
    Column(
        Modifier.fillMaxWidth().height(150.dp).graphicsLayer { scaleX = scale; scaleY = scale }.zIndex(if (isFocused) 1f else 0f)
            .semantics(mergeDescendants = true) {
                contentDescription = displayLabel(app, language)
                role = Role.Button
            }
            .focusRequester(focusRequester).onFocusChanged { isFocused = it.isFocused; onFocus(it.isFocused) }
            .registerDpadAction({ if (isFocused) onOpen() }, "drawer app ${app.pkg}").focusable().clickable { onOpen() },
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Row(
            Modifier.fillMaxWidth().height(122.dp).clip(RoundedCornerShape(23.dp))
            .background(when {
                highlighted -> palette.focusFill
                contextualSelection -> palette.glass.copy(alpha = 0.24f)
                else -> palette.glass
            })
            .border(if (highlighted) 3.dp else 1.dp,
                if (highlighted) palette.highlight else palette.line.copy(alpha = if (contextualSelection) 0.4f else 0.58f),
                RoundedCornerShape(23.dp))
                .padding(horizontal = 18.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Box(Modifier.size(76.dp).clip(RoundedCornerShape(18.dp)).background(palette.iconPlate), contentAlignment = Alignment.Center) {
                TvAppIcon(app, Modifier.fillMaxSize().padding(7.dp), palette.text)
            }
            Text(displayLabel(app, language), color = palette.text, fontSize = 16.sp, fontWeight = FontWeight.Medium,
                maxLines = 2, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
        }
        Box(Modifier.height(28.dp), contentAlignment = Alignment.Center) {
            if (showChevron) Text("⌄", color = palette.highlight, fontSize = 25.sp, lineHeight = 25.sp)
        }
    }
}

private enum class DrawerAction { MOVE, HIDE, FAVORITE, UNINSTALL }

@Composable
private fun DrawerActionButton(
    action: DrawerAction,
    description: String,
    selected: Boolean,
    unavailable: Boolean,
    requestFocus: Boolean,
    palette: ThemePalette,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    val requester = remember(action) { FocusRequester() }
    var focused by remember { mutableStateOf(false) }
    val scale by animateFloatAsState(if (focused) 1.035f else 1f, animationSpec = spring(dampingRatio = Spring.DampingRatioNoBouncy, stiffness = Spring.StiffnessMedium), label = "actionFocus")
    LaunchedEffect(requestFocus) {
        if (requestFocus) {
            val requested = runCatching { requester.requestFocus() }.getOrDefault(false)
            if (!requested) {
                withFrameNanos { }
                runCatching { requester.requestFocus() }
            }
        }
    }
    Box(
        modifier.widthIn(min = 170.dp).height(82.dp).graphicsLayer { scaleX = scale; scaleY = scale }.zIndex(if (focused) 1f else 0f)
            .clip(RoundedCornerShape(20.dp)).background(if (focused) palette.focusFill else palette.glass)
            .border(if (focused) 2.5.dp else 1.dp, if (focused) palette.highlight else palette.line, RoundedCornerShape(20.dp))
            .semantics { contentDescription = description }
            .onFocusChanged { focused = it.isFocused; if (it.isFocused) android.util.Log.i("IrisHomeFocus", "action focused $action") }
            .focusRequester(requester).registerDpadAction(onClick, description).focusable().clickable(onClick = onClick),
        contentAlignment = Alignment.CenterStart
    ) {
        Row(Modifier.fillMaxSize().padding(horizontal = 14.dp), verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Canvas(Modifier.size(30.dp)) {
                val c = if (unavailable) palette.muted.copy(alpha = 0.45f) else if (focused) palette.highlight else if (selected) palette.muted else palette.text
                val cx = size.width / 2f
                val cy = size.height / 2f
                when (action) {
                DrawerAction.MOVE -> {
                    drawLine(c, Offset(cx, cy - 10.dp.toPx()), Offset(cx, cy + 10.dp.toPx()), 2.dp.toPx())
                    drawLine(c, Offset(cx - 10.dp.toPx(), cy), Offset(cx + 10.dp.toPx(), cy), 2.dp.toPx())
                    listOf(Offset(cx, cy - 10.dp.toPx()), Offset(cx, cy + 10.dp.toPx()), Offset(cx - 10.dp.toPx(), cy), Offset(cx + 10.dp.toPx(), cy)).forEachIndexed { index, point ->
                        val sign = if (index % 2 == 0) 1f else -1f
                        val vertical = index < 2
                        val tip = if (vertical) Offset(point.x, point.y + sign * 4.dp.toPx()) else Offset(point.x + sign * 4.dp.toPx(), point.y)
                        val side1 = if (vertical) Offset(point.x - 3.dp.toPx(), point.y + sign * 1.dp.toPx()) else Offset(point.x + sign * 1.dp.toPx(), point.y - 3.dp.toPx())
                        val side2 = if (vertical) Offset(point.x + 3.dp.toPx(), point.y + sign * 1.dp.toPx()) else Offset(point.x + sign * 1.dp.toPx(), point.y + 3.dp.toPx())
                        drawLine(c, point, tip, 2.dp.toPx()); drawLine(c, tip, side1, 2.dp.toPx()); drawLine(c, tip, side2, 2.dp.toPx())
                    }
                }
                DrawerAction.HIDE -> {
                    val eye = Path().apply {
                        moveTo(cx - 11.dp.toPx(), cy)
                        quadraticTo(cx, cy - 9.dp.toPx(), cx + 11.dp.toPx(), cy)
                        quadraticTo(cx, cy + 9.dp.toPx(), cx - 11.dp.toPx(), cy)
                        close()
                    }
                    drawPath(eye, c, style = Stroke(width = 2.dp.toPx()))
                    drawCircle(c, 3.dp.toPx(), Offset(cx, cy))
                    drawLine(c, Offset(cx - 11.dp.toPx(), cy + 10.dp.toPx()), Offset(cx + 11.dp.toPx(), cy - 10.dp.toPx()), 2.dp.toPx())
                }
                DrawerAction.FAVORITE -> {
                    val outer = 12.dp.toPx()
                    val inner = outer * 0.43f
                    val star = Path()
                    for (point in 0 until 10) {
                        val radius = if (point % 2 == 0) outer else inner
                        val angle = -PI.toFloat() / 2f + point * PI.toFloat() / 5f
                        val x = cx + cos(angle) * radius
                        val y = cy + sin(angle) * radius
                        if (point == 0) star.moveTo(x, y) else star.lineTo(x, y)
                    }
                    star.close()
                    if (selected) drawPath(star, c) else drawPath(star, c, style = Stroke(width = 1.8.dp.toPx()))
                }
                DrawerAction.UNINSTALL -> {
                    val half = 8.dp.toPx()
                    val top = cy - 6.dp.toPx()
                    drawLine(c, Offset(cx - half, top), Offset(cx + half, top), 2.dp.toPx())
                    drawLine(c, Offset(cx - 4.dp.toPx(), top - 3.dp.toPx()), Offset(cx + 4.dp.toPx(), top - 3.dp.toPx()), 2.dp.toPx())
                    val bin = Path().apply { moveTo(cx - 6.dp.toPx(), top + 2.dp.toPx()); lineTo(cx - 5.dp.toPx(), cy + 10.dp.toPx()); lineTo(cx + 5.dp.toPx(), cy + 10.dp.toPx()); lineTo(cx + 6.dp.toPx(), top + 2.dp.toPx()) }
                    drawPath(bin, c, style = Stroke(width = 2.dp.toPx()))
                    drawLine(c, Offset(cx - 2.dp.toPx(), top + 5.dp.toPx()), Offset(cx - 1.dp.toPx(), cy + 7.dp.toPx()), 1.5.dp.toPx())
                    drawLine(c, Offset(cx + 2.dp.toPx(), top + 5.dp.toPx()), Offset(cx + 1.dp.toPx(), cy + 7.dp.toPx()), 1.5.dp.toPx())
                }
            }
            }
            Text(description, color = if (unavailable) palette.muted else palette.text, fontSize = 16.sp,
                fontWeight = if (focused) FontWeight.SemiBold else FontWeight.Medium, maxLines = 2, overflow = TextOverflow.Ellipsis)
        }
    }
}

@Composable
private fun LauncherSettingsPage(
    language: String,
    palette: ThemePalette,
    category: LauncherSettingsCategory?,
    onOpenCategory: (LauncherSettingsCategory) -> Unit,
    onBack: () -> Unit,
    onLanguageChange: (String) -> Unit,
    interfaceModeId: String,
    onInterfaceModeChange: (String) -> Unit,
    visualStyleId: String,
    onVisualStyleChange: (String) -> Unit,
    accentColorId: String,
    onAccentColorChange: (String) -> Unit,
    dockSizeId: String,
    onDockSizeChange: (String) -> Unit,
    wallpaperMode: WallpaperMode,
    onWallpaperChange: (WallpaperMode) -> Unit,
    ribbonColorId: String,
    onRibbonColorChange: (String) -> Unit,
    photoFiles: List<File>,
    fixedPhotoIndex: Int,
    onChoosePhoto: (Int) -> Unit,
    onOpenPhotoPicker: () -> Unit,
    onOpenFolderPicker: () -> Unit,
    favorites: List<String>,
    apps: List<TvApp>,
    onMoveFavorite: (String, Int) -> Unit,
    onRemoveFavorite: (String) -> Unit,
    resourceWidgets: List<ResourceWidgetType>,
    onAddWidget: (ResourceWidgetType) -> Unit,
    onMoveWidget: (ResourceWidgetType, Int) -> Unit,
    onRemoveWidget: (ResourceWidgetType) -> Unit,
    mediaWidgetEnabled: Boolean,
    onMediaWidgetEnabledChange: (Boolean) -> Unit,
    onOpenUsageAccess: () -> Unit,
    onOpenMediaAccess: () -> Unit,
    wallpaperCount: Int
) {
    val title = when (category) {
        null -> tr(language, "Launcher settings", "Configurações da launcher")
        LauncherSettingsCategory.APPEARANCE -> tr(language, "Appearance", "Aparência")
        LauncherSettingsCategory.BACKGROUND -> tr(language, "Background", "Fundo")
        LauncherSettingsCategory.FAVORITES -> tr(language, "Favorites", "Favoritos")
        LauncherSettingsCategory.WIDGETS -> tr(language, "Home widgets", "Widgets da home")
        LauncherSettingsCategory.APP_USAGE -> tr(language, "Recent apps", "Apps recentes")
        LauncherSettingsCategory.MEDIA -> tr(language, "Media player", "Player de mídia")
        LauncherSettingsCategory.ABOUT -> tr(language, "About Íris Home", "Sobre o Íris Home")
    }
    Column(Modifier.fillMaxSize().padding(horizontal = 44.dp, vertical = 20.dp)) {
        Row(Modifier.fillMaxWidth().height(58.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
            GlassAction(if (category == null) "×" else "←", tr(language, "Back", "Voltar"), Modifier.size(46.dp), palette, action = onBack)
            Column(Modifier.weight(1f)) {
                Text("Íris Home Settings", color = palette.text, fontSize = 29.sp, fontWeight = FontWeight.SemiBold)
                Text(title, color = palette.muted, fontSize = 15.sp)
            }
            Text(tr(language, "English · Português", "English · Português"), color = palette.muted, fontSize = 13.sp)
        }
        Spacer(Modifier.height(12.dp))
        if (category == null) {
            val categories = LauncherSettingsCategory.entries
            androidx.compose.foundation.lazy.grid.LazyVerticalGrid(
                columns = GridCells.Fixed(3),
                modifier = Modifier.fillMaxSize(),
                horizontalArrangement = Arrangement.spacedBy(14.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
                contentPadding = PaddingValues(bottom = 20.dp)
            ) {
                items(categories) { item ->
                    val itemTitle = when (item) {
                        LauncherSettingsCategory.APPEARANCE -> tr(language, "Appearance", "Aparência")
                        LauncherSettingsCategory.BACKGROUND -> tr(language, "Wallpaper & motion", "Fundo e movimento")
                        LauncherSettingsCategory.FAVORITES -> tr(language, "Favorites dock", "Dock de favoritos")
                        LauncherSettingsCategory.WIDGETS -> tr(language, "Home widgets", "Widgets da home")
                        LauncherSettingsCategory.APP_USAGE -> tr(language, "Recent apps", "Apps recentes")
                        LauncherSettingsCategory.MEDIA -> tr(language, "Media player", "Player de mídia")
                        LauncherSettingsCategory.ABOUT -> tr(language, "About", "Sobre")
                    }
                    val symbol = when (item) {
                        LauncherSettingsCategory.APPEARANCE -> "◐"
                        LauncherSettingsCategory.BACKGROUND -> "✦"
                        LauncherSettingsCategory.FAVORITES -> "★"
                        LauncherSettingsCategory.WIDGETS -> "▦"
                        LauncherSettingsCategory.APP_USAGE -> "◷"
                        LauncherSettingsCategory.MEDIA -> "♫"
                        LauncherSettingsCategory.ABOUT -> "ⓘ"
                    }
                    GlassAction(symbol, itemTitle, Modifier.fillMaxWidth().height(86.dp), palette, action = { onOpenCategory(item) })
                }
            }
        } else {
            androidx.compose.foundation.lazy.LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(bottom = 22.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                item {
                    when (category) {
                        LauncherSettingsCategory.APPEARANCE -> {
                            SettingsSection(tr(language, "Interface mode", "Modo da interface"), palette) {
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    listOf(InterfaceMode.AUTO, InterfaceMode.LIGHT, InterfaceMode.DARK).forEach { mode ->
                                        val label = when (mode) {
                                            InterfaceMode.AUTO -> tr(language, "Automatic", "Automático")
                                            InterfaceMode.LIGHT -> tr(language, "Light", "Claro")
                                            InterfaceMode.DARK -> tr(language, "Dark", "Escuro")
                                        }
                                        ChoiceButton(label, interfaceModeId == mode.id, palette) { onInterfaceModeChange(mode.id) }
                                    }
                                }
                            }
                            Spacer(Modifier.height(10.dp))
                            SettingsSection(tr(language, "Visual style", "Estilo visual"), palette) {
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    VisualStyle.entries.forEach { style ->
                                        val description = when (style) {
                                            VisualStyle.GLASS -> tr(language, "Glass · translucent blur", "Vidro · transparência e desfoque")
                                            VisualStyle.SOLID -> tr(language, "Solid · simple transparency", "Sólido · transparência simples")
                                            VisualStyle.LOW_PROFILE -> tr(language, "Low Profile · opaque", "Discreto · sem transparência")
                                        }
                                        ChoiceButton(description, visualStyleId == style.id, palette) { onVisualStyleChange(style.id) }
                                    }
                                }
                            }
                            Spacer(Modifier.height(10.dp))
                            SettingsSection(tr(language, "Accent colour · 16 options", "Cor de destaque · 16 opções"), palette) {
                                androidx.compose.foundation.lazy.grid.LazyVerticalGrid(
                                    columns = GridCells.Fixed(8),
                                    modifier = Modifier.fillMaxWidth().height(100.dp),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalArrangement = Arrangement.spacedBy(7.dp)
                                ) {
                                    items(accentChoices) { choice ->
                                        val colour = choice.color ?: Color(0xFF4CA8E8)
                                        AccentSwatchButton(
                                            colour = colour,
                                            label = tr(language, choice.english, choice.portuguese),
                                            selected = accentColorId == choice.id,
                                            palette = palette,
                                            onClick = { onAccentColorChange(choice.id) }
                                        )
                                    }
                                }
                            }
                            Spacer(Modifier.height(10.dp))
                            SettingsSection(tr(language, "Dock size", "Tamanho da dock"), palette) {
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    DockSize.entries.forEach { size -> DockSizeChoiceButton(size, dockSizeId == size.id, language, palette) { onDockSizeChange(size.id) } }
                                }
                            }
                            Spacer(Modifier.height(10.dp))
                            SettingsSection(tr(language, "Language", "Idioma"), palette) {
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    ChoiceButton("English", language == "en", palette) { onLanguageChange("en") }
                                    ChoiceButton("Português", language == "pt", palette) { onLanguageChange("pt") }
                                }
                            }
                        }
                        LauncherSettingsCategory.BACKGROUND -> {
                            SettingsSection(tr(language, "Wallpaper style", "Estilo do fundo"), palette) {
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    WallpaperMode.entries.forEach { mode ->
                                        val label = when (mode) {
                                            WallpaperMode.STATIC -> tr(language, "Static", "Estático")
                                            WallpaperMode.DAILY_PHOTO -> tr(language, "Daily photos", "Fotos diárias")
                                            WallpaperMode.FIXED_PHOTO -> tr(language, "Fixed photo", "Foto fixa")
                                            WallpaperMode.RIBBONS -> tr(language, "Crossing ribbons", "Ondas cruzadas")
                                            WallpaperMode.STARS -> tr(language, "Pulsing stars", "Estrelas pulsantes")
                                        }
                                        ChoiceButton(label, wallpaperMode == mode, palette) {
                                            if (mode == WallpaperMode.FIXED_PHOTO) onOpenPhotoPicker() else onWallpaperChange(mode)
                                        }
                                    }
                                }
                            }
                            if (wallpaperMode == WallpaperMode.RIBBONS) {
                                Spacer(Modifier.height(10.dp))
                                SettingsSection(tr(language, "Ribbon colour", "Cor das ondas"), palette) {
                                    Row(horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                                        ribbonColorChoices.forEach { choice ->
                                            RibbonColorChoiceButton(choice, ribbonColorId == choice.id, language, palette) { onRibbonColorChange(choice.id) }
                                        }
                                    }
                                }
                            }
                            Spacer(Modifier.height(10.dp))
                            SettingsSection(tr(language, "Your photos", "Suas fotos"), palette) {
                                Text(tr(language, "$wallpaperCount photos available on this device.", "$wallpaperCount fotos disponíveis neste aparelho."), color = palette.muted, fontSize = 14.sp)
                                Spacer(Modifier.height(8.dp))
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    GlassAction("▧", tr(language, "Choose a photo", "Escolher uma foto"), Modifier.height(46.dp).width(200.dp), palette, action = onOpenPhotoPicker)
                                    GlassAction("＋", tr(language, "Open a folder…", "Abrir uma pasta…"), Modifier.height(46.dp).width(210.dp), palette, action = onOpenFolderPicker)
                                }
                                Text(tr(language, "Photos from your selected folder are copied into Íris Home's private storage.", "As fotos da pasta selecionada são copiadas para o armazenamento privado do Íris Home."), color = palette.muted, fontSize = 12.sp)
                            }
                        }
                        LauncherSettingsCategory.FAVORITES -> {
                            SettingsSection(tr(language, "Favorite dock order", "Ordem da dock de favoritos"), palette) {
                                if (favorites.isEmpty()) Text(tr(language, "No favorites yet. Add an app from the app grid.", "Ainda sem favoritos. Adicione um app pela grade."), color = palette.muted, fontSize = 14.sp)
                                favorites.forEachIndexed { index, pkg ->
                                    val app = apps.firstOrNull { it.pkg == pkg } ?: return@forEachIndexed
                                    Row(Modifier.fillMaxWidth().padding(vertical = 4.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        app.iconImage?.let { Image(it, null, Modifier.size(42.dp), contentScale = ContentScale.Fit) }
                                        Text(displayLabel(app, language), color = palette.text, fontSize = 15.sp, modifier = Modifier.weight(1f), maxLines = 1, overflow = TextOverflow.Ellipsis)
                                        GlassAction("↑", tr(language, "Move up", "Mover para cima"), Modifier.size(38.dp), palette) { onMoveFavorite(pkg, -1) }
                                        GlassAction("↓", tr(language, "Move down", "Mover para baixo"), Modifier.size(38.dp), palette) { onMoveFavorite(pkg, 1) }
                                        GlassAction("×", tr(language, "Remove favorite", "Remover favorito"), Modifier.size(38.dp), palette) { onRemoveFavorite(pkg) }
                                    }
                                }
                            }
                        }
                        LauncherSettingsCategory.WIDGETS -> {
                            SettingsSection(tr(language, "Home placement preview", "Prévia das posições na home"), palette) {
                                Text(tr(language, "Empty positions appear only while configuring widgets.", "As posições vazias aparecem somente ao configurar widgets."), color = palette.muted, fontSize = 13.sp)
                                Spacer(Modifier.height(8.dp))
                                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    repeat(3) { index ->
                                        val type = resourceWidgets.getOrNull(index)
                                        Column(Modifier.weight(1f).height(76.dp).clip(RoundedCornerShape(12.dp))
                                            .background(palette.glass).border(1.dp, palette.line, RoundedCornerShape(12.dp)).padding(10.dp),
                                            verticalArrangement = Arrangement.Center) {
                                            Text(type?.let { if (language == "pt") it.portuguese else it.english } ?: tr(language, "Empty position", "Posição vazia"), color = type?.let { palette.text } ?: palette.muted, fontSize = 14.sp)
                                            if (type != null) Text(tr(language, "Position ${index + 1}", "Posição ${index + 1}"), color = palette.muted, fontSize = 11.sp)
                                        }
                                    }
                                }
                                Spacer(Modifier.height(12.dp))
                                resourceWidgets.forEachIndexed { index, type ->
                                    Row(Modifier.fillMaxWidth().padding(vertical = 3.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        Text(if (language == "pt") type.portuguese else type.english, color = palette.text, fontSize = 15.sp, modifier = Modifier.weight(1f))
                                        GlassAction("↑", tr(language, "Move up", "Mover para cima"), Modifier.size(36.dp), palette) { onMoveWidget(type, -1) }
                                        GlassAction("↓", tr(language, "Move down", "Mover para baixo"), Modifier.size(36.dp), palette) { onMoveWidget(type, 1) }
                                        GlassAction("×", tr(language, "Remove widget", "Remover widget"), Modifier.size(36.dp), palette) { onRemoveWidget(type) }
                                    }
                                }
                                val available = ResourceWidgetType.entries.filterNot { it in resourceWidgets }
                                if (available.isNotEmpty()) {
                                    Spacer(Modifier.height(8.dp))
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        available.forEach { type ->
                                            GlassAction("＋", tr(language, "Add ${type.english}", "Adicionar ${type.portuguese}"), Modifier.height(42.dp).width(170.dp), palette) { onAddWidget(type) }
                                        }
                                    }
                                }
                            }
                        }
                        LauncherSettingsCategory.APP_USAGE -> {
                            val enabled = hasUsageAccess(LocalContext.current)
                            SettingsSection(tr(language, "System-wide recent apps", "Apps recentes do sistema"), palette) {
                                Text(
                                    if (enabled) tr(language, "Usage access is enabled. Íris reads app usage locally to build the recent row.", "Acesso ao uso ativado. O Íris consulta o uso localmente para montar a linha de recentes.")
                                    else tr(language, "Enable Usage Access to include apps opened outside Íris Home.", "Ative o Acesso ao uso para incluir apps abertos fora do Íris Home."),
                                    color = palette.muted, fontSize = 14.sp
                                )
                                Spacer(Modifier.height(8.dp))
                                GlassAction("↗", tr(language, "Open Usage Access settings", "Abrir configurações de Acesso ao uso"), Modifier.height(46.dp).width(300.dp), palette, action = onOpenUsageAccess)
                            }
                        }
                        LauncherSettingsCategory.MEDIA -> {
                            val enabled = hasMediaListenerAccess(LocalContext.current)
                            SettingsSection(tr(language, "Mini media player", "Mini player de mídia"), palette) {
                                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                                    Text(tr(language, "Show the player on the home screen", "Mostrar o player na tela inicial"), color = palette.text, fontSize = 15.sp, modifier = Modifier.weight(1f))
                                    ChoiceButton(tr(language, "On", "Ligado"), mediaWidgetEnabled, palette) { onMediaWidgetEnabledChange(true) }
                                    Spacer(Modifier.width(6.dp))
                                    ChoiceButton(tr(language, "Off", "Desligado"), !mediaWidgetEnabled, palette) { onMediaWidgetEnabledChange(false) }
                                }
                                Spacer(Modifier.height(8.dp))
                                Text(if (enabled) tr(language, "Media access is enabled.", "Acesso à mídia ativado.") else tr(language, "Allow Notification Access so Íris can read the active media session and send playback controls.", "Permita Acesso a notificações para o Íris ler a sessão de mídia e enviar os controles de reprodução."), color = palette.muted, fontSize = 14.sp)
                                Spacer(Modifier.height(8.dp))
                                GlassAction("↗", tr(language, "Open Notification Access settings", "Abrir configurações de Acesso a notificações"), Modifier.height(46.dp).width(320.dp), palette, action = onOpenMediaAccess)
                            }
                        }
                        LauncherSettingsCategory.ABOUT -> {
                            SettingsSection(tr(language, "Íris Home", "Íris Home"), palette) {
                                Text(tr(language, "Version 1.6.8 · Built for Android TV and keyboard navigation.", "Versão 1.6.8 · Feito para Android TV e navegação por teclado."), color = palette.muted, fontSize = 14.sp)
                                Text(tr(language, "Apps from Google Play and other stores are managed by Android.", "Apps da Play Store e de outras lojas são gerenciados pelo Android."), color = palette.muted, fontSize = 13.sp)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SettingsSection(title: String, palette: ThemePalette, content: @Composable ColumnScope.() -> Unit) {
    Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(18.dp)).background(palette.glass)
        .border(1.dp, palette.line, RoundedCornerShape(18.dp)).padding(14.dp)) {
        Text(title, color = palette.text, fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
        Spacer(Modifier.height(8.dp))
        content()
    }
}

@Composable
private fun AccentSwatchButton(colour: Color, label: String, selected: Boolean, palette: ThemePalette, onClick: () -> Unit) {
    var focused by remember { mutableStateOf(false) }
    val scale by animateFloatAsState(if (focused) 1.12f else 1f, animationSpec = spring(dampingRatio = Spring.DampingRatioNoBouncy, stiffness = Spring.StiffnessMediumLow), label = "accentSwatch")
    Box(Modifier.size(42.dp).graphicsLayer { scaleX = scale; scaleY = scale }.zIndex(if (focused) 1f else 0f)
        .clip(CircleShape).background(colour).border(if (selected || focused) 3.dp else 1.dp,
            if (selected || focused) palette.text else palette.line, CircleShape)
        .semantics { contentDescription = label }
        .registerDpadAction(onClick, label).onFocusChanged { focused = it.isFocused }.focusable().clickable(onClick = onClick),
        contentAlignment = Alignment.Center) {
        if (selected) Text("✓", color = Color.White, fontSize = 18.sp, fontWeight = FontWeight.Bold)
    }
}

@Composable
private fun FixedPhotoPickerOverlay(
    selectedIndex: Int,
    photoFiles: List<File>,
    language: String,
    palette: ThemePalette,
    onImportFolder: () -> Unit,
    onChoose: (Int) -> Unit
) {
    val requesters = remember(photoFiles.size) { List(photoFiles.size) { FocusRequester() } }
    LaunchedEffect(selectedIndex) {
        withFrameNanos { }
        requesters.getOrNull(selectedIndex.coerceIn(0, (requesters.lastIndex).coerceAtLeast(0)))?.requestFocus()
    }
    val pickerSurface = if (palette.light) Color(0xF3F6FAFF) else Color(0xF10B1428)
    Box(Modifier.fillMaxSize().background(Color(0xCC030711)).pointerInput(Unit) { detectTapGestures(onTap = { }) }
        .focusProperties { canFocus = true }, contentAlignment = Alignment.Center) {
        Column(Modifier.fillMaxWidth(0.92f).clip(RoundedCornerShape(26.dp)).background(pickerSurface)
            .border(1.dp, palette.line, RoundedCornerShape(26.dp)).padding(horizontal = 28.dp, vertical = 22.dp)) {
            Text(tr(language, "Choose a fixed photo", "Escolha uma foto fixa"), color = palette.text, fontSize = 28.sp, fontWeight = FontWeight.SemiBold)
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Text(tr(language, "Select a photo. Press OK to use it.", "Selecione uma foto e pressione OK para usá-la."), color = palette.muted, fontSize = 15.sp, modifier = Modifier.weight(1f))
                GlassAction(tr(language, "Open folder…", "Abrir pasta…"), tr(language, "Add photos from a folder", "Adicionar fotos de uma pasta"), Modifier.height(42.dp).width(170.dp), palette, action = onImportFolder)
            }
            Spacer(Modifier.height(16.dp))
            LazyVerticalGrid(
                columns = GridCells.Fixed(5),
                modifier = Modifier.fillMaxWidth().height(316.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                contentPadding = PaddingValues(8.dp)
            ) {
                items(photoFiles.size) { index ->
                    FixedPhotoGridTile(
                        index = index,
                        file = photoFiles[index],
                        selected = selectedIndex == index,
                        focusRequester = requesters[index],
                        palette = palette,
                        language = language,
                        onChoose = { onChoose(index) }
                    )
                }
            }
            Spacer(Modifier.height(8.dp))
            Text(tr(language, "← / → / ↑ / ↓ browse     OK use photo     Back cancel", "← / → / ↑ / ↓ navegar     OK usar foto     Voltar cancelar"),
                color = palette.muted, fontSize = 14.sp, modifier = Modifier.align(Alignment.CenterHorizontally))
        }
    }
}

@Composable
private fun FixedPhotoGridTile(index: Int, file: File, selected: Boolean, focusRequester: FocusRequester,
    palette: ThemePalette, language: String, onChoose: () -> Unit) {
    val bitmap by produceState<android.graphics.Bitmap?>(initialValue = null, file.absolutePath) {
        value = withContext(Dispatchers.IO) { if (file.isFile) WallpaperThumbnailCache.load(file.absolutePath) else null }
    }
    val image = remember(bitmap) { bitmap?.asImageBitmap() }
    var focused by remember { mutableStateOf(false) }
    val scale by animateFloatAsState(if (focused) 1.065f else 1f,
        animationSpec = spring(dampingRatio = Spring.DampingRatioNoBouncy, stiffness = Spring.StiffnessMedium), label = "photoTileFocus")
    Box(Modifier.fillMaxWidth().height(128.dp).graphicsLayer { scaleX = scale; scaleY = scale }.zIndex(if (focused) 1f else 0f)
        .focusRequester(focusRequester).clip(RoundedCornerShape(14.dp)).background(palette.glass)
        .border(if (focused) 3.dp else 1.dp, if (focused) palette.highlight else palette.line, RoundedCornerShape(14.dp))
        .onFocusChanged { focused = it.isFocused }.registerDpadAction(onChoose, "photo ${index + 1}").focusable().clickable(onClick = onChoose),
        contentAlignment = Alignment.Center) {
        if (image != null) Image(image, null, Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
        else Text("${index + 1}", color = palette.muted, fontSize = 22.sp)
        Box(Modifier.align(Alignment.BottomStart).fillMaxWidth().height(30.dp).background(Color.Black.copy(alpha = 0.48f)))
        Text(tr(language, "Photo ${index + 1}", "Foto ${index + 1}"), color = Color.White, fontSize = 13.sp,
            modifier = Modifier.align(Alignment.BottomStart).padding(start = 10.dp, bottom = 6.dp))
        if (selected) Box(Modifier.align(Alignment.TopEnd).padding(7.dp).size(22.dp).clip(CircleShape)
            .background(Color.Black.copy(alpha = 0.55f)), contentAlignment = Alignment.Center) {
            Text("✓", color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.Bold)
        }
    }
}

@Composable
private fun SettingCard(title: String, modifier: Modifier = Modifier, palette: ThemePalette, content: @Composable RowScope.() -> Unit) {
    Column(modifier.clip(RoundedCornerShape(18.dp)).background(palette.glass).border(1.dp, palette.line, RoundedCornerShape(18.dp)).padding(12.dp)) {
        Text(title, color = palette.text, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
        Spacer(Modifier.height(8.dp))
        Row(content = content)
    }
}

@Composable
private fun ChoiceButton(label: String, selected: Boolean, palette: ThemePalette, focusRequester: FocusRequester? = null, onClick: () -> Unit) {
    var focused by remember { mutableStateOf(false) }
    val scale by animateFloatAsState(if (focused) 1.065f else 1f, animationSpec = spring(dampingRatio = Spring.DampingRatioNoBouncy, stiffness = Spring.StiffnessMedium), label = "choiceFocus")
    Row(Modifier.then(focusRequester?.let { Modifier.focusRequester(it) } ?: Modifier)
        .graphicsLayer { scaleX = scale; scaleY = scale }.zIndex(if (focused) 1f else 0f)
        .clip(RoundedCornerShape(12.dp)).background(if (focused) palette.focusFill else palette.glass)
        .border(if (focused) 2.5.dp else 1.dp, if (focused) palette.highlight else palette.line, RoundedCornerShape(12.dp))
        .registerDpadAction(onClick, label).onFocusChanged { focused = it.isFocused }.focusable().clickable { onClick() }
        .padding(horizontal = 12.dp, vertical = 9.dp), horizontalArrangement = Arrangement.spacedBy(7.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(label, color = palette.text, fontSize = 14.sp, maxLines = 1)
        if (selected) Text("✓", color = palette.muted, fontSize = 13.sp, fontWeight = FontWeight.Bold)
    }
}

@Composable
private fun AccentChoiceButton(choice: AccentChoice, label: String, selected: Boolean, swatch: Color, palette: ThemePalette, onClick: () -> Unit) {
    var focused by remember { mutableStateOf(false) }
    val scale by animateFloatAsState(if (focused) 1.06f else 1f, animationSpec = spring(dampingRatio = Spring.DampingRatioNoBouncy), label = "accentFocus")
    Row(
        Modifier.height(36.dp).graphicsLayer { scaleX = scale; scaleY = scale }.zIndex(if (focused) 1f else 0f).clip(RoundedCornerShape(12.dp))
            .background(if (focused) palette.focusFill else palette.glass)
            .border(if (focused) 2.5.dp else 1.dp, if (focused) palette.highlight else palette.line, RoundedCornerShape(12.dp))
            .semantics { contentDescription = label }
            .registerDpadAction(onClick, label).onFocusChanged { focused = it.isFocused }.focusable().clickable(onClick = onClick)
            .padding(horizontal = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Box(Modifier.size(13.dp).clip(CircleShape).background(swatch).border(1.dp, palette.line, CircleShape))
        Text(label, color = palette.text, fontSize = 12.sp, maxLines = 1)
        if (selected) Text("✓", color = palette.muted, fontSize = 11.sp, fontWeight = FontWeight.Bold)
    }
}

@Composable
private fun RibbonColorChoiceButton(choice: RibbonColorChoice, selected: Boolean, language: String, palette: ThemePalette, onClick: () -> Unit) {
    var focused by remember { mutableStateOf(false) }
    val scale by animateFloatAsState(if (focused) 1.06f else 1f, animationSpec = spring(dampingRatio = Spring.DampingRatioNoBouncy), label = "ribbonFocus")
    Row(
        Modifier.height(36.dp).graphicsLayer { scaleX = scale; scaleY = scale }.zIndex(if (focused) 1f else 0f).clip(RoundedCornerShape(12.dp))
            .background(if (focused) palette.focusFill else palette.glass)
            .border(if (focused) 2.5.dp else 1.dp, if (focused) palette.highlight else palette.line, RoundedCornerShape(12.dp))
            .registerDpadAction(onClick, tr(language, choice.english, choice.portuguese)).onFocusChanged { focused = it.isFocused }.focusable().clickable(onClick = onClick)
            .padding(horizontal = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        Canvas(Modifier.size(16.dp)) {
            drawCircle(choice.color, radius = size.minDimension * 0.42f)
            drawLine(choice.color.copy(alpha = 0.55f), Offset(0f, size.height * 0.8f), Offset(size.width, size.height * 0.2f), strokeWidth = 2.dp.toPx())
        }
        Text(tr(language, choice.english, choice.portuguese), color = palette.text, fontSize = 12.sp)
        if (selected) Text("✓", color = palette.muted, fontSize = 10.sp, fontWeight = FontWeight.Bold)
    }
}

@Composable
private fun DockSizeChoiceButton(size: DockSize, selected: Boolean, language: String, palette: ThemePalette, onClick: () -> Unit) {
    var focused by remember { mutableStateOf(false) }
    val scale by animateFloatAsState(if (focused) 1.06f else 1f, animationSpec = spring(dampingRatio = Spring.DampingRatioNoBouncy), label = "dockSizeFocus")
    val label = when (size) {
        DockSize.SMALL -> tr(language, "Small", "Pequeno")
        DockSize.MEDIUM -> tr(language, "Medium", "Médio")
        DockSize.LARGE -> tr(language, "Large", "Grande")
    }
    Column(
        Modifier.width(116.dp).height(58.dp).graphicsLayer { scaleX = scale; scaleY = scale }.zIndex(if (focused) 1f else 0f).clip(RoundedCornerShape(12.dp))
            .background(if (focused) palette.focusFill else palette.glass)
            .border(if (focused) 2.5.dp else 1.dp, if (focused) palette.highlight else palette.line, RoundedCornerShape(12.dp))
            .registerDpadAction(onClick, label).onFocusChanged { focused = it.isFocused }.focusable().clickable(onClick = onClick)
            .padding(horizontal = 8.dp, vertical = 5.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Row(horizontalArrangement = Arrangement.spacedBy(4.dp), verticalAlignment = Alignment.CenterVertically) {
            repeat(3) {
                val dimension = (14 + it * 4).dp * size.factor
                Box(Modifier.size(dimension).clip(RoundedCornerShape(5.dp)).background(palette.iconPlate)
                    .border(1.dp, palette.line, RoundedCornerShape(5.dp)))
            }
        }
        Text(label, color = palette.text, fontSize = 11.sp)
        if (selected) Text("✓", color = palette.muted, fontSize = 9.sp, fontWeight = FontWeight.Bold)
    }
}

@Composable
private fun GlassAction(
    text: String,
    description: String,
    modifier: Modifier = Modifier,
    palette: ThemePalette,
    focusRequester: FocusRequester? = null,
    onPreviewKeyEvent: (androidx.compose.ui.input.key.KeyEvent) -> Boolean = { false },
    action: () -> Unit
) {
    var focused by remember { mutableStateOf(false) }
    val scale by animateFloatAsState(if (focused) 1.09f else 1f, animationSpec = spring(dampingRatio = Spring.DampingRatioNoBouncy, stiffness = Spring.StiffnessMedium), label = "glassActionFocus")
    val focusModifier = if (focusRequester != null) Modifier.focusRequester(focusRequester) else Modifier
    Box(modifier.then(focusModifier).graphicsLayer { scaleX = scale; scaleY = scale }.zIndex(if (focused) 1f else 0f)
        .onPreviewKeyEvent(onPreviewKeyEvent).clip(CircleShape).background(if (focused) palette.focusFill else palette.glass).border(if (focused) 2.5.dp else 1.dp, if (focused) palette.highlight else palette.line, CircleShape)
        .semantics { contentDescription = description }
        .registerDpadAction(action, description).onFocusChanged { focused = it.isFocused }.focusable().clickable { action() }, contentAlignment = Alignment.Center) {
        Text(text, color = if (focused) palette.highlight else palette.text, fontSize = if (text.length > 2) 13.sp else 23.sp, maxLines = 1, modifier = Modifier.padding(horizontal = 8.dp))
    }
}

private fun isProtectedSystemApp(context: android.content.Context, app: TvApp): Boolean {
    if (app.pkg == "com.android.tv.settings") return true
    val flags = runCatching { context.packageManager.getApplicationInfo(app.pkg, 0).flags }.getOrNull()
        ?: return true
    return flags and android.content.pm.ApplicationInfo.FLAG_SYSTEM != 0
}

private fun requestUninstall(context: android.content.Context, app: TvApp, language: String) {
    if (isProtectedSystemApp(context, app)) {
        android.widget.Toast.makeText(context,
            tr(language, "Uninstall unavailable for this protected system app", "Desinstalação indisponível para este app protegido do sistema"),
            android.widget.Toast.LENGTH_SHORT).show()
        return
    }
    val uninstallIntent = Intent(Intent.ACTION_DELETE, Uri.parse("package:${app.pkg}"))
    runCatching { context.startActivity(uninstallIntent) }.onFailure {
        android.widget.Toast.makeText(context,
            tr(language, "Android could not open the uninstall confirmation", "O Android não conseguiu abrir a confirmação de desinstalação"),
            android.widget.Toast.LENGTH_SHORT).show()
    }
}

private fun launch(context: android.content.Context, app: TvApp) {
    if (app.pkg == IRIS_SETTINGS_PACKAGE) return
    val prefs = context.getSharedPreferences("launcher", 0)
    val oldRecent = prefs.getString("recent_packages", "").orEmpty().split('|').filter(String::isNotBlank)
    prefs.edit().putString("recent_packages", (listOf(app.pkg) + oldRecent.filterNot { it == app.pkg }).take(20).joinToString("|")).apply()
    if (app.pkg == "com.android.tv.settings") {
        openSettings(context)
        return
    }
    runCatching { context.startActivity(app.launchIntent) }
}

private fun openSettings(context: android.content.Context) {
    val settingsIntent = Intent(Settings.ACTION_SETTINGS)
    if (runCatching { context.startActivity(settingsIntent) }.isSuccess) return

    val validatedTvSettings = ComponentName("com.android.tv.settings", "com.android.tv.settings.MainSettings")
    val tvSettingsIntent = Intent(Intent.ACTION_MAIN)
        .addCategory(Intent.CATEGORY_LEANBACK_LAUNCHER)
        .setComponent(validatedTvSettings)
    runCatching { context.startActivity(tvSettingsIntent) }
}

private fun <K, V : Any> List<V>.groupByNotNull(keySelector: (V) -> K?): Map<K, List<V>> =
    filter { keySelector(it) != null }.groupBy { keySelector(it)!! }

private fun android.graphics.drawable.Drawable.toBitmapImage(): androidx.compose.ui.graphics.ImageBitmap {
    val width = 128
    val height = 128
    val bitmap = android.graphics.Bitmap.createBitmap(width, height, android.graphics.Bitmap.Config.ARGB_8888)
    draw(android.graphics.Canvas(bitmap).also { setBounds(0, 0, width, height) })
    return bitmap.asImageBitmap()
}
