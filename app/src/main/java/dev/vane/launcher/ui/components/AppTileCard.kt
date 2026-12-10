package dev.vane.launcher.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEvent
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.tv.material3.Border
import androidx.tv.material3.Card
import androidx.tv.material3.CardDefaults
import androidx.tv.material3.Glow
import androidx.tv.material3.Icon
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.Text
import dev.vane.launcher.R
import dev.vane.launcher.data.AppArtCache
import dev.vane.launcher.data.AppArtwork
import dev.vane.launcher.data.ArtKind
import dev.vane.launcher.model.AppEntry
import dev.vane.launcher.model.TileSize
import dev.vane.launcher.ui.theme.TileDimensions
import dev.vane.launcher.ui.theme.VaneColors
import dev.vane.launcher.ui.theme.dimensions

private val TileShape = RoundedCornerShape(12.dp)
private val TileRingShape = RoundedCornerShape(15.dp)
private val TileCardShape = CardDefaults.shape(shape = TileShape)
private val TileCardScale = CardDefaults.scale(scale = 1.0f, focusedScale = 1.07f, pressedScale = 1.02f)
private val ReorderCardScale = CardDefaults.scale(scale = 1.09f, focusedScale = 1.10f, pressedScale = 1.08f)
private val FocusedTileBorder = Border(
    border = BorderStroke(2.5.dp, VaneColors.FocusBorder),
    inset = 3.dp,
    shape = TileRingShape,
)
private val ReorderTileBorder = Border(
    border = BorderStroke(3.dp, VaneColors.Accent),
    inset = 4.dp,
    shape = TileRingShape,
)
private val PressedTileBorder = Border(
    border = BorderStroke(2.5.dp, VaneColors.Accent),
    inset = 3.dp,
    shape = TileRingShape,
)
private val TileCardGlow = CardDefaults.glow(
    glow = Glow.None,
    focusedGlow = Glow(
        elevationColor = VaneColors.Accent.copy(alpha = 0.24f),
        elevation = 12.dp,
    ),
    pressedGlow = Glow.None,
)
private val ReorderCardGlow = CardDefaults.glow(
    glow = Glow(
        elevationColor = VaneColors.Accent.copy(alpha = 0.45f),
        elevation = 18.dp,
    ),
    focusedGlow = Glow(
        elevationColor = VaneColors.Accent.copy(alpha = 0.55f),
        elevation = 20.dp,
    ),
    pressedGlow = Glow.None,
)
private val DefaultFallbackBrush = Brush.verticalGradient(
    colors = listOf(VaneColors.SurfaceCardTop, VaneColors.SurfaceCardBottom),
)
private val UnfocusedScrim = Color.Black.copy(alpha = 0.14f)
private val ChevronBadgeBg = Color.Black.copy(alpha = 0.72f)

@Composable
fun AppTileCard(
    app: AppEntry,
    tileSize: TileSize,
    artCache: AppArtCache,
    onLaunch: (AppEntry) -> Unit,
    onOpenContextMenu: (AppEntry) -> Unit,
    modifier: Modifier = Modifier,
    containerModifier: Modifier = Modifier,
    fillGridCell: Boolean = false,
    isReordering: Boolean = false,
    canReorderLeft: Boolean = false,
    canReorderRight: Boolean = false,
    onTileFocused: ((AppEntry, Color?) -> Unit)? = null,
    onReorderMoveHorizontal: ((Int) -> Unit)? = null,
    onReorderMoveVertical: ((Int) -> Unit)? = null,
    onFinishReorder: (() -> Unit)? = null,
) {
    val dimensions = tileSize.dimensions()
    var isFocused by remember { mutableStateOf(false) }
    var artwork by remember(app.artCacheKey) { mutableStateOf(artCache.peek(app)) }

    LaunchedEffect(app.artCacheKey) {
        if (artwork == null) {
            artwork = artCache.load(app)
        }
    }

    LaunchedEffect(isFocused, isReordering, artwork?.ambientColor) {
        if (isFocused || isReordering) {
            onTileFocused?.invoke(app, artwork?.ambientColor)
        }
    }

    val handleClick: () -> Unit = remember(app, isReordering, onLaunch, onFinishReorder) {
        {
            if (isReordering) {
                onFinishReorder?.invoke()
            } else {
                onLaunch(app)
            }
        }
    }
    val handleContextMenu = remember(app, isReordering, onOpenContextMenu) {
        {
            if (!isReordering) {
                onOpenContextMenu(app)
            }
        }
    }

    val columnWidthModifier = if (fillGridCell) {
        containerModifier.fillMaxWidth()
    } else {
        containerModifier.width(dimensions.width)
    }

    val cardSizeModifier = if (fillGridCell) {
        Modifier
            .fillMaxWidth()
            .aspectRatio(16f / 9f)
    } else {
        Modifier.size(width = dimensions.width, height = dimensions.height)
    }

    val highlighted = isFocused || isReordering

    Column(modifier = columnWidthModifier) {
        Card(
            onClick = handleClick,
            onLongClick = handleContextMenu,
            modifier = modifier
                .then(cardSizeModifier)
                .onFocusChanged { isFocused = it.isFocused }
                .onPreviewKeyEvent { keyEvent ->
                    if (isReordering) {
                        handleReorderKeyEvent(
                            keyEvent = keyEvent,
                            onMoveHorizontal = onReorderMoveHorizontal,
                            onMoveVertical = onReorderMoveVertical,
                            onFinish = onFinishReorder,
                        )
                    } else if (keyEvent.key == Key.Menu) {
                        if (keyEvent.type == KeyEventType.KeyUp &&
                            keyEvent.nativeKeyEvent.repeatCount == 0
                        ) {
                            handleContextMenu()
                        }
                        true
                    } else {
                        false
                    }
                },
            shape = TileCardShape,
            colors = CardDefaults.colors(
                containerColor = VaneColors.Surface,
                contentColor = VaneColors.TextPrimary,
                focusedContainerColor = VaneColors.SurfaceElevated,
                focusedContentColor = VaneColors.TextPrimary,
                pressedContainerColor = VaneColors.SurfaceElevated,
            ),
            scale = if (isReordering) ReorderCardScale else TileCardScale,
            border = CardDefaults.border(
                border = if (isReordering) ReorderTileBorder else Border.None,
                focusedBorder = if (isReordering) ReorderTileBorder else FocusedTileBorder,
                pressedBorder = if (isReordering) ReorderTileBorder else PressedTileBorder,
            ),
            glow = if (isReordering) ReorderCardGlow else TileCardGlow,
        ) {
            Box(modifier = Modifier.fillMaxSize()) {
                AppTileArtwork(
                    app = app,
                    artwork = artwork,
                    dimensions = dimensions,
                    isHighlighted = highlighted,
                )
                if (!highlighted) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(UnfocusedScrim),
                    )
                }
                if (isReordering) {
                    ReorderDirectionOverlay(
                        canMoveLeft = canReorderLeft,
                        canMoveRight = canReorderRight,
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(9.dp))

        Text(
            text = app.label,
            style = MaterialTheme.typography.labelLarge,
            fontWeight = if (highlighted) FontWeight.SemiBold else FontWeight.Normal,
            color = when {
                isReordering -> VaneColors.Accent
                isFocused -> VaneColors.TextPrimary
                else -> VaneColors.TextSecondary
            },
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 2.dp),
        )
    }
}

