package dev.vane.launcher.ui.settings

import androidx.annotation.DrawableRes
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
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
import dev.vane.launcher.model.ResolvedRow
import dev.vane.launcher.model.RowConfig
import dev.vane.launcher.model.RowType
import dev.vane.launcher.ui.theme.VaneColors
import dev.vane.launcher.ui.theme.resolveRowTitle

private val CardShape = RoundedCornerShape(14.dp)
private val ControlShape = RoundedCornerShape(10.dp)
private val PillActionShape = ButtonDefaults.shape(shape = CircleShape)

@Composable
fun RowManagerPane(
    rows: List<ResolvedRow>,
    onAddRowClick: () -> Unit,
    onRenameRowClick: (RowConfig) -> Unit,
    onMoveRowUp: (String) -> Unit,
    onMoveRowDown: (String) -> Unit,
    onDeleteRow: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier.fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(20.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(20.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Text(
                    text = stringResource(R.string.rows_title),
                    style = MaterialTheme.typography.headlineMedium,
                    color = VaneColors.TextPrimary,
                )
                Text(
                    text = stringResource(R.string.rows_subtitle),
                    style = MaterialTheme.typography.bodyMedium,
                    color = VaneColors.TextSecondary,
                )
            }

            Button(
                onClick = onAddRowClick,
                shape = PillActionShape,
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
                    painter = painterResource(R.drawable.ic_add),
                    contentDescription = null,
                    modifier = Modifier.size(18.dp),
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(text = stringResource(R.string.rows_add_button))
            }
        }

        LazyColumn(
            contentPadding = PaddingValues(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier.fillMaxSize(),
        ) {
            itemsIndexed(
                items = rows,
                key = { _, row -> row.config.id },
            ) { index, resolved ->
                RowManagerCard(
                    row = resolved,
                    canMoveUp = index > 0,
                    canMoveDown = index < rows.lastIndex,
                    onRename = { onRenameRowClick(resolved.config) },
                    onMoveUp = { onMoveRowUp(resolved.config.id) },
                    onMoveDown = { onMoveRowDown(resolved.config.id) },
                    onDelete = { onDeleteRow(resolved.config.id) },
                )
            }
        }
    }
}

@Composable
private fun RowManagerCard(
    row: ResolvedRow,
    canMoveUp: Boolean,
    canMoveDown: Boolean,
    onRename: () -> Unit,
    onMoveUp: () -> Unit,
    onMoveDown: () -> Unit,
    onDelete: () -> Unit,
) {
    val isCustom = row.config.type == RowType.CUSTOM
    val subtitle = pluralStringResource(R.plurals.app_count, row.apps.size, row.apps.size)

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(VaneColors.Surface, CardShape)
            .border(1.dp, VaneColors.SpecularRimBrush, CardShape)
            .padding(horizontal = 22.dp, vertical = 16.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = resolveRowTitle(row.config),
                    style = MaterialTheme.typography.titleMedium,
                    color = VaneColors.TextPrimary,
                )
                if (!isCustom) {
                    Text(
                        text = stringResource(R.string.rows_badge_default),
                        style = MaterialTheme.typography.labelMedium,
                        color = VaneColors.Accent,
                        modifier = Modifier
                            .background(VaneColors.AccentContainer, CircleShape)
                            .padding(horizontal = 9.dp, vertical = 2.dp),
                    )
                }
            }
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodyMedium,
                color = VaneColors.TextMuted,
            )
        }

        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            RowControlIconButton(
                iconRes = R.drawable.ic_edit,
                contentDescription = stringResource(R.string.rows_action_rename),
                enabled = true,
                onClick = onRename,
            )
            RowControlIconButton(
                iconRes = R.drawable.ic_arrow_upward,
                contentDescription = stringResource(R.string.rows_action_move_up),
                enabled = canMoveUp,
                onClick = onMoveUp,
            )
            RowControlIconButton(
                iconRes = R.drawable.ic_arrow_downward,
                contentDescription = stringResource(R.string.rows_action_move_down),
                enabled = canMoveDown,
                onClick = onMoveDown,
            )
            if (isCustom) {
                RowControlIconButton(
                    iconRes = R.drawable.ic_delete,
                    contentDescription = stringResource(R.string.rows_action_delete),
                    enabled = true,
                    isDestructive = true,
                    onClick = onDelete,
                )
            }
        }
    }
}

@Composable
private fun RowControlIconButton(
    @DrawableRes iconRes: Int,
    contentDescription: String,
    enabled: Boolean,
    onClick: () -> Unit,
    isDestructive: Boolean = false,
) {
    IconButton(
        onClick = onClick,
        enabled = enabled,
        shape = IconButtonDefaults.shape(shape = ControlShape),
        colors = IconButtonDefaults.colors(
            containerColor = VaneColors.SurfaceGlass,
            contentColor = if (isDestructive) VaneColors.Danger else VaneColors.TextPrimary,
            focusedContainerColor = if (isDestructive) {
                VaneColors.Danger
            } else {
                VaneColors.FocusedContainer
            },
            focusedContentColor = VaneColors.FocusedContent,
            disabledContainerColor = VaneColors.Surface,
            disabledContentColor = VaneColors.TextMuted.copy(alpha = 0.35f),
        ),
        border = IconButtonDefaults.border(
            border = Border.None,
            focusedBorder = Border.None,
            pressedBorder = Border.None,
        ),
    ) {
        Icon(
            painter = painterResource(iconRes),
            contentDescription = contentDescription,
            modifier = Modifier.size(18.dp),
        )
    }
}
