package dev.vane.launcher.ui.home

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.focusRestorer
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.tv.material3.Border
import androidx.tv.material3.Card
import androidx.tv.material3.CardDefaults
import androidx.tv.material3.Icon
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.Text
import dev.vane.launcher.R
import dev.vane.launcher.data.AppArtCache
import dev.vane.launcher.model.AppEntry
import dev.vane.launcher.model.ReorderTarget
import dev.vane.launcher.model.ResolvedRow
import dev.vane.launcher.model.RowType
import dev.vane.launcher.model.SystemStatus
import dev.vane.launcher.model.TileSize
import dev.vane.launcher.ui.components.AppTileCard
import dev.vane.launcher.ui.components.TopBar
import dev.vane.launcher.ui.theme.VaneColors
import dev.vane.launcher.ui.theme.dimensions
import dev.vane.launcher.ui.theme.resolveRowTitle
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch

private val EmptyHintShape = RoundedCornerShape(12.dp)
private val CtaRingShape = RoundedCornerShape(15.dp)
private val CtaCardShape = CardDefaults.shape(shape = EmptyHintShape)
private val CtaScale = CardDefaults.scale(focusedScale = 1.06f, pressedScale = 1.01f)
private val CtaFocusedBorder = Border(
    border = BorderStroke(2.5.dp, VaneColors.FocusBorder),
    inset = 3.dp,
    shape = CtaRingShape,
)

@Composable
fun HomeScreen(
    rows: List<ResolvedRow>,
    tileSize: TileSize,
    systemStatusFlow: StateFlow<SystemStatus>,
    artCache: AppArtCache,
    isHomeFocused: Boolean,
    reorderTarget: ReorderTarget?,
    onLaunchApp: (AppEntry) -> Unit,
    onOpenContextMenu: (AppEntry, String) -> Unit,
    onAmbientColorChanged: (Color) -> Unit,
    onReorderMoveHorizontal: (Int) -> Unit,
    onReorderMoveVertical: (Int) -> Unit,
    onFinishReorder: () -> Unit,
    onOpenInputs: () -> Unit,
    onOpenAllApps: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenSystemSettings: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val columnState = rememberLazyListState()
    val firstNonEmptyRowIndex = rows.indexOfFirst { it.apps.isNotEmpty() }
    val firstRowListState = rememberLazyListState()
    val rowsRequester = remember { FocusRequester() }
    val firstTileFocusRequester = remember { FocusRequester() }
    val reorderingFocusRequester = remember { FocusRequester() }
    val emptyFavoritesCtaRequester = remember { FocusRequester() }
    val topBarFallbackRequester = remember { FocusRequester() }
    val coroutineScope = rememberCoroutineScope()

    val hasEmptyFavoritesCta = firstNonEmptyRowIndex < 0 &&
        rows.any { it.config.type == RowType.FAVORITES }

    val resetAmbient = remember(onAmbientColorChanged) {
        { onAmbientColorChanged(VaneColors.BackgroundAmbient) }
    }

    val onTileFocused = remember(onAmbientColorChanged) {
        { _: AppEntry, color: Color? ->
            onAmbientColorChanged(color ?: VaneColors.BackgroundAmbient)
        }
    }

    val focusTopLeft: () -> Unit = {
        coroutineScope.launch {
            columnState.scrollToItem(0)
            firstRowListState.scrollToItem(0)
            when {
                firstNonEmptyRowIndex >= 0 -> runCatching { firstTileFocusRequester.requestFocus() }
                hasEmptyFavoritesCta -> runCatching { emptyFavoritesCtaRequester.requestFocus() }
                else -> runCatching { topBarFallbackRequester.requestFocus() }
            }
        }
    }

    LaunchedEffect(firstNonEmptyRowIndex, hasEmptyFavoritesCta, isHomeFocused, reorderTarget == null) {
        if (isHomeFocused && reorderTarget == null) {
            withFrameNanos { }
            when {
                firstNonEmptyRowIndex >= 0 -> runCatching { rowsRequester.requestFocus() }
                hasEmptyFavoritesCta -> {
                    resetAmbient()
                    runCatching { emptyFavoritesCtaRequester.requestFocus() }
                }
                rows.isNotEmpty() -> {
                    resetAmbient()
                    runCatching { topBarFallbackRequester.requestFocus() }
                }
            }
        }
    }

    LaunchedEffect(reorderTarget, rows) {
        if (reorderTarget != null && isHomeFocused) {
            val targetRowIdx = rows.indexOfFirst { it.config.id == reorderTarget.rowId }
            if (targetRowIdx >= 0) {
                columnState.animateScrollToItem(targetRowIdx)
                runCatching { reorderingFocusRequester.requestFocus() }
            }
        }
    }

    BackHandler(enabled = isHomeFocused) {
        if (reorderTarget != null) {
            onFinishReorder()
        } else {
            focusTopLeft()
        }
    }

    Box(modifier = modifier.fillMaxSize()) {
        Column(modifier = Modifier.fillMaxSize()) {
            TopBar(
                systemStatusFlow = systemStatusFlow,
                onOpenInputs = onOpenInputs,
                onOpenAllApps = onOpenAllApps,
                onOpenSettings = onOpenSettings,
                onOpenSystemSettings = onOpenSystemSettings,
                onTopBarFocused = resetAmbient,
                fallbackFocusRequester = topBarFallbackRequester,
            )

            LazyColumn(
                state = columnState,
                contentPadding = PaddingValues(top = 18.dp, bottom = 72.dp),
                verticalArrangement = Arrangement.spacedBy(26.dp),
                modifier = Modifier
                    .fillMaxSize()
                    .weight(1f)
                    .focusRequester(rowsRequester)
                    .focusRestorer(firstTileFocusRequester),
            ) {
                itemsIndexed(
                    items = rows,
                    key = { _, row -> row.config.id },
                    contentType = { _, _ -> "launcher_row" },
                ) { rowIndex, row ->
                    val isFirstPopulatedRow = rowIndex == firstNonEmptyRowIndex
                    val rowId = row.config.id
                    val rowTitle = resolveRowTitle(row.config)
                    val rowContextMenu = remember(rowId, onOpenContextMenu) {
                        { app: AppEntry -> onOpenContextMenu(app, rowId) }
                    }
                    HomeAppRow(
                        row = row,
                        rowTitle = rowTitle,
                        tileSize = tileSize,
                        artCache = artCache,
                        listState = if (isFirstPopulatedRow) firstRowListState else null,
                        firstTileFocusRequester = if (isFirstPopulatedRow) firstTileFocusRequester else null,
                        emptyCtaFocusRequester = if (row.config.type == RowType.FAVORITES && hasEmptyFavoritesCta) {
                            emptyFavoritesCtaRequester
                        } else {
                            null
                        },
                        reorderTarget = reorderTarget,
                        reorderingFocusRequester = reorderingFocusRequester,
                        onLaunchApp = onLaunchApp,
                        onOpenContextMenu = rowContextMenu,
                        onTileFocused = onTileFocused,
                        onReorderMoveHorizontal = onReorderMoveHorizontal,
                        onReorderMoveVertical = onReorderMoveVertical,
                        onFinishReorder = onFinishReorder,
                        onOpenAllApps = onOpenAllApps,
                    )
                }
            }
        }

        if (reorderTarget != null) {
            ReorderHintBanner(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = 28.dp),
            )
        }
    }
}

