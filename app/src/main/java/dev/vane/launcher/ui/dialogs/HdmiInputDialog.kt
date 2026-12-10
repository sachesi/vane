package dev.vane.launcher.ui.dialogs

import androidx.activity.compose.BackHandler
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
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.tv.material3.Border
import androidx.tv.material3.Button
import androidx.tv.material3.ButtonDefaults
import androidx.tv.material3.Icon
import androidx.tv.material3.ListItem
import androidx.tv.material3.ListItemDefaults
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.Text
import dev.vane.launcher.R
import dev.vane.launcher.model.HdmiInput
import dev.vane.launcher.ui.theme.VaneColors

private val HdmiSheetShape = RoundedCornerShape(20.dp)
private val HdmiItemShape = RoundedCornerShape(12.dp)
private val HdmiScrimBrush = Brush.horizontalGradient(
    0.0f to Color.Black.copy(alpha = 0.35f),
    0.55f to Color.Black.copy(alpha = 0.72f),
    1.0f to Color.Black.copy(alpha = 0.88f),
)

@Composable
fun HdmiInputDialog(
    inputs: List<HdmiInput>,
    onSelectInput: (HdmiInput) -> Unit,
    onDismiss: () -> Unit,
) {
    val firstRequester = remember { FocusRequester() }

    BackHandler {
        onDismiss()
    }

    LaunchedEffect(Unit) {
        runCatching { firstRequester.requestFocus() }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(HdmiScrimBrush)
            .padding(28.dp),
        contentAlignment = Alignment.CenterEnd,
    ) {
        Column(
            modifier = Modifier
                .width(360.dp)
                .fillMaxHeight()
                .background(VaneColors.SheetBackground, HdmiSheetShape)
                .border(1.dp, VaneColors.SpecularRimBrush, HdmiSheetShape)
                .padding(horizontal = 24.dp, vertical = 28.dp)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Text(
                text = stringResource(R.string.hdmi_dialog_title),
                style = MaterialTheme.typography.headlineMedium,
                color = VaneColors.TextPrimary,
            )

            Box(
                modifier = Modifier
                    .padding(vertical = 6.dp)
                    .fillMaxWidth()
                    .height(1.dp)
                    .background(VaneColors.HairlineBorder),
            )

            if (inputs.isEmpty()) {
                Text(
                    text = stringResource(R.string.hdmi_dialog_empty),
                    style = MaterialTheme.typography.bodyMedium,
                    color = VaneColors.TextSecondary,
                )
            } else {
                inputs.forEachIndexed { index, input ->
                    ListItem(
                        selected = false,
                        onClick = { onSelectInput(input) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .then(if (index == 0) Modifier.focusRequester(firstRequester) else Modifier),
                        leadingContent = {
                            Icon(
                                painter = painterResource(R.drawable.ic_input),
                                contentDescription = null,
                                modifier = Modifier.size(19.dp),
                            )
                        },
                        headlineContent = {
                            Text(
                                text = input.label,
                                style = MaterialTheme.typography.titleMedium,
                            )
                        },
                        shape = ListItemDefaults.shape(shape = HdmiItemShape),
                        colors = ListItemDefaults.colors(
                            containerColor = VaneColors.SurfaceGlass,
                            contentColor = VaneColors.TextPrimary,
                            focusedContainerColor = VaneColors.FocusedContainer,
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
            }

            Button(
                onClick = onDismiss,
                modifier = Modifier
                    .padding(top = 8.dp)
                    .then(if (inputs.isEmpty()) Modifier.focusRequester(firstRequester) else Modifier),
                shape = ButtonDefaults.shape(shape = HdmiItemShape),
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
                Text(text = stringResource(R.string.action_cancel))
            }
        }
    }
}
