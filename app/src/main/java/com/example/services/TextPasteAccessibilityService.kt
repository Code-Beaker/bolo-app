package com.example.services

import android.accessibilityservice.AccessibilityService
import android.content.Context
import android.os.Build
import android.os.Bundle
import android.view.accessibility.AccessibilityEvent
import android.view.accessibility.AccessibilityNodeInfo
import android.view.accessibility.AccessibilityWindowInfo
import com.example.utils.ClipboardHelper
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.lang.ref.WeakReference

enum class PasteResult {
    PASTED,
    INSERTED,
    BLOCKED_PASSWORD,
    NO_FOCUSED_FIELD,
    SERVICE_DISABLED,
}

/**
 * Minimal, opt-in AccessibilityService used solely when the user requests automatic pasting
 * of SuperWhisper transcriptions into the currently focused editable input field.
 *
 * Privacy guarantees:
 * - Does not log, store, or transmit screen contents or keystrokes.
 * - Strictly refuses to modify password fields.
 */
class TextPasteAccessibilityService : AccessibilityService() {

    override fun onServiceConnected() {
        super.onServiceConnected()
        serviceRef = WeakReference(this)
        _isConnected.value = true
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        // Intentionally unused: no event scraping, logging, or monitoring.
    }

    override fun onInterrupt() {
        // No continuous feedback to interrupt.
    }

    override fun onUnbind(intent: android.content.Intent?): Boolean {
        if (serviceRef?.get() === this) {
            serviceRef = null
        }
        _isConnected.value = false
        return super.onUnbind(intent)
    }

    override fun onDestroy() {
        if (serviceRef?.get() === this) {
            serviceRef = null
        }
        _isConnected.value = false
        super.onDestroy()
    }

    private fun performInsert(text: String): PasteResult {
        val target = findFocusedEditableNode() ?: return PasteResult.NO_FOCUSED_FIELD

        if (target.isPassword) {
            return PasteResult.BLOCKED_PASSWORD
        }

        // 1. Primary path: ACTION_PASTE respects cursor position, selection, and app undo stacks.
        val pasteActionSupported = target.actionList.any {
            it.id == AccessibilityNodeInfo.ACTION_PASTE
        }
        if (pasteActionSupported && target.performAction(AccessibilityNodeInfo.ACTION_PASTE)) {
            return PasteResult.PASTED
        }

        // Even if the node doesn't explicitly advertise ACTION_PASTE, try it once before fallback.
        if (!pasteActionSupported && target.performAction(AccessibilityNodeInfo.ACTION_PASTE)) {
            return PasteResult.PASTED
        }

        // 2. Fallback path: ACTION_SET_TEXT appending to existing content if editable.
        val existingRaw = target.text?.toString().orEmpty()
        val isShowingHint = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            target.isShowingHintText
        } else {
            false
        }
        val currentText = if (isShowingHint) "" else existingRaw
        val separator = if (currentText.isEmpty() || currentText.endsWith(" ") || currentText.endsWith("\n")) {
            ""
        } else {
            " "
        }
        val combined = currentText + separator + text

        val args = Bundle().apply {
            putCharSequence(AccessibilityNodeInfo.ACTION_ARGUMENT_SET_TEXT_CHARSEQUENCE, combined)
        }
        if (target.performAction(AccessibilityNodeInfo.ACTION_SET_TEXT, args)) {
            val selectionArgs = Bundle().apply {
                putInt(AccessibilityNodeInfo.ACTION_ARGUMENT_SELECTION_START_INT, combined.length)
                putInt(AccessibilityNodeInfo.ACTION_ARGUMENT_SELECTION_END_INT, combined.length)
            }
            target.performAction(AccessibilityNodeInfo.ACTION_SET_SELECTION, selectionArgs)
            return PasteResult.INSERTED
        }

        return PasteResult.NO_FOCUSED_FIELD
    }

    private fun findFocusedEditableNode(): AccessibilityNodeInfo? {
        // First check active window's input focus
        rootInActiveWindow?.findFocus(AccessibilityNodeInfo.FOCUS_INPUT)?.let { focused ->
            if (focused.isEditable) return focused
        }

        // Fallback: inspect interactive application windows (skips our non-focusable overlay)
        val appWindows = windows.orEmpty()
            .filter { it.type == AccessibilityWindowInfo.TYPE_APPLICATION }
            .sortedByDescending { it.isFocused || it.isActive }

        for (window in appWindows) {
            val root = window.root ?: continue
            val focused = root.findFocus(AccessibilityNodeInfo.FOCUS_INPUT)
            if (focused != null && focused.isEditable) {
                return focused
            }
        }

        return null
    }

    companion object {
        @Volatile
        private var serviceRef: WeakReference<TextPasteAccessibilityService>? = null

        private val _isConnected = MutableStateFlow(false)
        val isConnected: StateFlow<Boolean> = _isConnected.asStateFlow()

        /**
         * Copies [text] to the Android clipboard and attempts to paste/insert it into the
         * currently focused editable field via [TextPasteAccessibilityService].
         */
        fun insertTextIntoFocusedField(context: Context, text: String): PasteResult {
            if (text.isBlank()) return PasteResult.NO_FOCUSED_FIELD
            ClipboardHelper.copyText(context, text, showToast = false)

            val service = serviceRef?.get() ?: return PasteResult.SERVICE_DISABLED
            return try {
                service.performInsert(text)
            } catch (_: Exception) {
                PasteResult.NO_FOCUSED_FIELD
            }
        }

        fun userMessageFor(result: PasteResult): String = when (result) {
            PasteResult.PASTED -> "Pasted into input field"
            PasteResult.INSERTED -> "Inserted into input field"
            PasteResult.BLOCKED_PASSWORD -> "Password field skipped — copied to clipboard"
            PasteResult.NO_FOCUSED_FIELD -> "Copied — tap an input field & press Paste"
            PasteResult.SERVICE_DISABLED -> "Copied — enable Auto-Paste in Floating Mic settings"
        }
    }
}
