package com.tela.app.ui

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.graphics.vector.rememberVectorPainter
import androidx.compose.ui.unit.dp

/**
 * Icônes au trait de la maquette (page « Composants V2 »). Les tracés sont repris tels quels
 * des exports SVG Figma ; la couleur est appliquée à l'affichage avec [TelaIcon].
 */
object TelaIcons {
    val Orders: ImageVector by lazy {
        strokeIcon(
            "Commandes", 22f, 1.55833f,
            "M6.87492 4.125H15.1249C16.3906 4.125 17.4166 5.15101 17.4166 6.41667V16.5C17.4166 17.7657 16.3906 18.7917 15.1249 18.7917H6.87492C5.60927 18.7917 4.58325 17.7657 4.58325 16.5V6.41667C4.58325 5.15101 5.60927 4.125 6.87492 4.125Z",
            "M8.25 10.5417H13.75M8.25 14.2083H11.9167M8.25 3.20834H13.75V5.95834H8.25V3.20834Z",
        )
    }

    val Clients: ImageVector by lazy {
        strokeIcon(
            "Clients", 22f, 1.55833f,
            "M12.3749 7.33333C12.3749 9.10525 10.9385 10.5417 9.16659 10.5417C7.39467 10.5417 5.95825 9.10525 5.95825 7.33333C5.95825 5.56142 7.39467 4.125 9.16659 4.125C10.9385 4.125 12.3749 5.56142 12.3749 7.33333Z",
            "M3.20825 17.875V16.9583C3.20825 15.9859 3.59456 15.0532 4.28219 14.3656C4.96983 13.678 5.90246 13.2917 6.87492 13.2917H11.4583C12.4307 13.2917 13.3633 13.678 14.051 14.3656C14.7386 15.0532 15.1249 15.9859 15.1249 16.9583V17.875M14.6666 4.39999C15.2346 4.65164 15.7173 5.06278 16.0561 5.58349C16.395 6.1042 16.5753 6.71208 16.5753 7.33333C16.5753 7.95457 16.395 8.56245 16.0561 9.08316C15.7173 9.60387 15.2346 10.015 14.6666 10.2667M18.7916 17.875V16.9583C18.7901 16.2292 18.5713 15.5171 18.1631 14.9129C17.7549 14.3088 17.1758 13.8401 16.4999 13.5667",
        )
    }

    val Templates: ImageVector by lazy {
        strokeIcon(
            "Gabarits", 22f, 1.55833f,
            "M4.125 7.33333H17.875C18.6344 7.33333 19.25 7.94894 19.25 8.70833V13.2917C19.25 14.0511 18.6344 14.6667 17.875 14.6667H4.125C3.36561 14.6667 2.75 14.0511 2.75 13.2917V8.70833C2.75 7.94894 3.36561 7.33333 4.125 7.33333Z",
            "M6.41675 7.33333V10.0833M10.0834 7.33333V11.4583M13.7501 7.33333V10.0833",
        )
    }

    val Settings: ImageVector by lazy {
        strokeIcon(
            "Réglages", 22f, 1.55833f,
            "M3.66675 6.41667H11.9167M16.5001 6.41667H18.3334M3.66675 15.5833H6.41675M11.0001 15.5833H18.3334",
            "M16.5001 6.41667C16.5001 7.68232 15.4741 8.70833 14.2084 8.70833C12.9428 8.70833 11.9167 7.68232 11.9167 6.41667C11.9167 5.15101 12.9428 4.125 14.2084 4.125C15.4741 4.125 16.5001 5.15101 16.5001 6.41667Z",
            "M11.0001 15.5833C11.0001 16.849 9.97407 17.875 8.70841 17.875C7.44276 17.875 6.41675 16.849 6.41675 15.5833C6.41675 14.3177 7.44276 13.2917 8.70841 13.2917C9.97407 13.2917 11.0001 14.3177 11.0001 15.5833Z",
        )
    }

