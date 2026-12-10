package dev.vane.launcher.ui.dialogs

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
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
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.tv.material3.Border
import androidx.tv.material3.Button
import androidx.tv.material3.ButtonDefaults
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.Text
import dev.vane.launcher.R
import dev.vane.launcher.ui.theme.VaneColors

private val InputDialogShape = RoundedCornerShape(20.dp)
private val FieldShape = RoundedCornerShape(12.dp)

@Composable
fun TextInputDialog(
    title: String,
    placeholder: String,
    initialValue: String,
    onConfirm: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    var value by remember(initialValue) { mutableStateOf(initialValue) }
    val fieldRequester = remember { FocusRequester() }
    val canSubmit = value.trim().isNotEmpty()

    BackHandler {
        onDismiss()
    }

    LaunchedEffect(Unit) {
        runCatching { fieldRequester.requestFocus() }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(VaneColors.OverlayScrim),
        contentAlignment = Alignment.Center,
    ) {
        Column(
            modifier = Modifier
                .widthIn(min = 420.dp, max = 480.dp)
                .background(VaneColors.SheetBackground, InputDialogShape)
                .border(1.dp, VaneColors.SpecularRimBrush, InputDialogShape)
                .padding(28.dp),
            verticalArrangement = Arrangement.spacedBy(18.dp),
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.headlineMedium,
                color = VaneColors.TextPrimary,
            )

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(VaneColors.SurfaceElevated, FieldShape)
                    .border(1.5.dp, VaneColors.Accent, FieldShape)
                    .padding(horizontal = 16.dp, vertical = 14.dp),
            ) {
                if (value.isEmpty()) {
                    Text(
                        text = placeholder,
                        style = MaterialTheme.typography.bodyLarge,
                        color = VaneColors.TextMuted,
                    )
                }
                BasicTextField(
                    value = value,
                    onValueChange = { value = it },
                    singleLine = true,
                    textStyle = MaterialTheme.typography.bodyLarge.copy(
                        color = VaneColors.TextPrimary,
                    ),
                    cursorBrush = SolidColor(VaneColors.Accent),
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                    keyboardActions = KeyboardActions(
                        onDone = {
                            if (canSubmit) onConfirm(value.trim())
                        },
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .focusRequester(fieldRequester),
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp, Alignment.End),
            ) {
                Button(
                    onClick = onDismiss,
                    shape = ButtonDefaults.shape(shape = FieldShape),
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
                Button(
                    onClick = { if (canSubmit) onConfirm(value.trim()) },
                    enabled = canSubmit,
                    shape = ButtonDefaults.shape(shape = FieldShape),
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
                    Text(text = stringResource(R.string.action_save))
                }
            }
        }
    }
}
