package dev.vane.launcher.ui.dialogs

import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class OrphanConfirmKeyGuardTest {

    @Test
    fun swallowsOrphanReleaseAndLongPressRepeatsThenAllowsFreshPress() {
        val guard = OrphanConfirmKeyGuard()

        // Trailing repeats while user still holds OK after long-press opened the menu
        assertTrue(guard.shouldConsume(Key.DirectionCenter, KeyEventType.KeyDown, repeatCount = 1))
        assertTrue(guard.shouldConsume(Key.DirectionCenter, KeyEventType.KeyDown, repeatCount = 2))

        // Releasing OK after long-press must be swallowed so the first item is not clicked
        assertTrue(guard.shouldConsume(Key.DirectionCenter, KeyEventType.KeyUp, repeatCount = 0))

        // Subsequent intentional press inside the dialog passes through cleanly
        assertFalse(guard.shouldConsume(Key.DirectionCenter, KeyEventType.KeyDown, repeatCount = 0))
        assertFalse(guard.shouldConsume(Key.DirectionCenter, KeyEventType.KeyUp, repeatCount = 0))

        // Another stray KeyUp without a preceding KeyDown is again swallowed
        assertTrue(guard.shouldConsume(Key.Enter, KeyEventType.KeyUp, repeatCount = 0))
    }

    @Test
    fun ignoresNonConfirmKeys() {
        val guard = OrphanConfirmKeyGuard()
        assertFalse(guard.shouldConsume(Key.DirectionDown, KeyEventType.KeyDown, repeatCount = 0))
        assertFalse(guard.shouldConsume(Key.DirectionDown, KeyEventType.KeyUp, repeatCount = 0))
        assertFalse(guard.shouldConsume(Key.Back, KeyEventType.KeyUp, repeatCount = 0))
    }
}
