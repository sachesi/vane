package dev.vane.launcher.ui.allapps

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.focusRestorer
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.tv.material3.Border
import androidx.tv.material3.Button
import androidx.tv.material3.ButtonDefaults
import androidx.tv.material3.Icon
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.Text
import dev.vane.launcher.R
import dev.vane.launcher.data.AppArtCache
import dev.vane.launcher.model.AppEntry
import dev.vane.launcher.model.TileSize
import dev.vane.launcher.ui.components.AppTileCard
import dev.vane.launcher.ui.theme.VaneColors
import dev.vane.launcher.ui.theme.dimensions

private val BackPillShape = ButtonDefaults.shape(shape = CircleShape)
private val BackPillPadding = PaddingValues(horizontal = 16.dp, vertical = 9.dp)

@Composable
fun AllAppsOverlay(
    apps: List<AppEntry>,
    tileSize: TileSize,
    artCache: AppArtCache,
    isVisible: Boolean,
    isContextMenuOpen: Boolean,
    onLaunchApp: (AppEntry) -> Unit,
    onOpenContextMenu: (AppEntry) -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val gridRequester = remember { FocusRequester() }
    val firstTileRequester = remember { FocusRequester() }
    val backButtonRequester = remember { FocusRequester() }
    val dimensions = tileSize.dimensions()

    BackHandler(enabled = isVisible && !isContextMenuOpen) {
        onClose()
    }

    LaunchedEffect(isVisible, isContextMenuOpen, apps.isEmpty()) {
        if (isVisible && !isContextMenuOpen) {
            withFrameNanos { }
            val requester = if (apps.isNotEmpty()) gridRequester else backButtonRequester
            runCatching { requester.requestFocus() }
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(VaneColors.Background)
            .padding(horizontal = 56.dp, vertical = 32.dp),
        verticalArrangement = Arrangement.spacedBy(24.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(18.dp),
            ) {
                Button(
                    onClick = onClose,
                    modifier = Modifier.focusRequester(backButtonRequester),
                    shape = BackPillShape,
                    contentPadding = BackPillPadding,
                    colors = ButtonDefaults.colors(
                        containerColor = VaneColors.SurfaceGlass,
                        contentColor = VaneColors.TextSecondary,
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
                        painter = painterResource(R.drawable.ic_arrow_back),
                        contentDescription = null,
                        modifier = Modifier.size(16.dp),
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = stringResource(R.string.action_back),
                        style = MaterialTheme.typography.labelLarge,
                    )
                }

                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = stringResource(R.string.all_apps_title),
                        style = MaterialTheme.typography.headlineMedium,
                        color = VaneColors.TextPrimary,
                    )
                    Text(
                        text = pluralStringResource(R.plurals.app_count, apps.size, apps.size),
                        style = MaterialTheme.typography.bodyMedium,
                        color = VaneColors.TextMuted,
                    )
                }
            }

            Text(
                text = stringResource(R.string.all_apps_hint),
                style = MaterialTheme.typography.bodyMedium,
                color = VaneColors.TextMuted,
            )
        }

        if (apps.isEmpty()) {
            Text(
                text = stringResource(R.string.home_empty_all_apps),
                style = MaterialTheme.typography.bodyLarge,
                color = VaneColors.TextSecondary,
                modifier = Modifier.padding(top = 24.dp),
            )
        } else {
            LazyVerticalGrid(
                columns = GridCells.Adaptive(minSize = dimensions.width + 6.dp),
                contentPadding = PaddingValues(top = 10.dp, bottom = 40.dp, start = 6.dp, end = 6.dp),
                horizontalArrangement = Arrangement.spacedBy(18.dp),
                verticalArrangement = Arrangement.spacedBy(20.dp),
                modifier = Modifier
                    .fillMaxSize()
                    .focusRequester(gridRequester)
                    .focusRestorer(firstTileRequester),
            ) {
                itemsIndexed(
                    items = apps,
                    key = { _, app -> app.packageName },
                    contentType = { _, _ -> "all_apps_tile" },
                ) { index, app ->
                    val tileModifier = if (index == 0) {
                        Modifier.focusRequester(firstTileRequester)
                    } else {
                        Modifier
                    }
                    AppTileCard(
                        app = app,
                        tileSize = tileSize,
                        artCache = artCache,
                        onLaunch = onLaunchApp,
                        onOpenContextMenu = onOpenContextMenu,
                        modifier = tileModifier,
                        fillGridCell = true,
                    )
                }
            }
        }
    }
}