@Composable
private fun HomeAppRow(
    row: ResolvedRow,
    rowTitle: String,
    tileSize: TileSize,
    artCache: AppArtCache,
    listState: LazyListState?,
    firstTileFocusRequester: FocusRequester?,
    emptyCtaFocusRequester: FocusRequester?,
    reorderTarget: ReorderTarget?,
    reorderingFocusRequester: FocusRequester,
    onLaunchApp: (AppEntry) -> Unit,
    onOpenContextMenu: (AppEntry) -> Unit,
    onTileFocused: (AppEntry, Color?) -> Unit,
    onReorderMoveHorizontal: (Int) -> Unit,
    onReorderMoveVertical: (Int) -> Unit,
    onFinishReorder: () -> Unit,
    onOpenAllApps: () -> Unit,
) {
    val rowListState = listState ?: rememberLazyListState()
    val reorderingIndex = if (reorderTarget != null && reorderTarget.rowId == row.config.id) {
        row.apps.indexOfFirst { it.packageName == reorderTarget.packageName }
    } else {
        -1
    }

    LaunchedEffect(reorderingIndex) {
        if (reorderingIndex >= 0) {
            rowListState.animateScrollToItem(reorderingIndex)
            runCatching { reorderingFocusRequester.requestFocus() }
        }
    }

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 56.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Text(
                text = rowTitle,
                style = MaterialTheme.typography.titleLarge,
                color = VaneColors.TextPrimary.copy(alpha = 0.92f),
            )
            if (row.apps.isNotEmpty()) {
                Text(
                    text = row.apps.size.toString(),
                    style = MaterialTheme.typography.labelMedium,
                    color = VaneColors.TextMuted,
                )
            }
        }

        if (row.apps.isEmpty()) {
            if (row.config.type == RowType.FAVORITES) {
                EmptyFavoritesRow(
                    tileSize = tileSize,
                    ctaFocusRequester = emptyCtaFocusRequester,
                    onOpenAllApps = onOpenAllApps,
                )
            } else {
                val emptyRes = when (row.config.type) {
                    RowType.ALL_APPS -> R.string.home_empty_all_apps
                    else -> R.string.home_empty_custom_row
                }
                Text(
                    text = stringResource(emptyRes),
                    style = MaterialTheme.typography.bodyMedium,
                    color = VaneColors.TextSecondary,
                    modifier = Modifier
                        .padding(horizontal = 56.dp)
                        .background(VaneColors.SurfaceGlass, EmptyHintShape)
                        .border(1.dp, VaneColors.SpecularRimBrush, EmptyHintShape)
                        .padding(horizontal = 18.dp, vertical = 14.dp),
                )
            }
        } else {
            LazyRow(
                state = rowListState,
                contentPadding = PaddingValues(horizontal = 56.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.spacedBy(18.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .focusRestorer(),
            ) {
                itemsIndexed(
                    items = row.apps,
                    key = { _, app -> "${row.config.id}_${app.packageName}" },
                    contentType = { _, _ -> "app_tile" },
                ) { index, app ->
                    val isThisTileReordering = reorderTarget != null &&
                        reorderTarget.rowId == row.config.id &&
                        reorderTarget.packageName == app.packageName

                    val tileModifier = when {
                        isThisTileReordering -> Modifier.focusRequester(reorderingFocusRequester)
                        index == 0 && firstTileFocusRequester != null -> Modifier.focusRequester(firstTileFocusRequester)
                        else -> Modifier
                    }
                    AppTileCard(
                        app = app,
                        tileSize = tileSize,
                        artCache = artCache,
                        onLaunch = onLaunchApp,
                        onOpenContextMenu = onOpenContextMenu,
                        modifier = tileModifier,
                        containerModifier = Modifier.animateItem(),
                        isReordering = isThisTileReordering,
                        canReorderLeft = index > 0,
                        canReorderRight = index < row.apps.lastIndex,
                        onTileFocused = onTileFocused,
                        onReorderMoveHorizontal = onReorderMoveHorizontal,
                        onReorderMoveVertical = onReorderMoveVertical,
                        onFinishReorder = onFinishReorder,
                    )
                }
            }
        }
    }
}

