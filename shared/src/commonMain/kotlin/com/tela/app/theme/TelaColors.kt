package com.tela.app.theme

import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color

/**
 * Jetons de couleur de la maquette Figma : collections « TELA V2 » (clair) et
 * « TELA V2 · Sombre ». Le nom Figma d'origine est rappelé en commentaire.
 */
@Immutable
data class TelaColors(
    val surface: Color,        // fond/surface
    val soft: Color,           // fond/doux
    val neutral: Color,        // fond/neutre
    val track: Color,          // fond/piste
    val inverse: Color,        // fond/inverse
    val active: Color,         // fond/actif
    val accent: Color,         // fond/accent
    val accentLight: Color,    // fond/accent-clair
    val navigation: Color,     // fond/navigation
    val scrim: Color,          // fond/voile
    val photo: Color,          // fond/photo (en attendant le chargement d'une photo)
    val handle: Color,         // fond/poignée
    val statusNeutral: Color,  // fond/statut-neutre
    val hairline: Color,       // bordure/filet
    val borderSubtle: Color,   // bordure/subtile
    val borderMedium: Color,   // bordure/moyenne
    val borderField: Color,    // bordure/champ
    val borderStrong: Color,   // bordure/forte
    val textPrimary: Color,    // texte/principal
    val textBody: Color,       // texte/corps
    val textSecondary: Color,  // texte/secondaire
    val textDiscreet: Color,   // texte/discret
    val textTertiary: Color,   // texte/tertiaire
    val textMuted: Color,      // texte/estompé
    val textInverse: Color,    // texte/inverse
    val textAccent: Color,     // texte/accent
    val textOnAccent: Color,   // texte/sur-accent
    val textNavigation: Color, // texte/navigation
)

val LightTelaColors = TelaColors(
    surface = Color(0xFFFFFFFF),
    soft = Color(0xFFF6F6F4),
    neutral = Color(0xFFF3F3F1),
    track = Color(0xFFE2E2DD),
    inverse = Color(0xFF111111),
    active = Color(0xFFFFFFFF),
    accent = Color(0xFFF5A300),
    accentLight = Color(0xFFFDEFD2),
    navigation = Color(0xEB111111),
    scrim = Color(0x73111111),
    photo = Color(0xFF4A3329),
    handle = Color(0xFFD6D6D0),
    statusNeutral = Color(0xFF8C8C86),
    hairline = Color(0xFFEDEDEA),
    borderSubtle = Color(0xFFE2E2DD),
    borderMedium = Color(0xFFB9B9B4),
    borderField = Color(0xFF8C8C86),
    borderStrong = Color(0xFF111111),
    textPrimary = Color(0xFF111111),
    textBody = Color(0xFF3A3A37),
    textSecondary = Color(0xFF5C5C58),
    textDiscreet = Color(0xFF6B6B66),
    textTertiary = Color(0xFF8C8C86),
    textMuted = Color(0xFFA3A39E),
    textInverse = Color(0xFFFFFFFF),
    textAccent = Color(0xFFC98600),
    textOnAccent = Color(0xFF111111),
    textNavigation = Color(0xFFFFFFFF),
)

val DarkTelaColors = TelaColors(
    surface = Color(0xFF121211),
    soft = Color(0xFF1C1C1A),
    neutral = Color(0xFF242422),
    track = Color(0xFF363633),
    inverse = Color(0xFFF2F2EE),
    active = Color(0xFFF2F2EE),
    accent = Color(0xFFF5A300),
    accentLight = Color(0xFF3B2D10),
    navigation = Color(0xEB2C2C29),
    scrim = Color(0x9E000000),
    photo = Color(0xFF4A3329),
    handle = Color(0xFF3F3F3C),
    statusNeutral = Color(0xFF75756F),
    hairline = Color(0xFF2A2A27),
    borderSubtle = Color(0xFF363633),
    borderMedium = Color(0xFF4D4D49),
    borderField = Color(0xFF75756F),
    borderStrong = Color(0xFFF2F2EE),
    textPrimary = Color(0xFFF2F2EE),
    textBody = Color(0xFFCFCFC9),
    textSecondary = Color(0xFFA6A6A0),
    textDiscreet = Color(0xFF8E8E88),
    textTertiary = Color(0xFF75756F),
    textMuted = Color(0xFF6E6E69),
    textInverse = Color(0xFF121211),
    textAccent = Color(0xFFF5A300),
    textOnAccent = Color(0xFF121211),
    textNavigation = Color(0xFFF2F2EE),
)
