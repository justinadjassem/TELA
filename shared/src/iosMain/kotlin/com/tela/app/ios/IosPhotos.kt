package com.tela.app.ios

import androidx.compose.ui.graphics.ImageBitmap
import com.tela.app.photos.PhotoStore
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlin.coroutines.resume

/** Appareil photo de l'iPhone (en Swift) : enregistre une photo réduite et renvoie son nom. */
interface PhotoBackend {
    fun takePhoto(onDone: (String?) -> Unit)
}

/**
 * [PhotoStore] sur iPhone. Les photos restent sur le téléphone ; l'interface SwiftUI les affiche
 * elle-même à partir de leur nom ([load] ne sert qu'aux écrans Compose).
 */
class IosPhotoStore(private val backend: PhotoBackend) : PhotoStore {
    override val available: Boolean = true
    override suspend fun takePhoto(): String? = suspendCancellableCoroutine { c -> backend.takePhoto { if (c.isActive) c.resume(it) } }
    override suspend fun load(id: String, maxSize: Int): ImageBitmap? = null
}
