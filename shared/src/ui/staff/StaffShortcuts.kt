package com.team0.queuecare.ui.staff

import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEvent
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.isAltPressed
import androidx.compose.ui.input.key.isCtrlPressed
import androidx.compose.ui.input.key.isMetaPressed
import androidx.compose.ui.input.key.isShiftPressed
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.type
import androidx.compose.ui.input.key.utf16CodePoint

sealed interface StaffShortcutAction {
    data object CallNext : StaffShortcutAction
    data object MarkDone : StaffShortcutAction
    data object RecallCurrent : StaffShortcutAction
    data object RequestSkipCurrent : StaffShortcutAction
    data class SelectDepartmentIndex(val index: Int) : StaffShortcutAction
    data object ToggleShortcutsHelp : StaffShortcutAction
    data object DismissModal : StaffShortcutAction
}

enum class StaffKeyCode {
    N,
    D,
    R,
    S,
    SLASH,
    ESCAPE,
    DIGIT_1,
    DIGIT_2,
    DIGIT_3,
    DIGIT_4,
    DIGIT_5,
    DIGIT_6,
    DIGIT_7,
    DIGIT_8,
    DIGIT_9,
    OTHER,
}

object StaffShortcutResolver {

    fun resolve(
        keyCode: StaffKeyCode,
        utf16CodePoint: Int,
        isShiftPressed: Boolean,
        hasModifierChord: Boolean,
        isTextInputFocused: Boolean,
        hasBlockingDialogOpen: Boolean,
    ): StaffShortcutAction? {
        if (keyCode == StaffKeyCode.ESCAPE) {
            return if (hasBlockingDialogOpen) StaffShortcutAction.DismissModal else null
        }

        if (isTextInputFocused || hasModifierChord) {
            return null
        }

        val isQuestionMark = utf16CodePoint == '?'.code ||
            (keyCode == StaffKeyCode.SLASH && isShiftPressed)
        if (isQuestionMark) {
            return StaffShortcutAction.ToggleShortcutsHelp
        }

        if (hasBlockingDialogOpen) {
            return null
        }

        return when (keyCode) {
            StaffKeyCode.N -> StaffShortcutAction.CallNext
            StaffKeyCode.D -> StaffShortcutAction.MarkDone
            StaffKeyCode.R -> StaffShortcutAction.RecallCurrent
            StaffKeyCode.S -> StaffShortcutAction.RequestSkipCurrent
            StaffKeyCode.DIGIT_1 -> StaffShortcutAction.SelectDepartmentIndex(0)
            StaffKeyCode.DIGIT_2 -> StaffShortcutAction.SelectDepartmentIndex(1)
            StaffKeyCode.DIGIT_3 -> StaffShortcutAction.SelectDepartmentIndex(2)
            StaffKeyCode.DIGIT_4 -> StaffShortcutAction.SelectDepartmentIndex(3)
            StaffKeyCode.DIGIT_5 -> StaffShortcutAction.SelectDepartmentIndex(4)
            StaffKeyCode.DIGIT_6 -> StaffShortcutAction.SelectDepartmentIndex(5)
            StaffKeyCode.DIGIT_7 -> StaffShortcutAction.SelectDepartmentIndex(6)
            StaffKeyCode.DIGIT_8 -> StaffShortcutAction.SelectDepartmentIndex(7)
            StaffKeyCode.DIGIT_9 -> StaffShortcutAction.SelectDepartmentIndex(8)
            StaffKeyCode.SLASH,
            StaffKeyCode.ESCAPE,
            StaffKeyCode.OTHER,
            -> null
        }
    }

    fun fromKeyEvent(
        event: KeyEvent,
        isTextInputFocused: Boolean,
        hasBlockingDialogOpen: Boolean,
    ): StaffShortcutAction? {
        if (event.type != KeyEventType.KeyDown) return null

        val mappedKey = when (event.key) {
            Key.N -> StaffKeyCode.N
            Key.D -> StaffKeyCode.D
            Key.R -> StaffKeyCode.R
            Key.S -> StaffKeyCode.S
            Key.Slash -> StaffKeyCode.SLASH
            Key.Escape -> StaffKeyCode.ESCAPE
            Key.One, Key.NumPad1 -> StaffKeyCode.DIGIT_1
            Key.Two, Key.NumPad2 -> StaffKeyCode.DIGIT_2
            Key.Three, Key.NumPad3 -> StaffKeyCode.DIGIT_3
            Key.Four, Key.NumPad4 -> StaffKeyCode.DIGIT_4
            Key.Five, Key.NumPad5 -> StaffKeyCode.DIGIT_5
            Key.Six, Key.NumPad6 -> StaffKeyCode.DIGIT_6
            Key.Seven, Key.NumPad7 -> StaffKeyCode.DIGIT_7
            Key.Eight, Key.NumPad8 -> StaffKeyCode.DIGIT_8
            Key.Nine, Key.NumPad9 -> StaffKeyCode.DIGIT_9
            else -> StaffKeyCode.OTHER
        }

        val hasModifierChord = event.isCtrlPressed || event.isAltPressed || event.isMetaPressed
        return resolve(
            keyCode = mappedKey,
            utf16CodePoint = event.utf16CodePoint,
            isShiftPressed = event.isShiftPressed,
            hasModifierChord = hasModifierChord,
            isTextInputFocused = isTextInputFocused,
            hasBlockingDialogOpen = hasBlockingDialogOpen,
        )
    }
}
