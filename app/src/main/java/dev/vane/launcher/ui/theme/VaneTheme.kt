package dev.vane.launcher.ui.theme

import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.Typography
import androidx.tv.material3.darkColorScheme
import dev.vane.launcher.R
import dev.vane.launcher.model.RowConfig
import dev.vane.launcher.model.RowType
import dev.vane.launcher.model.StatusMessage
import dev.vane.launcher.model.TileSize

object VaneColors {
    val Background = Color(0xFF070A0F)
    val BackgroundAmbient = Color(0xFF111C2D)
    val BackgroundBottom = Color(0xFF090D14)
    val Surface = Color(0xFF121721)
    val SurfaceElevated = Color(0xFF19202D)
    val SurfaceCardTop = Color(0xFF1C2434)
    val SurfaceCardBottom = Color(0xFF111620)
    val SurfaceGlass = Color(0x14FFFFFF)
    val SurfaceFocused = Color(0xFF243043)
    val FocusedContainer = Color(0xFFF3F6FA)
    val FocusedContent = Color(0xFF0A0E14)
    val OverlayScrim = Color(0xB805070B)
    val SheetBackground = Color(0xF510151F)
    val Accent = Color(0xFF7BC4FA)
    val AccentContainer = Color(0xFF16324A)
    val FocusBorder = Color(0xFFF5F8FC)
    val SubtleBorder = Color(0xFF232D3D)
    val HairlineBorder = Color(0x18FFFFFF)
    val SpecularRimBrush = Brush.verticalGradient(
        0.0f to Color.White.copy(alpha = 0.20f),
        0.45f to Color.White.copy(alpha = 0.07f),
        1.0f to Color.White.copy(alpha = 0.02f),
    )
    val TextPrimary = Color(0xFFF2F6FA)
    val TextSecondary = Color(0xFF8E9BAE)
    val TextMuted = Color(0xFF637082)
    val Danger = Color(0xFFFF8A80)
    val DangerContainer = Color(0xFF421C1F)
    val Success = Color(0xFF81C995)
}

@Immutable
data class TileDimensions(
    val width: Dp,
    val height: Dp,
    val iconSize: Dp,
)

fun TileSize.dimensions(): TileDimensions = when (this) {
    TileSize.COMPACT -> TileDimensions(width = 120.dp, height = 68.dp, iconSize = 32.dp)
    TileSize.MEDIUM -> TileDimensions(width = 150.dp, height = 84.dp, iconSize = 40.dp)
    TileSize.LARGE -> TileDimensions(width = 186.dp, height = 105.dp, iconSize = 48.dp)
}

@Composable
fun resolveRowTitle(row: RowConfig): String {
    val custom = row.customTitle
    if (!custom.isNullOrBlank()) return custom
    return when (row.type) {
        RowType.FAVORITES -> stringResource(R.string.row_favorites)
        RowType.ALL_APPS, RowType.CUSTOM -> row.id
    }
}

@Composable
fun resolveStatusMessage(message: StatusMessage): String = when (message) {
    StatusMessage.EXPORT_SUCCESS -> stringResource(R.string.backup_status_export_success)
    StatusMessage.EXPORT_ERROR -> stringResource(R.string.backup_status_export_error)
    StatusMessage.IMPORT_SUCCESS -> stringResource(R.string.backup_status_import_success)
    StatusMessage.IMPORT_ERROR -> stringResource(R.string.backup_status_import_error)
    StatusMessage.WALLPAPER_SET -> stringResource(R.string.wallpaper_status_set)
    StatusMessage.WALLPAPER_CLEARED -> stringResource(R.string.wallpaper_status_cleared)
    StatusMessage.WALLPAPER_ERROR -> stringResource(R.string.wallpaper_status_error)
    StatusMessage.LAUNCH_APP_ERROR -> stringResource(R.string.launch_app_error)
    StatusMessage.HDMI_SWITCH_ERROR -> stringResource(R.string.hdmi_switch_error)
}

private val VaneDarkColorScheme = darkColorScheme(
    primary = VaneColors.Accent,
    onPrimary = VaneColors.FocusedContent,
    primaryContainer = VaneColors.AccentContainer,
    onPrimaryContainer = VaneColors.TextPrimary,
    secondary = VaneColors.TextSecondary,
    onSecondary = VaneColors.Background,
    secondaryContainer = VaneColors.SurfaceElevated,
    onSecondaryContainer = VaneColors.TextPrimary,
    background = VaneColors.Background,
    onBackground = VaneColors.TextPrimary,
    surface = VaneColors.Surface,
    onSurface = VaneColors.TextPrimary,
    surfaceVariant = VaneColors.SurfaceElevated,
    onSurfaceVariant = VaneColors.TextSecondary,
    error = VaneColors.Danger,
    onError = Color(0xFF2B0B0B),
    border = VaneColors.SubtleBorder,
)

private val VaneTypography = Typography(
    displaySmall = TextStyle(
        fontSize = 32.sp,
        lineHeight = 36.sp,
        fontWeight = FontWeight.Light,
        letterSpacing = (-0.5).sp,
        fontFeatureSettings = "tnum",
    ),
    headlineMedium = TextStyle(
        fontSize = 24.sp,
        lineHeight = 30.sp,
        fontWeight = FontWeight.SemiBold,
        letterSpacing = (-0.2).sp,
    ),
    titleLarge = TextStyle(
        fontSize = 18.sp,
        lineHeight = 24.sp,
        fontWeight = FontWeight.Medium,
        letterSpacing = 0.2.sp,
    ),
    titleMedium = TextStyle(
        fontSize = 15.sp,
        lineHeight = 21.sp,
        fontWeight = FontWeight.Medium,
    ),
    bodyLarge = TextStyle(
        fontSize = 15.sp,
        lineHeight = 22.sp,
        fontWeight = FontWeight.Normal,
    ),
    bodyMedium = TextStyle(
        fontSize = 13.sp,
        lineHeight = 19.sp,
        fontWeight = FontWeight.Normal,
    ),
    labelLarge = TextStyle(
        fontSize = 13.sp,
        lineHeight = 18.sp,
        fontWeight = FontWeight.Medium,
        letterSpacing = 0.1.sp,
    ),
    labelMedium = TextStyle(
        fontSize = 11.sp,
        lineHeight = 15.sp,
        fontWeight = FontWeight.Medium,
        letterSpacing = 0.2.sp,
    ),
)

@Composable
fun VaneTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = VaneDarkColorScheme,
        typography = VaneTypography,
        content = content,
    )
}