    val Search: ImageVector by lazy {
        strokeIcon(
            "Recherche", 24f, 1.8f,
            "M17.5 11C17.5 14.5899 14.5899 17.5 11 17.5C7.41015 17.5 4.5 14.5899 4.5 11C4.5 7.41015 7.41015 4.5 11 4.5C14.5899 4.5 17.5 7.41015 17.5 11Z",
            "M16 16L20 20",
        )
    }

    // Icônes ci-dessous redessinées d'après les captures de la maquette (Figma indisponible) :
    // même trait arrondi, à vérifier contre les composants quand la maquette sera relisible.

    val SearchSmall: ImageVector by lazy {
        strokeIcon("Recherche/18", 18f, 1.5f, "M13.125 8.25A4.875 4.875 0 1 1 3.375 8.25A4.875 4.875 0 1 1 13.125 8.25Z", "M12 12L15 15")
    }

    val Plus: ImageVector by lazy { strokeIcon("Plus/20", 20f, 1.6f, "M10 4.5V15.5M4.5 10H15.5") }

    val ChevronRight: ImageVector by lazy { strokeIcon("Chevron droit/18", 18f, 1.5f, "M7 4.5L11.5 9L7 13.5") }

    val Check: ImageVector by lazy { strokeIcon("Coche/14", 14f, 1.8f, "M3.5 7.3L5.9 9.6L10.5 4.6") }

    // Icônes de l'accueil (maquette A1 à A3) : repère 24, affichées en 18 ou 20 dp.

    val Bell: ImageVector by lazy {
        strokeIcon("Cloche", 20f, 24f, 1.8f, "M6 8a6 6 0 0 1 12 0c0 7 3 9 3 9H3s3-2 3-9", "M10.3 21a1.94 1.94 0 0 0 3.4 0")
    }

    val Clock: ImageVector by lazy {
        strokeIcon("Horloge", 18f, 24f, 2f, "M12 21a9 9 0 1 0 0-18 9 9 0 0 0 0 18z", "M12 7v5l3 2")
    }

    val Wallet: ImageVector by lazy {
        strokeIcon(
            "Portefeuille", 18f, 24f, 2f,
            "M19 7V4a1 1 0 0 0-1-1H5a2 2 0 0 0 0 4h15a1 1 0 0 1 1 1v4h-3a2 2 0 0 0 0 4h3a1 1 0 0 0 1-1v-2a1 1 0 0 0-1-1",
            "M3 5v14a2 2 0 0 0 2 2h15a1 1 0 0 0 1-1v-4",
        )
    }

    val Scissors: ImageVector by lazy {
        strokeIcon(
            "Ciseaux", 14f, 24f, 2.2f,
            "M6 9a3 3 0 1 0 0-6 3 3 0 0 0 0 6z", "M6 21a3 3 0 1 0 0-6 3 3 0 0 0 0 6z",
            "M20 4L8.12 15.88", "M14.47 14.48L20 20", "M8.12 8.12L12 12",
        )
    }

    val Bag: ImageVector by lazy {
        strokeIcon("Sac", 14f, 24f, 2.2f, "M6 2L3 6v14a2 2 0 0 0 2 2h14a2 2 0 0 0 2-2V6l-3-4z", "M3 6h18", "M16 10a4 4 0 0 1-8 0")
    }

    val TaskSquare: ImageVector by lazy {
        strokeIcon("Tâche", 14f, 24f, 2.2f, "M9 11l3 3L22 4", "M21 12v7a2 2 0 0 1-2 2H5a2 2 0 0 1-2-2V5a2 2 0 0 1 2-2h11")
    }

    val Sun: ImageVector by lazy {
        strokeIcon(
            "Soleil", 18f, 24f, 2f,
            "M12 16a4 4 0 1 0 0-8 4 4 0 0 0 0 8z", "M12 2v2", "M12 20v2", "M4.93 4.93l1.41 1.41", "M17.66 17.66l1.41 1.41",
            "M2 12h2", "M20 12h2", "M6.34 17.66l-1.41 1.41", "M19.07 4.93l-1.41 1.41",
        )
    }

