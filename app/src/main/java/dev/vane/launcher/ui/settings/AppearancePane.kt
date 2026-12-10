package dev.vane.launcher.ui.settings

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.tv.material3.Border
import androidx.tv.material3.Button
import androidx.tv.material3.ButtonDefaults
import androidx.tv.material3.Icon
import androidx.tv.material3.IconButton
import androidx.tv.material3.IconButtonDefaults
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.Text
import dev.vane.launcher.R
import dev.vane.launcher.model.LauncherConfig
import dev.vane.launcher.model.TileSize
import dev.vane.launcher.ui.theme.VaneColors
import kotlin.math.roundToInt

private val SectionCardShape = RoundedCornerShape(14.dp)
private val OptionShape = ButtonDefaults.shape(shape = CircleShape)
private val TrackShape = RoundedCornerShape(50)
private const val DIM_STEP = 0.05f

@Composable
fun AppearancePane(
    selectedTileSize: TileSize,
    hasWallpaper: Boolean,
    wallpaperDim: Float,
    onSelectTileSize: (TileSize) -> Unit,
    onPickWallpaper: () -> Unit,
    onClearWallpaper: () -> Unit,
    onStepWallpaperDim: (Float) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(18.dp),
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(
                text = stringResource(R.string.appearance_title),
                style = MaterialTheme.typography.headlineMedium,
                color = VaneColors.TextPrimary,
            )
            Text(
                text = stringResource(R.string.appearance_subtitle),
                style = MaterialTheme.typography.bodyMedium,
                color = VaneColors.TextSecondary,
            )
        }

        TileSizeSelectorCard(
            selectedTileSize = selectedTileSize,
            onSelectTileSize = onSelectTileSize,
        )

        WallpaperPickerCard(
            hasWallpaper = hasWallpaper,
            onPickWallpaper = onPickWallpaper,
            onClearWallpaper = onClearWallpaper,
        )

        WallpaperDimCard(
            wallpaperDim = wallpaperDim,
            onStepWallpaperDim = onStepWallpaperDim,
        )
    }
}

@Composable
private fun TileSizeSelectorCard(
    selectedTileSize: TileSize,
    onSelectTileSize: (TileSize) -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(VaneColors.Surface, SectionCardShape)
            .border(1.dp, VaneColors.SpecularRimBrush, SectionCardShape)
            .padding(22.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Text(
            text = stringResource(R.string.appearance_tile_size_label),
            style = MaterialTheme.typography.titleMedium,
            color = VaneColors.TextPrimary,
        )

        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            TileSizeOptionButton(
                label = stringResource(R.string.tile_size_compact),
                selected = selectedTileSize == TileSize.COMPACT,
                onClick = { onSelectTileSize(TileSize.COMPACT) },
            )
            TileSizeOptionButton(
                label = stringResource(R.string.tile_size_medium),
                selected = selectedTileSize == TileSize.MEDIUM,
                onClick = { onSelectTileSize(TileSize.MEDIUM) },
            )
            TileSizeOptionButton(
                label = stringResource(R.string.tile_size_large),
                selected = selectedTileSize == TileSize.LARGE,
                onClick = { onSelectTileSize(TileSize.LARGE) },
            )
        }
    }
}

@Composable
private fun TileSizeOptionButton(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
) {
    Button(
        onClick = onClick,
        shape = OptionShape,
        colors = ButtonDefaults.colors(
            containerColor = if (selected) VaneColors.AccentContainer else VaneColors.SurfaceGlass,
            contentColor = if (selected) VaneColors.Accent else VaneColors.TextSecondary,
            focusedContainerColor = VaneColors.FocusedContainer,
            focusedContentColor = VaneColors.FocusedContent,
        ),
        border = ButtonDefaults.border(
            border = Border.None,
            focusedBorder = Border.None,
            pressedBorder = Border.None,
        ),
    ) {
        Text(text = label)
    }
}

