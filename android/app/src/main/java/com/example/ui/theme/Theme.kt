package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.unit.dp
import com.example.i18n.AppLanguage
import com.example.i18n.LocalAppStrings
import com.example.i18n.stringsFor

enum class ThemeMode {
    LIGHT,
    DARK,
    SYSTEM,
}

val VahanShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(20.dp),
    extraLarge = RoundedCornerShape(28.dp),
)

@Composable
fun SmartFleetTheme(
    themeMode: ThemeMode = ThemeMode.LIGHT,
    largeText: Boolean = false,
    language: AppLanguage = AppLanguage.EN,
    content: @Composable () -> Unit,
) {
    val isDark = when (themeMode) {
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
    }
    val vahanColors = if (isDark) VahanDarkColors else VahanLightColors
    val colorScheme = if (isDark) vahanDarkColorScheme() else vahanLightColorScheme()
    val typography = buildVahanTypography(
        isMalayalam = language == AppLanguage.ML,
        largeText = largeText,
    )
    val strings = stringsFor(language)

    CompositionLocalProvider(
        LocalVahanColors provides vahanColors,
        LocalAppStrings provides strings,
    ) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = typography,
            shapes = VahanShapes,
            content = content,
        )
    }
}
