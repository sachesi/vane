package dev.vane.launcher.ui.dialogs

import androidx.activity.compose.BackHandler
import androidx.annotation.DrawableRes
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.tv.material3.Border
import androidx.tv.material3.Icon
import androidx.tv.material3.ListItem
import androidx.tv.material3.ListItemDefaults
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.Text
import dev.vane.launcher.R
import dev.vane.launcher.model.ContextMenuTarget
import dev.vane.launcher.model.RowConfig
import dev.vane.launcher.model.RowType
import dev.vane.launcher.ui.theme.VaneColors
import dev.vane.launcher.ui.theme.resolveRowTitle

private val SheetShape = RoundedCornerShape(20.dp)
private val ItemShape = RoundedCornerShape(12.dp)
private val SheetScrimBrush = Brush.horizontalGradient(
    0.0f to Color.Black.copy(alpha = 0.35f),
    0.55f to Color.Black.copy(alpha = 0.72f),
    1.0f to Color.Black.copy(alpha = 0.88f),
)

@Composable
fun AppContextMenuDialog(
    target: ContextMenuTarget,
    availableRows: List<RowConfig>,
    onTogglePin: () -> Unit,
    onStartReorder: () -> Unit,
    onMoveToRow: (String) -> Unit,
    onHideApp: () -> Unit,
    onAppInfo: () -> Unit,
    onUninstall: () -> Unit,
    onDismiss: () -> Unit,
) {
    var selectingRow by remember(target.app.packageName) { mutableStateOf(false) }
    val firstActionRequester = remember { FocusRequester() }
    val confirmKeyGuard = remember(target.app.packageName) { OrphanConfirmKeyGuard() }
    val destinationRows = remember(availableRows, target.sourceRowId) {
        availableRows.filter { row ->
            row.type != RowType.ALL_APPS && row.id != target.sourceRowId
        }
    }

    BackHandler {
        if (selectingRow) {
            selectingRow = false
        } else {
            onDismiss()
        }
    }

    LaunchedEffect(selectingRow, target.app.packageName) {
        runCatching { firstActionRequester.requestFocus() }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(SheetScrimBrush)
            .onPreviewKeyEvent { confirmKeyGuard.shouldConsume(it) }
            .padding(28.dp),
        contentAlignment = Alignment.CenterEnd,
    ) {
        Column(
            modifier = Modifier
                .width(380.dp)
                .fillMaxHeight()
                .background(VaneColors.SheetBackground, SheetShape)
                .border(1.dp, VaneColors.SpecularRimBrush, SheetShape)
                .padding(horizontal = 24.dp, vertical = 28.dp)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Text(
                text = if (selectingRow) {
                    stringResource(R.string.move_to_row_title)
                } else {
                    target.app.label
                },
                style = MaterialTheme.typography.headlineMedium,
                color = VaneColors.TextPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = target.app.packageName,
                style = MaterialTheme.typography.bodyMedium,
                color = VaneColors.TextMuted,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )

            Box(
                modifier = Modifier
                    .padding(vertical = 8.dp)
                    .fillMaxWidth()
                    .height(1.dp)
                    .background(VaneColors.HairlineBorder),
            )

            if (selectingRow) {
                MoveToRowPickerContent(
                    destinationRows = destinationRows,
                    firstItemRequester = firstActionRequester,
                    onSelectRow = onMoveToRow,
                    onBack = { selectingRow = false },
                )
            } else {
                ContextMenuMainActions(
                    target = target,
                    firstItemRequester = firstActionRequester,
                    onTogglePin = onTogglePin,
                    onStartReorder = onStartReorder,
                    onChooseRow = { selectingRow = true },
                    onHideApp = onHideApp,
                    onAppInfo = onAppInfo,
                    onUninstall = onUninstall,
                )
            }
        }
    }
}

@Composable
private fun ContextMenuMainActions(
    target: ContextMenuTarget,
    firstItemRequester: FocusRequester,
    onTogglePin: () -> Unit,
    onStartReorder: () -> Unit,
    onChooseRow: () -> Unit,
    onHideApp: () -> Unit,
    onAppInfo: () -> Unit,
    onUninstall: () -> Unit,
) {
    SheetActionItem(
        label = stringResource(if (target.isPinned) R.string.action_unpin else R.string.action_pin),
        iconRes = R.drawable.ic_push_pin,
        onClick = onTogglePin,
        modifier = Modifier.focusRequester(firstItemRequester),
    )
    if (target.canReorder) {
        SheetActionItem(
            label = stringResource(R.string.action_reorder),
            iconRes = R.drawable.ic_open_with,
            onClick = onStartReorder,
        )
    }
    SheetActionItem(
        label = stringResource(R.string.action_move_to_row),
        iconRes = R.drawable.ic_move_to_row,
        onClick = onChooseRow,
    )
    SheetActionItem(
        label = stringResource(R.string.action_hide_app),
        iconRes = R.drawable.ic_visibility_off,
        onClick = onHideApp,
    )
    SheetActionItem(
        label = stringResource(R.string.action_app_info),
        iconRes = R.drawable.ic_info,
        onClick = onAppInfo,
    )
    SheetActionItem(
        label = stringResource(R.string.action_uninstall),
        iconRes = R.drawable.ic_delete,
        onClick = onUninstall,
        isDestructive = true,
    )
}

@Composable
private fun MoveToRowPickerContent(
    destinationRows: List<RowConfig>,
    firstItemRequester: FocusRequester,
    onSelectRow: (String) -> Unit,
    onBack: () -> Unit,
) {
    if (destinationRows.isEmpty()) {
        Text(
            text = stringResource(R.string.move_to_row_empty),
            style = MaterialTheme.typography.bodyMedium,
            color = VaneColors.TextSecondary,
            modifier = Modifier.padding(vertical = 8.dp),
        )
    } else {
        destinationRows.forEachIndexed { index, row ->
            SheetActionItem(
                label = resolveRowTitle(row),
                iconRes = R.drawable.ic_move_to_row,
                onClick = { onSelectRow(row.id) },
                modifier = if (index == 0) Modifier.focusRequester(firstItemRequester) else Modifier,
            )
        }
    }

    SheetActionItem(
        label = stringResource(R.string.action_back),
        iconRes = R.drawable.ic_arrow_back,
        onClick = onBack,
        modifier = if (destinationRows.isEmpty()) Modifier.focusRequester(firstItemRequester) else Modifier,
    )
}

@Composable
private fun SheetActionItem(
    label: String,
    @DrawableRes iconRes: Int,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    isDestructive: Boolean = false,
) {
    ListItem(
        selected = false,
        onClick = onClick,
        modifier = modifier.fillMaxWidth(),
        leadingContent = {
            Icon(
                painter = painterResource(iconRes),
                contentDescription = null,
                modifier = Modifier.size(19.dp),
            )
        },
        headlineContent = {
            Text(
                text = label,
                style = MaterialTheme.typography.titleMedium,
            )
        },
        shape = ListItemDefaults.shape(shape = ItemShape),
        colors = ListItemDefaults.colors(
            containerColor = VaneColors.SurfaceGlass,
            contentColor = if (isDestructive) VaneColors.Danger else VaneColors.TextPrimary,
            focusedContainerColor = if (isDestructive) {
                VaneColors.Danger
            } else {
                VaneColors.FocusedContainer
            },
            focusedContentColor = VaneColors.FocusedContent,
        ),
        scale = ListItemDefaults.scale(focusedScale = 1.03f, pressedScale = 1.0f),
        border = ListItemDefaults.border(
            border = Border.None,
            focusedBorder = Border.None,
            pressedBorder = Border.None,
        ),
    )
}