@Composable
private fun WallpaperPickerCard(
    hasWallpaper: Boolean,
    onPickWallpaper: () -> Unit,
    onClearWallpaper: () -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(VaneColors.Surface, SectionCardShape)
            .border(1.dp, VaneColors.SpecularRimBrush, SectionCardShape)
            .padding(22.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text(
            text = stringResource(R.string.appearance_wallpaper_label),
            style = MaterialTheme.typography.titleMedium,
            color = VaneColors.TextPrimary,
        )
        Text(
            text = stringResource(
                if (hasWallpaper) R.string.appearance_wallpaper_set else R.string.appearance_wallpaper_none,
            ),
            style = MaterialTheme.typography.bodyMedium,
            color = VaneColors.TextMuted,
        )

        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Button(
                onClick = onPickWallpaper,
                shape = OptionShape,
                colors = ButtonDefaults.colors(
                    containerColor = VaneColors.AccentContainer,
                    contentColor = VaneColors.TextPrimary,
                    focusedContainerColor = VaneColors.FocusedContainer,
                    focusedContentColor = VaneColors.FocusedContent,
                ),
                border = ButtonDefaults.border(
                    border = Border.None,
                    focusedBorder = Border.None,
                    pressedBorder = Border.None,
                ),
            ) {
                Icon(
                    painter = painterResource(R.drawable.ic_image),
                    contentDescription = null,
                    modifier = Modifier.size(18.dp),
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(text = stringResource(R.string.appearance_wallpaper_pick))
            }

            if (hasWallpaper) {
                Button(
                    onClick = onClearWallpaper,
                    shape = OptionShape,
                    colors = ButtonDefaults.colors(
                        containerColor = VaneColors.SurfaceGlass,
                        contentColor = VaneColors.Danger,
                        focusedContainerColor = VaneColors.Danger,
                        focusedContentColor = VaneColors.FocusedContent,
                    ),
                    border = ButtonDefaults.border(
                        border = Border.None,
                        focusedBorder = Border.None,
                        pressedBorder = Border.None,
                    ),
                ) {
                    Icon(
                        painter = painterResource(R.drawable.ic_delete),
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(text = stringResource(R.string.appearance_wallpaper_clear))
                }
            }
        }
    }
}

@Composable
private fun WallpaperDimCard(
    wallpaperDim: Float,
    onStepWallpaperDim: (Float) -> Unit,
) {
    var sliderFocused by remember { mutableStateOf(false) }
    val percent = (wallpaperDim * 100f).roundToInt()
    val fraction = (wallpaperDim / LauncherConfig.MAX_WALLPAPER_DIM).coerceIn(0f, 1f)

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(VaneColors.Surface, SectionCardShape)
            .border(1.dp, VaneColors.SpecularRimBrush, SectionCardShape)
            .padding(22.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = stringResource(R.string.appearance_dim_label),
                style = MaterialTheme.typography.titleMedium,
                color = VaneColors.TextPrimary,
            )
            Text(
                text = stringResource(R.string.appearance_dim_value, percent),
                style = MaterialTheme.typography.titleMedium,
                color = VaneColors.Accent,
            )
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconButton(
                onClick = { onStepWallpaperDim(-DIM_STEP) },
                enabled = wallpaperDim > LauncherConfig.MIN_WALLPAPER_DIM,
                shape = IconButtonDefaults.shape(shape = CircleShape),
                colors = IconButtonDefaults.colors(
                    containerColor = VaneColors.SurfaceGlass,
                    contentColor = VaneColors.TextPrimary,
                    focusedContainerColor = VaneColors.FocusedContainer,
                    focusedContentColor = VaneColors.FocusedContent,
                ),
                border = IconButtonDefaults.border(
                    border = Border.None,
                    focusedBorder = Border.None,
                    pressedBorder = Border.None,
                ),
            ) {
                Icon(
                    painter = painterResource(R.drawable.ic_remove),
                    contentDescription = stringResource(R.string.appearance_dim_decrease),
                )
            }

            Box(
                modifier = Modifier
                    .weight(1f)
                    .height(22.dp)
                    .background(VaneColors.SurfaceElevated, TrackShape)
                    .border(
                        width = if (sliderFocused) 2.dp else 1.dp,
                        color = if (sliderFocused) VaneColors.FocusBorder else VaneColors.HairlineBorder,
                        shape = TrackShape,
                    )
                    .onFocusChanged { sliderFocused = it.isFocused }
                    .onKeyEvent { event ->
                        if (event.type == KeyEventType.KeyDown) {
                            when (event.key) {
                                Key.DirectionLeft -> {
                                    onStepWallpaperDim(-DIM_STEP)
                                    true
                                }
                                Key.DirectionRight -> {
                                    onStepWallpaperDim(DIM_STEP)
                                    true
                                }
                                else -> false
                            }
                        } else {
                            false
                        }
                    }
                    .focusable()
                    .padding(4.dp),
            ) {
                if (fraction > 0f) {
                    Box(
                        modifier = Modifier
                            .fillMaxHeight()
                            .fillMaxWidth(fraction)
                            .background(VaneColors.Accent, TrackShape),
                    )
                }
            }

            IconButton(
                onClick = { onStepWallpaperDim(DIM_STEP) },
                enabled = wallpaperDim < LauncherConfig.MAX_WALLPAPER_DIM,
                shape = IconButtonDefaults.shape(shape = CircleShape),
                colors = IconButtonDefaults.colors(
                    containerColor = VaneColors.SurfaceGlass,
                    contentColor = VaneColors.TextPrimary,
                    focusedContainerColor = VaneColors.FocusedContainer,
                    focusedContentColor = VaneColors.FocusedContent,
                ),
                border = IconButtonDefaults.border(
                    border = Border.None,
                    focusedBorder = Border.None,
                    pressedBorder = Border.None,
                ),
            ) {
                Icon(
                    painter = painterResource(R.drawable.ic_add),
                    contentDescription = stringResource(R.string.appearance_dim_increase),
                )
            }
        }

        Text(
            text = stringResource(R.string.appearance_dim_hint),
            style = MaterialTheme.typography.bodyMedium,
            color = VaneColors.TextMuted,
        )
    }
}
