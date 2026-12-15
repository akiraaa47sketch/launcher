package io.github.akiraaa47sketch.launcher.data

import android.app.WallpaperManager
import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.ImageDecoder
import android.net.Uri
import android.os.Build
import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import io.github.akiraaa47sketch.launcher.R
import io.github.akiraaa47sketch.launcher.util.Blur
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import kotlin.math.max
import kotlin.math.roundToInt

@Immutable
class Wallpaper(val sharp: ImageBitmap, val blurred: ImageBitmap, internal val source: Bitmap)

/**
 * The launcher draws its own wallpaper (and a blurred copy of it for the glass),
 * so the glass always lines up with what is behind it.
 */
class WallpaperRepository(private val context: Context) {

    private val customFile = File(context.filesDir, "wallpaper_custom.jpg")
    private val _wallpaper = MutableStateFlow<Wallpaper?>(null)
    val wallpaper: StateFlow<Wallpaper?> = _wallpaper.asStateFlow()

    val hasCustom: Boolean get() = customFile.exists()

    suspend fun load() = withContext(Dispatchers.Default) {
        val bitmap = (if (customFile.exists()) decodeFile(customFile) else null) ?: decodeDefault()
        _wallpaper.value = Wallpaper(
            sharp = bitmap.asImageBitmap(),
            blurred = Blur.blurred(bitmap).asImageBitmap(),
            source = bitmap,
        )
    }

    /** Copies the picked picture into the app (scaled to the screen) and shows it. */
    suspend fun setCustom(uri: Uri): Boolean = withContext(Dispatchers.IO) {
        val bitmap = runCatching { decodeUri(uri) }.getOrNull() ?: return@withContext false
        FileOutputStream(customFile).use { bitmap.compress(Bitmap.CompressFormat.JPEG, 92, it) }
        load()
        true
    }

    suspend fun resetToDefault() {
        customFile.delete()
        load()
    }

    /** Also uses the current picture as the system (and lock screen) wallpaper. */
    suspend fun applyToSystem(): Boolean = withContext(Dispatchers.IO) {
        val bitmap = _wallpaper.value?.source ?: return@withContext false
        runCatching { WallpaperManager.getInstance(context).setBitmap(bitmap) }.isSuccess
    }

    private fun screenLongSide(): Int {
        val dm = context.resources.displayMetrics
        return max(dm.widthPixels, dm.heightPixels).coerceAtLeast(1280)
    }

    private fun decodeDefault(): Bitmap {
        val options = BitmapFactory.Options().apply { inScaled = false }
        return BitmapFactory.decodeResource(context.resources, R.drawable.wallpaper_default, options)
    }

    private fun decodeFile(file: File): Bitmap? = runCatching {
        BitmapFactory.decodeFile(file.absolutePath)
    }.getOrNull()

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
}