@Composable
private fun ReorderHintBanner(modifier: Modifier = Modifier) {
    Row(
        modifier = modifier
            .background(VaneColors.SheetBackground, CircleShape)
            .border(1.dp, VaneColors.SpecularRimBrush, CircleShape)
            .padding(horizontal = 20.dp, vertical = 10.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            painter = painterResource(R.drawable.ic_open_with),
            contentDescription = null,
            tint = VaneColors.Accent,
            modifier = Modifier.size(18.dp),
        )
        Text(
            text = stringResource(R.string.reorder_hint),
            style = MaterialTheme.typography.labelLarge,
            color = VaneColors.TextPrimary,
        )
    }
}

@Composable
private fun EmptyFavoritesRow(
    tileSize: TileSize,
    ctaFocusRequester: FocusRequester?,
    onOpenAllApps: () -> Unit,
) {
    val dimensions = tileSize.dimensions()
    Row(
        modifier = Modifier.padding(horizontal = 56.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(24.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Card(
            onClick = onOpenAllApps,
            modifier = Modifier
                .size(width = dimensions.width, height = dimensions.height)
                .then(
                    if (ctaFocusRequester != null) {
                        Modifier.focusRequester(ctaFocusRequester)
                    } else {
                        Modifier
                    },
                ),
            shape = CtaCardShape,
            colors = CardDefaults.colors(
                containerColor = VaneColors.SurfaceGlass,
                contentColor = VaneColors.TextSecondary,
                focusedContainerColor = VaneColors.FocusedContainer,
                focusedContentColor = VaneColors.FocusedContent,
                pressedContainerColor = VaneColors.Accent,
                pressedContentColor = VaneColors.FocusedContent,
            ),
            scale = CtaScale,
            border = CardDefaults.border(
                border = Border(
                    border = BorderStroke(1.dp, VaneColors.SpecularRimBrush),
                    shape = EmptyHintShape,
                ),
                focusedBorder = CtaFocusedBorder,
            ),
        ) {
            Column(
                modifier = Modifier.fillMaxSize(),
                verticalArrangement = Arrangement.Center,
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Icon(
                    painter = painterResource(R.drawable.ic_add),
                    contentDescription = null,
                    modifier = Modifier.size(24.dp),
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = stringResource(R.string.home_pin_apps_cta),
                    style = MaterialTheme.typography.labelLarge,
                )
            }
        }

        Text(
            text = stringResource(R.string.home_empty_favorites),
            style = MaterialTheme.typography.bodyMedium,
            color = VaneColors.TextSecondary,
        )
    }
}
