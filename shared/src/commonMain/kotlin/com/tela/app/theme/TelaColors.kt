package com.tela.app.theme

import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color

/**
 * Jetons de couleur de la maquette Figma. Le nom Figma d'origine est rappelé en commentaire.
 */
@Immutable
data class TelaColors(
    val surface: Color,        // fond/surface
    val soft: Color,           // fond/doux
    val neutral: Color,        // fond/neutre
    val track: Color,          // fond/piste
    val inverse: Color,        // fond/inverse
    val accent: Color,         // fond/accent
    val accentLight: Color,    // fond/accent-clair
    val hairline: Color,       // bordure/filet
    val textPrimary: Color,    // texte/principal
    val textBody: Color,       // texte/corps
    val textSecondary: Color,  // texte/secondaire
    val textTertiary: Color,   // texte/tertiaire
    val textInverse: Color,    // texte/inverse
    val textOnAccent: Color,
)

val LightTelaColors = TelaColors(
    surface = Color(0xFFFFFFFF),
    soft = Color(0xFFF6F6F4),
    neutral = Color(0xFFF3F3F1),
    track = Color(0xFFE2E2DD),
    inverse = Color(0xFF111111),
    accent = Color(0xFFF5A300),
    accentLight = Color(0xFFFDEFD2),
    hairline = Color(0xFFEDEDEA),
    textPrimary = Color(0xFF111111),
    textBody = Color(0xFF3A3A37),
    textSecondary = Color(0xFF5C5C58),
    textTertiary = Color(0xFF8C8C86),
    textInverse = Color(0xFFFFFFFF),
    textOnAccent = Color(0xFF111111),
)

// TODO: valeurs estimées d'après une capture ; à remplacer par les variables Figma du mode sombre.
val DarkTelaColors = TelaColors(
    surface = Color(0xFF111111),
    soft = Color(0xFF1A1A19),
    neutral = Color(0xFF222221),
    track = Color(0xFF3A3A37),
    inverse = Color(0xFFFFFFFF),
    accent = Color(0xFFF5A300),
    accentLight = Color(0xFF3D2E0A),
    hairline = Color(0xFF2A2A28),
    textPrimary = Color(0xFFFFFFFF),
    textBody = Color(0xFFDADAD5),
    textSecondary = Color(0xFFA3A39D),
    textTertiary = Color(0xFF7A7A75),
    textInverse = Color(0xFF111111),
    textOnAccent = Color(0xFF111111),
)