private fun handleReorderKeyEvent(
    keyEvent: KeyEvent,
    onMoveHorizontal: ((Int) -> Unit)?,
    onMoveVertical: ((Int) -> Unit)?,
    onFinish: (() -> Unit)?,
): Boolean {
    return when (keyEvent.key) {
        Key.DirectionLeft -> {
            if (keyEvent.type == KeyEventType.KeyDown) onMoveHorizontal?.invoke(-1)
            true
        }
        Key.DirectionRight -> {
            if (keyEvent.type == KeyEventType.KeyDown) onMoveHorizontal?.invoke(1)
            true
        }
        Key.DirectionUp -> {
            if (keyEvent.type == KeyEventType.KeyDown) onMoveVertical?.invoke(-1)
            true
        }
        Key.DirectionDown -> {
            if (keyEvent.type == KeyEventType.KeyDown) onMoveVertical?.invoke(1)
            true
        }
        Key.DirectionCenter, Key.Enter, Key.NumPadEnter -> {
            if (keyEvent.type == KeyEventType.KeyUp && keyEvent.nativeKeyEvent.repeatCount == 0) {
                onFinish?.invoke()
            }
            true
        }
        Key.Menu -> true
        else -> false
    }
}

@Composable
private fun ReorderDirectionOverlay(
    canMoveLeft: Boolean,
    canMoveRight: Boolean,
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 8.dp),
    ) {
        if (canMoveLeft) {
            Box(
                modifier = Modifier
                    .align(Alignment.CenterStart)
                    .size(26.dp)
                    .background(ChevronBadgeBg, CircleShape)
                    .border(1.dp, VaneColors.Accent, CircleShape),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    painter = painterResource(R.drawable.ic_chevron_left),
                    contentDescription = null,
                    tint = VaneColors.TextPrimary,
                    modifier = Modifier.size(16.dp),
                )
            }
        }
        if (canMoveRight) {
            Box(
                modifier = Modifier
                    .align(Alignment.CenterEnd)
                    .size(26.dp)
                    .background(ChevronBadgeBg, CircleShape)
                    .border(1.dp, VaneColors.Accent, CircleShape),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    painter = painterResource(R.drawable.ic_chevron_right),
                    contentDescription = null,
                    tint = VaneColors.TextPrimary,
                    modifier = Modifier.size(16.dp),
                )
            }
        }
    }
}

@Composable
private fun AppTileArtwork(
    app: AppEntry,
    artwork: AppArtwork?,
    dimensions: TileDimensions,
    isHighlighted: Boolean,
) {
    if (artwork != null && artwork.kind == ArtKind.BANNER) {
        Image(
            bitmap = artwork.bitmap,
            contentDescription = app.label,
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize(),
        )
    } else {
        val cardBrush = remember(artwork?.ambientColor) {
            val tint = artwork?.ambientColor
            if (tint != null) {
                Brush.verticalGradient(
                    colors = listOf(
                        lerp(VaneColors.SurfaceCardTop, tint, 0.42f),
                        lerp(VaneColors.SurfaceCardBottom, tint, 0.14f),
                    ),
                )
            } else {
                DefaultFallbackBrush
            }
        }

        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(cardBrush)
                .then(
                    if (!isHighlighted) {
                        Modifier.border(1.dp, VaneColors.SpecularRimBrush, TileShape)
                    } else {
                        Modifier
                    },
                ),
            contentAlignment = Alignment.Center,
        ) {
            if (artwork != null) {
                Image(
                    bitmap = artwork.bitmap,
                    contentDescription = app.label,
                    contentScale = ContentScale.Fit,
                    modifier = Modifier.size(dimensions.iconSize),
                )
            } else {
                Text(
                    text = app.label.take(2).uppercase(),
                    style = MaterialTheme.typography.titleLarge,
                    color = VaneColors.TextSecondary,
                )
            }
        }
    }
}
