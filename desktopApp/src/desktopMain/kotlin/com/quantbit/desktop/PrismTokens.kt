package com.quantbit.desktop

import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.quantbit.desktop.generated.resources.Res
import com.quantbit.desktop.generated.resources.ibm_plex_mono_medium
import com.quantbit.desktop.generated.resources.ibm_plex_mono_regular
import com.quantbit.desktop.generated.resources.ibm_plex_mono_semibold
import com.quantbit.desktop.generated.resources.space_grotesk_variable
import org.jetbrains.compose.resources.Font

object PrismPalette {
    val Ground = Color(0xFF0B0B0D)
    val Hairline = Color.Black
    val Ink100 = Color.White
    val Ink62 = Color.White.copy(alpha = 0.62f)
    val Ink50 = Color.White.copy(alpha = 0.50f)
    val Ink18 = Color.White.copy(alpha = 0.18f)
    val Payload = Color(0xFF2F63FF)
    val Handshake = Color(0xFF00E5FF)
    val Cipher = Color(0xFFB6FF3B)
    val Frame = Color(0xFFFF9F1C)
    val Hop = Color(0xFFFF2FB3)
    val Relay = Color(0xFF7A5CFF)
    val Panic = Color(0xFFFF3B3B)
    val Spectrum = listOf(Payload, Handshake, Cipher, Frame, Hop, Relay)
}

object PrismShape {
    val Corner = 2.dp
}

object PrismFonts {
    val display
        @Composable get() = FontFamily(
            Font(Res.font.space_grotesk_variable, FontWeight.Medium),
            Font(Res.font.space_grotesk_variable, FontWeight.SemiBold),
        )

    val body
        @Composable get() = FontFamily(
            Font(Res.font.ibm_plex_mono_regular, FontWeight.Normal),
            Font(Res.font.ibm_plex_mono_medium, FontWeight.Medium),
            Font(Res.font.ibm_plex_mono_semibold, FontWeight.SemiBold),
        )
}

object PrismTypography {
    val display
        @Composable get() = TextStyle(
            fontFamily = PrismFonts.display,
            fontWeight = FontWeight.SemiBold,
            fontSize = 22.sp,
            lineHeight = 26.sp,
        )

    val body
        @Composable get() = TextStyle(
            fontFamily = PrismFonts.body,
            fontSize = 14.sp,
            lineHeight = 20.sp,
            fontFeatureSettings = "tnum",
        )

    val meta
        @Composable get() = TextStyle(
            fontFamily = PrismFonts.body,
            fontSize = 11.sp,
            lineHeight = 16.sp,
            fontFeatureSettings = "tnum",
        )
}
