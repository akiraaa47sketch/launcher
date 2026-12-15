package io.github.akiraaa47sketch.launcher.data

import android.Manifest
import android.app.WallpaperManager
import android.content.Context
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.ImageDecoder
import android.graphics.drawable.BitmapDrawable
import android.graphics.drawable.Drawable
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.os.Handler
import android.os.Looper
import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import io.github.akiraaa47sketch.launcher.R
import io.github.akiraaa47sketch.launcher.util.Blur
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

/** Where the wallpaper comes from. */
enum class WallpaperSource { Original, Gallery, System }

@Immutable
class Wallpaper(
    val sharp: ImageBitmap,
    /** A small blurred copy for the glass. */
    val blurred: Bitmap,
    val tone: WallpaperTone,
    val source: WallpaperSource,
    internal val bitmap: Bitmap,
)

/**
 * The launcher draws its own wallpaper (and a blurred copy of it for the glass),
 * so the glass always lines up with what is behind it. The picture is the
 * original purple one, one from the gallery, or the phone's own wallpaper.
 */
class WallpaperRepository(private val context: Context, private val scope: CoroutineScope) {

    private val prefs = context.getSharedPreferences("wallpaper", Context.MODE_PRIVATE)
    private val customFile = File(context.filesDir, "wallpaper_custom.jpg")
    private val manager: WallpaperManager? = runCatching { WallpaperManager.getInstance(context) }.getOrNull()
    private val mutex = Mutex()

    private val _wallpaper = MutableStateFlow<Wallpaper?>(null)
    val wallpaper: StateFlow<Wallpaper?> = _wallpaper.asStateFlow()

    /** Set when the phone's wallpaper was chosen but can't be read (permission, live wallpaper). */
    private val _systemProblem = MutableStateFlow<SystemWallpaperProblem?>(null)
    val systemProblem: StateFlow<SystemWallpaperProblem?> = _systemProblem.asStateFlow()

    var source: WallpaperSource
        get() = prefs.getString("source", null)?.let { runCatching { WallpaperSource.valueOf(it) }.getOrNull() }
            ?: if (customFile.exists()) WallpaperSource.Gallery else WallpaperSource.Original
        private set(value) = prefs.edit().putString("source", value.name).apply()

    val hasGalleryPicture: Boolean get() = customFile.exists()

    private var blur = 0.5f
    private var loadedSignature: String? = null
    private var blurJob: Job? = null

    private val colorsListener = if (Build.VERSION.SDK_INT >= 27) {
        WallpaperManager.OnColorsChangedListener { _, which ->
            if (which and WallpaperManager.FLAG_SYSTEM != 0 && source == WallpaperSource.System) {
                scope.launch { load() }
            }
        }
    } else {
        null
    }

    init {
        val listener = colorsListener
        if (Build.VERSION.SDK_INT >= 27 && listener != null) {
            runCatching { manager?.addOnColorsChangedListener(listener, Handler(Looper.getMainLooper())) }
        }
    }

    fun close() {
        val listener = colorsListener
        if (Build.VERSION.SDK_INT >= 27 && listener != null) {
            runCatching { manager?.removeOnColorsChangedListener(listener) }
        }
    }

    /** Loads the picture of the current [source] (blurred by [blur], 0..1). */
    suspend fun load(blur: Float = this.blur) = mutex.withLock {
        withContext(Dispatchers.Default) {
            this@WallpaperRepository.blur = blur
            val wanted = source
            val bitmap = when (wanted) {
                WallpaperSource.Original -> null
                WallpaperSource.Gallery -> decodeFile(customFile)
                WallpaperSource.System -> readSystem()
            } ?: decodeOriginal()
            val actual = if (bitmap.isOriginal) WallpaperSource.Original else wanted
            publish(bitmap.bitmap, actual, blur)
        }
    }

    private fun publish(bitmap: Bitmap, source: WallpaperSource, blur: Float) {
        _wallpaper.value = Wallpaper(
            sharp = bitmap.asImageBitmap(),
            blurred = blurred(bitmap, blur),
            tone = WallpaperTone.analyze(bitmap),
            source = source,
            bitmap = bitmap,
        )
    }

