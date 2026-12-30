package br.com.gla.wiki.ui

import androidx.compose.material3.ColorScheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.material3.Typography
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.sp
import br.com.gla.wiki.R

object WikiTheme {
    val FontFamily = FontFamily(
        Font(R.font.noto_sans_regular, FontWeight.Normal),
        Font(R.font.noto_sans_semibold, FontWeight.SemiBold),
        Font(R.font.noto_sans_bold, FontWeight.Bold)
    )

    val Typography = Typography(
        displayLarge = TextStyle(fontFamily = FontFamily, fontWeight = FontWeight.Bold, fontSize = 57.sp),
        displayMedium = TextStyle(fontFamily = FontFamily, fontWeight = FontWeight.Bold, fontSize = 45.sp),
        displaySmall = TextStyle(fontFamily = FontFamily, fontWeight = FontWeight.Bold, fontSize = 36.sp),
        headlineLarge = TextStyle(fontFamily = FontFamily, fontWeight = FontWeight.SemiBold, fontSize = 32.sp),
        headlineMedium = TextStyle(fontFamily = FontFamily, fontWeight = FontWeight.SemiBold, fontSize = 28.sp),
        headlineSmall = TextStyle(fontFamily = FontFamily, fontWeight = FontWeight.SemiBold, fontSize = 24.sp),
        titleLarge = TextStyle(fontFamily = FontFamily, fontWeight = FontWeight.SemiBold, fontSize = 22.sp),
        titleMedium = TextStyle(fontFamily = FontFamily, fontWeight = FontWeight.SemiBold, fontSize = 16.sp),
        titleSmall = TextStyle(fontFamily = FontFamily, fontWeight = FontWeight.SemiBold, fontSize = 14.sp),
        bodyLarge = TextStyle(fontFamily = FontFamily, fontWeight = FontWeight.Normal, fontSize = 16.sp),
        bodyMedium = TextStyle(fontFamily = FontFamily, fontWeight = FontWeight.Normal, fontSize = 14.sp),
        bodySmall = TextStyle(fontFamily = FontFamily, fontWeight = FontWeight.Normal, fontSize = 12.sp),
        labelLarge = TextStyle(fontFamily = FontFamily, fontWeight = FontWeight.SemiBold, fontSize = 14.sp),
        labelMedium = TextStyle(fontFamily = FontFamily, fontWeight = FontWeight.SemiBold, fontSize = 12.sp),
        labelSmall = TextStyle(fontFamily = FontFamily, fontWeight = FontWeight.SemiBold, fontSize = 11.sp)
    )

    val Dark: ColorScheme = darkColorScheme(
        primary = Color(0xFF86B0D8),
        onPrimary = Color(0xFF17191C),
        primaryContainer = Color(0xFF2A2E33),
        onPrimaryContainer = Color(0xFFE2DFD8),
        secondary = Color(0xFF4F82C9),
        onSecondary = Color(0xFFFFFFFF),
        background = Color(0xFF17191C),
        onBackground = Color(0xFFCFCCC5),
        surface = Color(0xFF222529),
        onSurface = Color(0xFFCFCCC5),
        surfaceVariant = Color(0xFF2A2E33),
        onSurfaceVariant = Color(0xFF9DA2A8),
        outline = Color(0xFF3A3F45),
        inverseSurface = Color(0xFFECF0F4),
        inverseOnSurface = Color(0xFF1E2226)
    )

    val Light: ColorScheme = lightColorScheme(
        primary = Color(0xFF2F6FE0),
        onPrimary = Color(0xFFFFFFFF),
        primaryContainer = Color(0xFFDFE6EE),
        onPrimaryContainer = Color(0xFF16202C),
        secondary = Color(0xFF1D5CA8),
        onSecondary = Color(0xFFFFFFFF),
        background = Color(0xFFC4CED8),
        onBackground = Color(0xFF1E2226),
        surface = Color(0xFFECF0F4),
        onSurface = Color(0xFF1E2226),
        surfaceVariant = Color(0xFFDFE6EE),
        onSurfaceVariant = Color(0xFF34465C),
        outline = Color(0xFFAEBBC6),
        inverseSurface = Color(0xFF222529),
        inverseOnSurface = Color(0xFFCFCCC5)
    )
}