    /** Groupe de personnes (même tracé que l'onglet Clients, en 20). */
    val Group: ImageVector by lazy {
        strokeIcon(
            "Groupe/20", 20f, 22f, 1.55833f,
            "M12.3749 7.33333C12.3749 9.10525 10.9385 10.5417 9.16659 10.5417C7.39467 10.5417 5.95825 9.10525 5.95825 7.33333C5.95825 5.56142 7.39467 4.125 9.16659 4.125C10.9385 4.125 12.3749 5.56142 12.3749 7.33333Z",
            "M3.20825 17.875V16.9583C3.20825 15.9859 3.59456 15.0532 4.28219 14.3656C4.96983 13.678 5.90246 13.2917 6.87492 13.2917H11.4583C12.4307 13.2917 13.3633 13.678 14.051 14.3656C14.7386 15.0532 15.1249 15.9859 15.1249 16.9583V17.875M14.6666 4.39999C15.2346 4.65164 15.7173 5.06278 16.0561 5.58349C16.395 6.1042 16.5753 6.71208 16.5753 7.33333C16.5753 7.95457 16.395 8.56245 16.0561 9.08316C15.7173 9.60387 15.2346 10.015 14.6666 10.2667M18.7916 17.875V16.9583C18.7901 16.2292 18.5713 15.5171 18.1631 14.9129C17.7549 14.3088 17.1758 13.8401 16.4999 13.5667",
        )
    }

    /** Carnet de contacts : carnet à onglets avec une silhouette. */
    val ContactBook: ImageVector by lazy {
        strokeIcon(
            "Carnet de contacts/20", 20f, 24f, 1.8f,
            "M8 3H17A2 2 0 0 1 19 5V19A2 2 0 0 1 17 21H8A2 2 0 0 1 6 19V5A2 2 0 0 1 8 3Z",
            "M4 7.5H6M4 12H6M4 16.5H6",
            "M12.5 11.5A2.25 2.25 0 1 0 12.5 7A2.25 2.25 0 1 0 12.5 11.5Z",
            "M9.25 16.5A3.25 3.25 0 0 1 15.75 16.5",
        )
    }

    val Phone: ImageVector by lazy {
        strokeIcon(
            "Téléphone/18", 18f, 24f, 1.9f,
            "M21 16.4V19.4A2 2 0 0 1 18.82 21.4A19.8 19.8 0 0 1 10.19 18.33A19.5 19.5 0 0 1 4.19 12.33A19.8 19.8 0 0 1 1.12 3.66A2 2 0 0 1 3.11 1.5H6.11A2 2 0 0 1 8.11 3.22C8.24 4.18 8.47 5.12 8.81 6.03A2 2 0 0 1 8.36 8.14L7.09 9.41A16 16 0 0 0 13.09 15.41L14.36 14.14A2 2 0 0 1 16.47 13.69C17.38 14.03 18.32 14.26 19.28 14.39A2 2 0 0 1 21 16.4Z",
        )
    }

    val Pencil: ImageVector by lazy {
        strokeIcon(
            "Crayon/22", 22f, 24f, 1.7f,
            "M16.5 3.5A2.12 2.12 0 0 1 19.5 6.5L7.5 18.5L3.5 19.5L4.5 15.5Z",
            "M14.5 5.5L17.5 8.5",
        )
    }

    /** Accueil : maison au trait, même épaisseur que les autres onglets. */
    val Home: ImageVector by lazy {
        strokeIcon(
            "Accueil/22", 22f, 1.55833f,
            "M3.66675 9.16667L11.0001 3.66667L18.3334 9.16667V17.4167C18.3334 18.1761 17.7178 18.7917 16.9584 18.7917H5.04175C4.28236 18.7917 3.66675 18.1761 3.66675 17.4167V9.16667Z",
            "M8.70825 18.7917V12.8333H13.2916V18.7917",
        )
    }