    /** Re-blurs the current picture (the "blur" slider), a moment after the last change. */
    fun setBlur(value: Float) {
        if (value == blur) return
        blur = value
        blurJob?.cancel()
        blurJob = scope.launch {
            delay(60)
            mutex.withLock {
                withContext(Dispatchers.Default) {
                    val current = _wallpaper.value ?: return@withContext
                    _wallpaper.value = Wallpaper(
                        sharp = current.sharp,
                        blurred = blurred(current.bitmap, value),
                        tone = current.tone,
                        source = current.source,
                        bitmap = current.bitmap,
                    )
                }
            }
        }
    }

    /** Copies the picked picture into the app (scaled to the screen) and shows it. */
    suspend fun setGallery(uri: Uri): Boolean = withContext(Dispatchers.IO) {
        val bitmap = runCatching { decodeUri(uri) }.getOrNull() ?: return@withContext false
        FileOutputStream(customFile).use { bitmap.compress(Bitmap.CompressFormat.JPEG, 92, it) }
        source = WallpaperSource.Gallery
        load()
        true
    }

    suspend fun useOriginal() {
        source = WallpaperSource.Original
        load()
    }

    /** Follows the phone's wallpaper; false if it can't be read yet (see [systemProblem]). */
    suspend fun useSystem(): Boolean {
        source = WallpaperSource.System
        load()
        return _wallpaper.value?.source == WallpaperSource.System
    }

    /** Reloads the phone's wallpaper if it changed while the launcher was away. */
    fun checkSystemChanged() {
        if (source != WallpaperSource.System) return
        if (systemSignature() != loadedSignature || _wallpaper.value?.source != WallpaperSource.System) {
            scope.launch { load() }
        }
    }

    /** Also uses the current picture as the system (and lock screen) wallpaper. */
    suspend fun applyToSystem(): Boolean = withContext(Dispatchers.IO) {
        val bitmap = _wallpaper.value?.bitmap ?: return@withContext false
        runCatching { manager!!.setBitmap(bitmap) }.isSuccess
    }

    /** Whether the launcher may read the phone's wallpaper. */
    fun canReadSystem(): Boolean = when {
        Build.VERSION.SDK_INT >= 33 -> Environment.isExternalStorageManager()
        else -> context.checkSelfPermission(Manifest.permission.READ_EXTERNAL_STORAGE) == PackageManager.PERMISSION_GRANTED
    }

    // -------------------------------------------------------------- decoding

    private class Decoded(val bitmap: Bitmap, val isOriginal: Boolean)

    private fun decodeOriginal(): Decoded {
        val options = BitmapFactory.Options().apply { inScaled = false }
        return Decoded(BitmapFactory.decodeResource(context.resources, R.drawable.wallpaper_default, options), true)
    }

    private fun decodeFile(file: File): Decoded? = runCatching {
        if (!file.exists()) return null
        BitmapFactory.decodeFile(file.absolutePath)?.let { Decoded(it, false) }
    }.getOrNull()

    /** Changes whenever the phone's wallpaper changes. */
    private fun systemSignature(): String {
        val wm = manager ?: return ""
        val id = runCatching { wm.getWallpaperId(WallpaperManager.FLAG_SYSTEM) }.getOrNull()
        val colors = if (Build.VERSION.SDK_INT >= 27) {
            runCatching { wm.getWallpaperColors(WallpaperManager.FLAG_SYSTEM) }.getOrNull()?.let {
                "${it.primaryColor.toArgb()}/${it.secondaryColor?.toArgb()}/${it.tertiaryColor?.toArgb()}"
            }
        } else {
            null
        }
        return "$id/$colors"
    }

