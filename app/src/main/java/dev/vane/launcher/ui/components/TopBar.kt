package dev.vane.launcher.ui.components

import androidx.annotation.DrawableRes
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.tv.material3.Border
import androidx.tv.material3.Button
import androidx.tv.material3.ButtonDefaults
import androidx.tv.material3.Icon
import androidx.tv.material3.IconButton
import androidx.tv.material3.IconButtonDefaults
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.Text
import dev.vane.launcher.R
import dev.vane.launcher.model.NetworkKind
import dev.vane.launcher.model.SystemStatus
import dev.vane.launcher.ui.theme.VaneColors
import kotlinx.coroutines.flow.StateFlow

private val PillButtonShape = ButtonDefaults.shape(shape = CircleShape)
private val PillButtonScale = ButtonDefaults.scale(focusedScale = 1.05f, pressedScale = 1.0f)
private val PillContentPadding = PaddingValues(horizontal = 15.dp, vertical = 9.dp)
private val IconPillShape = IconButtonDefaults.shape(shape = CircleShape)
private val IconPillScale = IconButtonDefaults.scale(focusedScale = 1.08f, pressedScale = 1.0f)

@Composable
fun TopBar(
    systemStatusFlow: StateFlow<SystemStatus>,
    onOpenInputs: () -> Unit,
    onOpenAllApps: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenSystemSettings: () -> Unit,
    onTopBarFocused: () -> Unit,
    fallbackFocusRequester: FocusRequester,
    modifier: Modifier = Modifier,
) {
    val systemStatus by systemStatusFlow.collectAsStateWithLifecycle()

    Row(
        modifier = modifier
            .fillMaxWidth()
            .onFocusChanged { if (it.hasFocus) onTopBarFocused() }
            .padding(horizontal = 56.dp, vertical = 26.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.padding(end = 18.dp),
            ) {
                Icon(
                    painter = painterResource(R.drawable.ic_launcher_foreground),
                    contentDescription = null,
                    tint = VaneColors.Accent,
                    modifier = Modifier.size(26.dp),
                )
                Text(
                    text = stringResource(R.string.app_name),
                    style = MaterialTheme.typography.titleLarge,
                    color = VaneColors.TextPrimary.copy(alpha = 0.88f),
                )
            }

            if (systemStatus.hdmiInputs.isNotEmpty()) {
                TopBarGhostButton(
                    iconRes = R.drawable.ic_input,
                    label = stringResource(R.string.top_bar_inputs),
                    onClick = onOpenInputs,
                )
            }
            TopBarGhostButton(
                iconRes = R.drawable.ic_apps,
                label = stringResource(R.string.top_bar_all_apps),
                onClick = onOpenAllApps,
                modifier = Modifier.focusRequester(fallbackFocusRequester),
            )
            TopBarGhostButton(
                iconRes = R.drawable.ic_settings,
                label = stringResource(R.string.top_bar_settings),
                onClick = onOpenSettings,
            )
        }

        Row(
            horizontalArrangement = Arrangement.spacedBy(14.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconButton(
                onClick = onOpenSystemSettings,
                shape = IconPillShape,
                scale = IconPillScale,
                colors = IconButtonDefaults.colors(
                    containerColor = Color.Transparent,
                    contentColor = VaneColors.TextSecondary,
                    focusedContainerColor = VaneColors.FocusedContainer,
                    focusedContentColor = VaneColors.FocusedContent,
                    pressedContainerColor = VaneColors.Accent,
                    pressedContentColor = VaneColors.FocusedContent,
                ),
                border = IconButtonDefaults.border(
                    border = Border.None,
                    focusedBorder = Border.None,
                    pressedBorder = Border.None,
                ),
            ) {
                Icon(
                    painter = painterResource(R.drawable.ic_system_settings),
                    contentDescription = stringResource(R.string.top_bar_system_settings),
                    modifier = Modifier.size(19.dp),
                )
            }

            NetworkIndicator(network = systemStatus.network)

            Box(
                modifier = Modifier
                    .width(1.dp)
                    .height(26.dp)
                    .background(VaneColors.HairlineBorder),
            )

            Column(horizontalAlignment = Alignment.End) {
                Text(
                    text = systemStatus.formattedTime,
                    style = MaterialTheme.typography.displaySmall,
                    color = VaneColors.TextPrimary,
                )
                if (systemStatus.formattedDate.isNotEmpty()) {
                    Text(
                        text = systemStatus.formattedDate,
                        style = MaterialTheme.typography.labelMedium,
                        color = VaneColors.TextSecondary,
                    )
                }
            }
        }
    }
}

@Composable
private fun TopBarGhostButton(
    @DrawableRes iconRes: Int,
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Button(
        onClick = onClick,
        modifier = modifier,
        shape = PillButtonShape,
        contentPadding = PillContentPadding,
        colors = ButtonDefaults.colors(
            containerColor = Color.Transparent,
            contentColor = VaneColors.TextSecondary,
            focusedContainerColor = VaneColors.FocusedContainer,
            focusedContentColor = VaneColors.FocusedContent,
            pressedContainerColor = VaneColors.Accent,
            pressedContentColor = VaneColors.FocusedContent,
        ),
        scale = PillButtonScale,
        border = ButtonDefaults.border(
            border = Border.None,
            focusedBorder = Border.None,
            pressedBorder = Border.None,
        ),
    ) {
        Icon(
            painter = painterResource(iconRes),
            contentDescription = null,
            modifier = Modifier.size(16.dp),
        )
        Spacer(modifier = Modifier.width(7.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge,
        )
    }
}

@Composable
private fun NetworkIndicator(network: NetworkKind) {
    val (iconRes, contentDescriptionRes, tint) = when (network) {
        NetworkKind.ETHERNET -> Triple(
            R.drawable.ic_ethernet,
            R.string.top_bar_network_ethernet,
            VaneColors.Accent,
        )
        NetworkKind.WIFI -> Triple(
            R.drawable.ic_wifi,
            R.string.top_bar_network_wifi,
            VaneColors.TextSecondary,
        )
        NetworkKind.OFFLINE -> Triple(
            R.drawable.ic_wifi_off,
            R.string.top_bar_network_offline,
            VaneColors.Danger.copy(alpha = 0.85f),
        )
    }

    Icon(
        painter = painterResource(iconRes),
        contentDescription = stringResource(contentDescriptionRes),
        tint = tint,
        modifier = Modifier.size(20.dp),
    )
}
