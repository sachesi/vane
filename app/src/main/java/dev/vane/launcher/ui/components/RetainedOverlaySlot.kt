package dev.vane.launcher.ui.components

import androidx.compose.foundation.focusGroup
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.zIndex

/**
 * Keeps full-screen TV destinations composed and placed after first mount or idle pre-warm
 * so switching screens skips LazyLayout teardown/re-subcomposition while skipping draw passes
 * and blocking D-pad focus entry whenever hidden.
 */
@Composable
fun RetainedOverlaySlot(
    visible: Boolean,
    modifier: Modifier = Modifier,
    prewarm: Boolean = false,
    content: @Composable () -> Unit,
) {
    var mounted by remember { mutableStateOf(visible || prewarm) }
    if ((visible || prewarm) && !mounted) {
        mounted = true
    }
    if (!mounted) return

    Box(
        modifier = modifier
            .fillMaxSize()
            .zIndex(if (visible) 1f else 0f)
            .drawWithContent {
                if (visible) {
                    drawContent()
                }
            }
            .focusProperties {
                canFocus = visible
                onEnter = {
                    if (!visible) {
                        cancelFocusChange()
                    }
                }
            }
            .focusGroup(),
    ) {
        content()
    }
}