    private fun readSystem(): Decoded? {
        val wm = manager ?: return null
        if (Build.VERSION.SDK_INT >= 27 && !canReadSystem()) {
            _systemProblem.value = SystemWallpaperProblem.NeedsPermission
            return null
        }
        val live = runCatching { wm.wallpaperInfo != null }.getOrDefault(false)
        val drawable: Drawable? = try {
            wm.drawable
        } catch (e: SecurityException) {
            _systemProblem.value = SystemWallpaperProblem.NeedsPermission
            return null
        } catch (e: Exception) {
            null
        }
        val bitmap = drawable?.let { runCatching { toScreenBitmap(it) }.getOrNull() }
        if (bitmap == null) {
            _systemProblem.value = SystemWallpaperProblem.Unreadable
            return null
        }
        _systemProblem.value = if (live) SystemWallpaperProblem.Live else null
        loadedSignature = systemSignature()
        return Decoded(bitmap, false)
    }

    /** The wallpaper as a software bitmap no bigger than the screen needs. */
    private fun toScreenBitmap(drawable: Drawable): Bitmap {
        val dm = context.resources.displayMetrics
        val iw = drawable.intrinsicWidth.takeIf { it > 0 } ?: dm.widthPixels
        val ih = drawable.intrinsicHeight.takeIf { it > 0 } ?: dm.heightPixels
        val scale = min(1f, screenLongSide().toFloat() / max(iw, ih))
        val w = (iw * scale).roundToInt().coerceAtLeast(1)
        val h = (ih * scale).roundToInt().coerceAtLeast(1)
        val bitmap = (drawable as? BitmapDrawable)?.bitmap
        if (bitmap != null) {
            val software = if (bitmap.config == Bitmap.Config.ARGB_8888) bitmap
            else bitmap.copy(Bitmap.Config.ARGB_8888, false)
            return if (software.width == w && software.height == h) software
            else Bitmap.createScaledBitmap(software, w, h, true)
        }
        val out = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        drawable.setBounds(0, 0, w, h)
        drawable.draw(Canvas(out))
        return out
    }

    private fun screenLongSide(): Int {
        val dm = context.resources.displayMetrics
        return max(dm.widthPixels, dm.heightPixels).coerceAtLeast(1280)
    }

    private fun decodeUri(uri: Uri): Bitmap? {
        val target = screenLongSide()
        val bitmap = if (Build.VERSION.SDK_INT >= 28) {
            val source = ImageDecoder.createSource(context.contentResolver, uri)
            ImageDecoder.decodeBitmap(source) { decoder, info, _ ->
                val long = max(info.size.width, info.size.height)
                if (long > target) {
                    val scale = target.toFloat() / long
                    decoder.setTargetSize(
                        (info.size.width * scale).roundToInt().coerceAtLeast(1),
                        (info.size.height * scale).roundToInt().coerceAtLeast(1),
                    )
                }
                decoder.allocator = ImageDecoder.ALLOCATOR_SOFTWARE
            }
        } else {
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            context.contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, bounds) }
            var sample = 1
            while (max(bounds.outWidth, bounds.outHeight) / (sample * 2) >= target) sample *= 2
            val options = BitmapFactory.Options().apply { inSampleSize = sample }
            context.contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, options) }
        } ?: return null
        // Ensure a software ARGB bitmap (the blur reads its pixels).
        return if (bitmap.config == Bitmap.Config.ARGB_8888) bitmap
        else bitmap.copy(Bitmap.Config.ARGB_8888, false)
    }

    companion object {
        /**
         * The blurred copy for the glass. [amount] 0..1 (0.5 = original look) is
         * the blur radius in px of a 270 px wide copy, from 1.5 to 10.5; light
         * blurs use a copy twice as big so they stay smooth.
         */
        fun blurred(bitmap: Bitmap, amount: Float): Bitmap {
            val radius = 1.5f + 9f * amount.coerceIn(0f, 1f)
            return if (radius < 3f) {
                Blur.blurred(bitmap, targetWidth = 540, radius = (2f * radius).roundToInt().coerceAtLeast(1))
            } else {
                Blur.blurred(bitmap, targetWidth = 270, radius = radius.roundToInt())
            }
        }
    }
}

enum class SystemWallpaperProblem(val message: String) {
    NeedsPermission("Permita o acesso para usar o papel de parede do celular"),
    Live("Papéis de parede animados não podem ser lidos: usando a imagem parada"),
    Unreadable("Não foi possível ler o papel de parede do celular"),
}
