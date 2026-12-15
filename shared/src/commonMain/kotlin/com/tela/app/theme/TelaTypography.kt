package com.tela.app.theme

import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import com.tela.app.resources.Res
import com.tela.app.resources.instrument_sans
import org.jetbrains.compose.resources.Font

/** Styles de texte de la maquette (collection « V2 »), tous en Instrument Sans. */
@Immutable
data class TelaTypography(
    val title30: TextStyle,       // V2/Titre/30
    val input24: TextStyle,       // valeur saisie dans un champ
    val value28: TextStyle,       // valeur de mesure (fiche client)
    val body17Medium: TextStyle,  // titre d'élément (commande en cours)
    val body15: TextStyle,        // V2/Corps/15
    val body15Medium: TextStyle,  // V2/Corps/15 Moyen
    val label13: TextStyle,       // V2/Libellé/13
    val label12: TextStyle,       // V2/Libellé/12
    val label12Strong: TextStyle, // V2/Libellé/12 Fort · 15
)

@Composable
fun telaTypography(): TelaTypography {
    val family = FontFamily(
        Font(Res.font.instrument_sans, FontWeight.Normal),
        Font(Res.font.instrument_sans, FontWeight.Medium),
        Font(Res.font.instrument_sans, FontWeight.SemiBold),
    )
    fun style(size: Int, lineHeight: Int, weight: FontWeight = FontWeight.Normal) = TextStyle(
        fontFamily = family,
        fontWeight = weight,
        fontSize = size.sp,
        lineHeight = lineHeight.sp,
    )
    return TelaTypography(
        title30 = style(30, 34).copy(letterSpacing = (-0.02).em),
        input24 = style(24, 32).copy(letterSpacing = (-0.01).em),
        value28 = style(28, 32).copy(letterSpacing = (-0.01).em),
        body17Medium = style(17, 22, FontWeight.Medium),
        body15 = style(15, 19),
        body15Medium = style(15, 19, FontWeight.Medium),
        label13 = style(13, 18),
        label12 = style(12, 15),
        label12Strong = style(12, 15, FontWeight.SemiBold),
    )
}
