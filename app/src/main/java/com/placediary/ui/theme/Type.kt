package com.placediary.ui.theme

import androidx.compose.material3.Typography
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.placediary.R

val BeVietnamPro = FontFamily(
    Font(R.font.be_vietnam_pro_regular, FontWeight.Normal),
    Font(R.font.be_vietnam_pro_medium, FontWeight.Medium),
    Font(R.font.be_vietnam_pro_semibold, FontWeight.SemiBold),
    Font(R.font.be_vietnam_pro_bold, FontWeight.Bold),
)

private fun style(size: Int, line: Int, weight: FontWeight) = TextStyle(
    fontFamily = BeVietnamPro,
    fontWeight = weight,
    fontSize = size.sp,
    lineHeight = line.sp,
    color = TextPrimary,
)

/** Text styles theo Figma: Display/Number, Heading/H1-H3, Body, Caption, Label/Nav. */
object PdText {
    val DisplayNumber = style(22, 28, FontWeight.Bold)
    val H1 = style(24, 32, FontWeight.Bold)
    val H2 = style(20, 28, FontWeight.SemiBold)
    val Title = style(18, 26, FontWeight.SemiBold)
    val H3 = style(16, 24, FontWeight.SemiBold)
    val Input = style(16, 24, FontWeight.Normal)
    val Body = style(14, 20, FontWeight.Normal)
    val BodyMedium = style(14, 20, FontWeight.Medium)
    val BodySemiBold = style(14, 20, FontWeight.SemiBold)
    val Caption = style(12, 16, FontWeight.Normal)
    val CaptionSemiBold = style(12, 16, FontWeight.SemiBold)
    val LabelNav = style(11, 14, FontWeight.Medium)
}

val AppTypography = Typography(
    bodyLarge = PdText.Body,
    bodyMedium = PdText.Body,
    bodySmall = PdText.Caption,
    titleLarge = PdText.H2,
    titleMedium = PdText.H3,
    titleSmall = PdText.BodySemiBold,
    labelLarge = PdText.BodySemiBold,
    labelMedium = PdText.CaptionSemiBold,
    labelSmall = PdText.LabelNav,
    headlineMedium = PdText.H1,
)
