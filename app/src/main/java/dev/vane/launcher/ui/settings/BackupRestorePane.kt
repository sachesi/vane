package dev.vane.launcher.ui.settings

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.tv.material3.Border
import androidx.tv.material3.Button
import androidx.tv.material3.ButtonDefaults
import androidx.tv.material3.Icon
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.Text
import dev.vane.launcher.R
import dev.vane.launcher.ui.theme.VaneColors

private val BackupCardShape = RoundedCornerShape(14.dp)
private val BackupButtonShape = ButtonDefaults.shape(shape = CircleShape)

@Composable
fun BackupRestorePane(
    onExportConfig: () -> Unit,
    onImportConfig: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier.fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(20.dp),
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(
                text = stringResource(R.string.backup_title),
                style = MaterialTheme.typography.headlineMedium,
                color = VaneColors.TextPrimary,
            )
            Text(
                text = stringResource(R.string.backup_subtitle),
                style = MaterialTheme.typography.bodyMedium,
                color = VaneColors.TextSecondary,
            )
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(VaneColors.Surface, BackupCardShape)
                .border(1.dp, VaneColors.SpecularRimBrush, BackupCardShape)
                .padding(22.dp),
            horizontalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Button(
                onClick = onExportConfig,
                shape = BackupButtonShape,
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
                    painter = painterResource(R.drawable.ic_file_upload),
                    contentDescription = null,
                    modifier = Modifier.size(18.dp),
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(text = stringResource(R.string.backup_export_button))
            }

            Button(
                onClick = onImportConfig,
                shape = BackupButtonShape,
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
                Icon(
                    painter = painterResource(R.drawable.ic_file_download),
                    contentDescription = null,
                    modifier = Modifier.size(18.dp),
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(text = stringResource(R.string.backup_import_button))
            }
        }
    }
}
