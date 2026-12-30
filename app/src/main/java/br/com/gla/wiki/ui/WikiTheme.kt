package br.com.gla.wiki.ui

import androidx.compose.material3.ColorScheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.ui.graphics.Color

object WikiTheme {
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