    /** Retirer de l'équipe : silhouette et « − ». */
    val PersonRemove: ImageVector by lazy {
        strokeIcon(
            "Retirer/22", 22f, 24f, 1.7f,
            "M13 7.5A3.5 3.5 0 1 1 6 7.5A3.5 3.5 0 1 1 13 7.5Z",
            "M3 20V19A5 5 0 0 1 8 14H11A5 5 0 0 1 16 19V20",
            "M17 10.5H22",
        )
    }

    /** Réintégrer : silhouette et flèche de retour. */
    val PersonReturn: ImageVector by lazy {
        strokeIcon(
            "Réintégrer/22", 22f, 24f, 1.7f,
            "M13 7.5A3.5 3.5 0 1 1 6 7.5A3.5 3.5 0 1 1 13 7.5Z",
            "M3 20V19A5 5 0 0 1 8 14H11A5 5 0 0 1 16 19V20",
            "M22 12H17.5M17.5 12L19.5 10M17.5 12L19.5 14",
        )
    }

    /** « − » : retirer un élément d'une liste (rôle). */
    val Minus: ImageVector by lazy { strokeIcon("Moins/20", 20f, 1.6f, "M4.5 10H15.5") }

    /** Cintre (« Photo à venir »). */
    val Hanger: ImageVector by lazy {
        strokeIcon(
            "Cintre/32", 32f, 1.6f,
            "M13.5 10.5A2.5 2.5 0 1 1 16 13V14.6",
            "M16 14.6L4.6 22.2A1.3 1.3 0 0 0 5.3 24.6H26.7A1.3 1.3 0 0 0 27.4 22.2Z",
        )
    }

    val Camera: ImageVector by lazy {
        strokeIcon(
            "Appareil photo/28", 28f, 24f, 1.6f,
            "M4 8.5A2 2 0 0 1 6 6.5H8.2L9.6 4.5H14.4L15.8 6.5H18A2 2 0 0 1 20 8.5V17.5A2 2 0 0 1 18 19.5H6A2 2 0 0 1 4 17.5Z",
            "M15.25 12.75A3.25 3.25 0 1 1 8.75 12.75A3.25 3.25 0 1 1 15.25 12.75Z",
        )
    }

    val Calendar: ImageVector by lazy {
        strokeIcon(
            "Calendrier/15", 15f, 24f, 2f,
            "M5 5H19A2 2 0 0 1 21 7V19A2 2 0 0 1 19 21H5A2 2 0 0 1 3 19V7A2 2 0 0 1 5 5Z",
            "M3 10H21M8 3V7M16 3V7",
        )
    }

    val Backspace: ImageVector by lazy {
        strokeIcon(
            "Effacer/24", 24f, 1.6f,
            "M9 5H20A1 1 0 0 1 21 6V18A1 1 0 0 1 20 19H9L3 12Z",
            "M12 9.5L17 14.5M17 9.5L12 14.5",
        )
    }
}


private fun strokeIcon(name: String, size: Float, strokeWidth: Float, vararg paths: String): ImageVector =
    strokeIcon(name, size, size, strokeWidth, *paths)

/** [viewport] : taille du repère des tracés ; l'icône s'affiche en [size] dp. */
private fun strokeIcon(name: String, size: Float, viewport: Float, strokeWidth: Float, vararg paths: String): ImageVector =
    ImageVector.Builder(name, size.dp, size.dp, viewport, viewport).apply {
        paths.forEach { d ->
            addPath(
                pathData = PathParser().parsePathString(d).toNodes(),
                stroke = SolidColor(Color.Black),
                strokeLineWidth = strokeWidth,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round,
            )
        }
    }.build()

/** Affiche une icône [TelaIcons] dans la couleur voulue, à sa taille d'origine. */
@Composable
fun TelaIcon(icon: ImageVector, color: Color, modifier: Modifier = Modifier) {
    Image(
        rememberVectorPainter(icon),
        contentDescription = null,
        modifier = modifier.size(icon.defaultWidth, icon.defaultHeight),
        colorFilter = ColorFilter.tint(color),
    )
}
