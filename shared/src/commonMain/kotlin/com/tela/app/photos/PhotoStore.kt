package com.tela.app.photos

import androidx.compose.foundation.Image
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.layout.ContentScale
import org.koin.compose.koinInject

/**
 * Photos de l'atelier (tissus, modèles), enregistrées sur le téléphone uniquement : elles ne
 * sont pas envoyées en ligne. Une photo est désignée par un identifiant (nom de fichier).
 */
interface PhotoStore {
    /** Faux si la plateforme ne sait pas (encore) prendre de photo. */
    val available: Boolean

    /** Ouvre l'appareil photo ; renvoie l'identifiant de la photo enregistrée, ou null si annulé. */
    suspend fun takePhoto(): String?

    /** Charge une photo réduite à [maxSize] pixels de côté ; null si elle n'est pas sur ce téléphone. */
    suspend fun load(id: String, maxSize: Int): ImageBitmap?
}

/** Pas d'appareil photo (iOS en attendant l'étape 11, tests). */
class NoPhotoStore : PhotoStore {
    override val available: Boolean = false
    override suspend fun takePhoto(): String? = null
    override suspend fun load(id: String, maxSize: Int): ImageBitmap? = null
}

/** Affiche une photo du téléphone ; [placeholder] tant qu'elle charge ou si elle est absente. */
@Composable
fun LocalPhoto(
    id: String?,
    modifier: Modifier = Modifier,
    maxSize: Int = 800,
    contentScale: ContentScale = ContentScale.Crop,
    placeholder: @Composable () -> Unit = {},
) {
    val store = koinInject<PhotoStore>()
    val bitmap by produceState<ImageBitmap?>(null, id) { value = id?.let { store.load(it, maxSize) } }
    val image = bitmap
    if (image == null) placeholder() else Image(image, contentDescription = null, modifier = modifier, contentScale = contentScale)
}
