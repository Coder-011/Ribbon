package app.ribbon.ui

import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontVariation
import androidx.compose.ui.text.font.FontWeight
import app.ribbon.R

@OptIn(androidx.compose.ui.text.ExperimentalTextApi::class)
private fun face(res: Int, w: Int, style: FontStyle = FontStyle.Normal) = Font(res, FontWeight(w), style, variationSettings = FontVariation.Settings(FontVariation.weight(w)))

/** Reading face. Glyphs Literata lacks (Devanagari) fall back per character to the system font. */
val Literata = FontFamily(face(R.font.literata, 300), face(R.font.literata, 400), face(R.font.literata, 600),
    face(R.font.literata_italic, 400, FontStyle.Italic))

/** App chrome face. */
val Atkinson = FontFamily(face(R.font.atkinson, 400), face(R.font.atkinson, 600))
