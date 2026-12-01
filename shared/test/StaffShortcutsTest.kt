package com.team0.queuecare

import com.team0.queuecare.ui.staff.StaffKeyCode
import com.team0.queuecare.ui.staff.StaffShortcutAction
import com.team0.queuecare.ui.staff.StaffShortcutResolver
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class StaffShortcutsTest {

    @Test
    fun `resolves primary staff console action shortcuts`() {
        assertEquals(
            StaffShortcutAction.CallNext,
            StaffShortcutResolver.resolve(
                keyCode = StaffKeyCode.N,
                utf16CodePoint = 'n'.code,
                isShiftPressed = false,
                hasModifierChord = false,
                isTextInputFocused = false,
                hasBlockingDialogOpen = false,
            ),
        )
        assertEquals(
            StaffShortcutAction.MarkDone,
            StaffShortcutResolver.resolve(
                keyCode = StaffKeyCode.D,
                utf16CodePoint = 'd'.code,
                isShiftPressed = false,
                hasModifierChord = false,
                isTextInputFocused = false,
                hasBlockingDialogOpen = false,
            ),
        )
        assertEquals(
            StaffShortcutAction.RecallCurrent,
            StaffShortcutResolver.resolve(
                keyCode = StaffKeyCode.R,
                utf16CodePoint = 'r'.code,
                isShiftPressed = false,
                hasModifierChord = false,
                isTextInputFocused = false,
                hasBlockingDialogOpen = false,
            ),
        )
        assertEquals(
            StaffShortcutAction.RequestSkipCurrent,
            StaffShortcutResolver.resolve(
                keyCode = StaffKeyCode.S,
                utf16CodePoint = 's'.code,
                isShiftPressed = false,
                hasModifierChord = false,
                isTextInputFocused = false,
                hasBlockingDialogOpen = false,
            ),
        )
    }

    @Test
    fun `resolves digit 1 to 9 department switching and question mark legend`() {
        assertEquals(
            StaffShortcutAction.SelectDepartmentIndex(0),
            StaffShortcutResolver.resolve(
                keyCode = StaffKeyCode.DIGIT_1,
                utf16CodePoint = '1'.code,
                isShiftPressed = false,
                hasModifierChord = false,
                isTextInputFocused = false,
                hasBlockingDialogOpen = false,
            ),
        )
        assertEquals(
            StaffShortcutAction.SelectDepartmentIndex(8),
            StaffShortcutResolver.resolve(
                keyCode = StaffKeyCode.DIGIT_9,
                utf16CodePoint = '9'.code,
                isShiftPressed = false,
                hasModifierChord = false,
                isTextInputFocused = false,
                hasBlockingDialogOpen = false,
            ),
        )
        assertEquals(
            StaffShortcutAction.ToggleShortcutsHelp,
            StaffShortcutResolver.resolve(
                keyCode = StaffKeyCode.SLASH,
                utf16CodePoint = '?'.code,
                isShiftPressed = true,
                hasModifierChord = false,
                isTextInputFocused = false,
                hasBlockingDialogOpen = false,
            ),
        )
    }

    @Test
    fun `suppresses shortcuts while typing in text field or holding browser modifier keys`() {
        assertNull(
            StaffShortcutResolver.resolve(
                keyCode = StaffKeyCode.N,
                utf16CodePoint = 'n'.code,
                isShiftPressed = false,
                hasModifierChord = false,
                isTextInputFocused = true,
                hasBlockingDialogOpen = false,
            ),
        )
        assertNull(
            StaffShortcutResolver.resolve(
                keyCode = StaffKeyCode.R,
                utf16CodePoint = 'r'.code,
                isShiftPressed = false,
                hasModifierChord = true,
                isTextInputFocused = false,
                hasBlockingDialogOpen = false,
            ),
        )
        assertNull(
            StaffShortcutResolver.resolve(
                keyCode = StaffKeyCode.SLASH,
                utf16CodePoint = '?'.code,
                isShiftPressed = true,
                hasModifierChord = false,
                isTextInputFocused = true,
                hasBlockingDialogOpen = false,
            ),
        )
    }

    @Test
    fun `suppresses queue shortcuts behind modal dialogs while allowing escape dismiss`() {
        assertNull(
            StaffShortcutResolver.resolve(
                keyCode = StaffKeyCode.N,
                utf16CodePoint = 'n'.code,
                isShiftPressed = false,
                hasModifierChord = false,
                isTextInputFocused = false,
                hasBlockingDialogOpen = true,
            ),
        )
        assertEquals(
            StaffShortcutAction.DismissModal,
            StaffShortcutResolver.resolve(
                keyCode = StaffKeyCode.ESCAPE,
                utf16CodePoint = 27,
                isShiftPressed = false,
                hasModifierChord = false,
                isTextInputFocused = true,
                hasBlockingDialogOpen = true,
            ),
        )
    }
}
