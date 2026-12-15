package com.tela.app

import android.app.Activity
import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.net.Uri
import android.util.LruCache
import androidx.activity.ComponentActivity
import androidx.activity.result.ActivityResultLauncher
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.core.content.FileProvider
import androidx.exifinterface.media.ExifInterface
import com.tela.app.photos.PhotoStore
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import java.io.File
import java.util.UUID
import java.util.concurrent.atomic.AtomicInteger
import kotlin.coroutines.resume
import kotlin.math.max

/**
 * Photos enregistrées dans le stockage privé de l'app (files/photos), réduites à 1600 px et
 * compressées : environ 300 Ko par photo. Elles disparaissent si l'app est désinstallée.
 */
class AndroidPhotoStore(
    private val context: Context,
    private val currentActivity: () -> Activity?,
) : PhotoStore {
    override val available: Boolean = true

    private val dir = File(context.filesDir, "photos").apply { mkdirs() }
    private val requestCount = AtomicInteger()
    private val cache = object : LruCache<String, ImageBitmap>(24 * 1024 * 1024) {
        override fun sizeOf(key: String, value: ImageBitmap) = value.width * value.height * 4
    }

    override suspend fun takePhoto(): String? {
        val activity = currentActivity() as? ComponentActivity ?: return null
        val shot = File(context.cacheDir, "camera").apply { mkdirs() }.let { File(it, "capture.jpg") }
        shot.delete()
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.photos", shot)
        val taken = suspendCancellableCoroutine { continuation ->
            var launcher: ActivityResultLauncher<Uri>? = null
            launcher = activity.activityResultRegistry.register(
                "tela_photo_${requestCount.incrementAndGet()}",
                ActivityResultContracts.TakePicture(),
            ) { ok ->
                launcher?.unregister()
                if (continuation.isActive) continuation.resume(ok)
            }
            continuation.invokeOnCancellation { launcher.unregister() }
            launcher.launch(uri)
        }
        if (!taken || !shot.exists()) return null
        return withContext(Dispatchers.IO) {
            val id = "${UUID.randomUUID()}.jpg"
            val bitmap = decode(shot, MAX_STORED) ?: return@withContext null
            File(dir, id).outputStream().use { bitmap.compress(Bitmap.CompressFormat.JPEG, 82, it) }
            shot.delete()
            id
        }
    }

    override suspend fun load(id: String, maxSize: Int): ImageBitmap? {
        val key = "$id@$maxSize"
        cache.get(key)?.let { return it }
        return withContext(Dispatchers.IO) {
            val file = File(dir, id)
            if (!file.exists()) return@withContext null
            decode(file, maxSize)?.asImageBitmap()?.also { cache.put(key, it) }
        }
    }

    /** Décode en réduisant à [maxSize] pixels de côté et en redressant selon l'EXIF. */
    private fun decode(file: File, maxSize: Int): Bitmap? {
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeFile(file.path, bounds)
        if (bounds.outWidth <= 0) return null
        var sample = 1
        while (max(bounds.outWidth, bounds.outHeight) / (sample * 2) >= maxSize) sample *= 2
        val raw = BitmapFactory.decodeFile(file.path, BitmapFactory.Options().apply { inSampleSize = sample }) ?: return null
        val scale = maxSize.toFloat() / max(raw.width, raw.height)
        val rotation = when (ExifInterface(file.path).getAttributeInt(ExifInterface.TAG_ORIENTATION, ExifInterface.ORIENTATION_NORMAL)) {
            ExifInterface.ORIENTATION_ROTATE_90 -> 90f
            ExifInterface.ORIENTATION_ROTATE_180 -> 180f
            ExifInterface.ORIENTATION_ROTATE_270 -> 270f
            else -> 0f
        }
        if (scale >= 1f && rotation == 0f) return raw
        val matrix = Matrix().apply {
            if (scale < 1f) postScale(scale, scale)
            if (rotation != 0f) postRotate(rotation)
        }
        return Bitmap.createBitmap(raw, 0, 0, raw.width, raw.height, matrix, true)
    }

    private companion object {
        const val MAX_STORED = 1600
    }
}
