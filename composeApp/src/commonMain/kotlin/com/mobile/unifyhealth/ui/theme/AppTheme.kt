package com.mobile.unifyhealth.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

internal val Forest = Color(0xFF17423A)
internal val Mint = Color(0xFFBFE7D3)
internal val Coral = Color(0xFFE97058)
internal val Cloud = Color(0xFFF7F8F5)
internal val Ink = Color(0xFF1F2A2E)
internal val Muted = Color(0xFF687579)
internal val Line = Color(0xFFDDE4DF)
internal val Gold = Color(0xFFE3A72F)
internal val Blue = Color(0xFF4267A1)
internal val SamsungBlack = Color(0xFF000000)
internal val SamsungCard = Color(0xFF18181C)
internal val SamsungCardAlt = Color(0xFF242429)
internal val SamsungText = Color(0xFFF5F5F7)
internal val SamsungMuted = Color(0xFFA2A2AA)
internal val SamsungDivider = Color(0xFF33343A)
internal val SamsungSleepBlue = Color(0xFF7C92FF)
internal val SamsungAwake = Color(0xFFFF743C)
internal val SamsungRem = Color(0xFF58BFFF)
internal val SamsungLight = Color(0xFF6179F4)
internal val SamsungDeep = Color(0xFF3443EF)

@Immutable
internal data class UnifyHealthDimens(
    val screenPadding: Dp = 20.dp,
    val cardPadding: Dp = 18.dp,
    val compactGap: Dp = 8.dp,
    val contentGap: Dp = 14.dp,
    val sectionGap: Dp = 20.dp,
    val cardRadius: Dp = 28.dp,
    val pillRadius: Dp = 999.dp,
    val bottomBarIcon: Dp = 22.dp
)

internal val LocalUnifyHealthDimens = staticCompositionLocalOf { UnifyHealthDimens() }

internal object UnifyHealthTheme {
    val dimens: UnifyHealthDimens
        @Composable get() = LocalUnifyHealthDimens.current
}

private val appColorScheme = lightColorScheme(
    primary = Forest,
    onPrimary = Color.White,
    secondary = Coral,
    onSecondary = Color.White,
    tertiary = Mint,
    background = Cloud,
    onBackground = Ink,
    surface = Color.White,
    onSurface = Ink,
    surfaceVariant = Color(0xFFEAF1EC),
    onSurfaceVariant = Muted,
    outline = Line
)

private val appDarkColorScheme = darkColorScheme(
    primary = SamsungSleepBlue,
    onPrimary = Color.White,
    secondary = SamsungAwake,
    onSecondary = Color.Black,
    background = SamsungBlack,
    onBackground = SamsungText,
    surface = SamsungCard,
    onSurface = SamsungText,
    surfaceVariant = SamsungCardAlt,
    onSurfaceVariant = SamsungMuted,
    outline = SamsungDivider
)

@Composable
internal fun UnifyHealthAppTheme(
    useDarkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = if (useDarkTheme) appDarkColorScheme else appColorScheme,
        content = content
    )
}
