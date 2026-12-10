package dev.vane.launcher.ui.settings

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.tv.material3.Border
import androidx.tv.material3.Button
import androidx.tv.material3.ButtonDefaults
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.Text
import dev.vane.launcher.R
import dev.vane.launcher.model.HiddenAppItem
import dev.vane.launcher.ui.theme.VaneColors

private val HiddenCardShape = RoundedCornerShape(14.dp)
private val UnhideButtonShape = ButtonDefaults.shape(shape = CircleShape)

@Composable
fun HiddenAppsPane(
    hiddenApps: List<HiddenAppItem>,
    onUnhideApp: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier.fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(20.dp),
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(
                text = stringResource(R.string.hidden_title),
                style = MaterialTheme.typography.headlineMedium,
                color = VaneColors.TextPrimary,
            )
            Text(
                text = stringResource(R.string.hidden_subtitle),
                style = MaterialTheme.typography.bodyMedium,
                color = VaneColors.TextSecondary,
            )
        }

        if (hiddenApps.isEmpty()) {
            Text(
                text = stringResource(R.string.hidden_empty),
                style = MaterialTheme.typography.bodyLarge,
                color = VaneColors.TextSecondary,
                modifier = Modifier
                    .background(VaneColors.Surface, HiddenCardShape)
                    .border(1.dp, VaneColors.SpecularRimBrush, HiddenCardShape)
                    .padding(horizontal = 22.dp, vertical = 18.dp),
            )
        } else {
            LazyColumn(
                contentPadding = PaddingValues(bottom = 24.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.fillMaxSize(),
            ) {
                items(
                    items = hiddenApps,
                    key = { it.packageName },
                ) { item ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(VaneColors.Surface, HiddenCardShape)
                            .border(1.dp, VaneColors.SpecularRimBrush, HiddenCardShape)
                            .padding(horizontal = 22.dp, vertical = 16.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(2.dp),
                        ) {
                            Text(
                                text = item.label ?: item.packageName,
                                style = MaterialTheme.typography.titleMedium,
                                color = VaneColors.TextPrimary,
                            )
                            Text(
                                text = item.packageName,
                                style = MaterialTheme.typography.bodyMedium,
                                color = VaneColors.TextMuted,
                            )
                        }

                        Button(
                            onClick = { onUnhideApp(item.packageName) },
                            shape = UnhideButtonShape,
                            colors = ButtonDefaults.colors(
                                containerColor = VaneColors.SurfaceGlass,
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
                            Text(text = stringResource(R.string.hidden_action_unhide))
                        }
                    }
                }
            }
        }
    }
}
