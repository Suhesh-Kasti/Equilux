package com.equilux.core.design.theme

import androidx.compose.material3.Typography
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontVariation
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.equilux.core.design.R

private fun variableFont(
    resId: Int,
    weight: Int,
): Font =
    Font(
        resId = resId,
        weight = FontWeight(weight),
        style = FontStyle.Normal,
        variationSettings = FontVariation.Settings(FontVariation.weight(weight)),
    )

private fun variableFamily(resId: Int): FontFamily =
    FontFamily(
        variableFont(resId, 400),
        variableFont(resId, 500),
        variableFont(resId, 600),
        variableFont(resId, 650),
        variableFont(resId, 700),
    )

private val PoppinsFamily = FontFamily(
    Font(R.font.poppins_regular, FontWeight.W400, FontStyle.Normal),
    Font(R.font.poppins_medium, FontWeight.W500, FontStyle.Normal),
    Font(R.font.poppins_semibold, FontWeight.W600, FontStyle.Normal),
    Font(R.font.poppins_bold, FontWeight.W700, FontStyle.Normal),
)

fun eqFontFamily(font: EqFont): FontFamily =
    when (font) {
        EqFont.INTER -> variableFamily(R.font.inter)
        EqFont.POPPINS -> PoppinsFamily
        EqFont.NUNITO -> variableFamily(R.font.nunito)
        EqFont.QUICKSAND -> variableFamily(R.font.quicksand)
        EqFont.DM_SANS -> variableFamily(R.font.dm_sans)
        EqFont.MANROPE -> variableFamily(R.font.manrope)
        EqFont.OUTFIT -> variableFamily(R.font.outfit)
        EqFont.PLUS_JAKARTA_SANS -> variableFamily(R.font.plus_jakarta_sans)
        EqFont.SORA -> variableFamily(R.font.sora)
        EqFont.LORA -> variableFamily(R.font.lora)
    }

private fun textStyle(
    family: FontFamily,
    sizeSp: Int,
    lineHeightSp: Int,
    weight: Int,
): TextStyle =
    TextStyle(
        fontFamily = family,
        fontWeight = FontWeight(weight),
        fontSize = sizeSp.sp,
        lineHeight = lineHeightSp.sp,
    )

fun eqTypography(font: EqFont): Typography {
    val family = eqFontFamily(font)

    fun style(
        sizeSp: Int,
        lineHeightSp: Int,
        weight: Int,
    ) = textStyle(family, sizeSp, lineHeightSp, weight)

    return Typography(
        displayLarge = style(57, 64, 700),
        displayMedium = style(45, 52, 700),
        displaySmall = style(36, 44, 700),
        headlineLarge = style(34, 40, 700),
        headlineMedium = style(28, 36, 650),
        headlineSmall = style(24, 32, 650),
        titleLarge = style(22, 28, 600),
        titleMedium = style(16, 24, 600),
        titleSmall = style(14, 20, 600),
        bodyLarge = style(16, 24, 400),
        bodyMedium = style(14, 20, 400),
        bodySmall = style(12, 16, 400),
        labelLarge = style(14, 20, 600),
        labelMedium = style(12, 16, 600),
        labelSmall = style(11, 16, 600),
    )
}

fun TextStyle.tabular(): TextStyle = copy(fontFeatureSettings = "tnum")
