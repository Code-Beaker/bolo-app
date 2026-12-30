package com.example.services

import android.accessibilityservice.AccessibilityService
import android.content.Context
import android.graphics.Rect
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.view.accessibility.AccessibilityEvent
import android.view.accessibility.AccessibilityNodeInfo
import android.view.accessibility.AccessibilityWindowInfo
import com.example.utils.ClipboardHelper
import kotlinx.coroutines.delay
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
 * of Bolo! transcriptions into the currently focused editable input field.
 *
 * Privacy guarantees:
 * - Does not log, store, or transmit screen contents or keystrokes.
 * - Strictly refuses to modify password fields.
 */
class TextPasteAccessibilityService : AccessibilityService() {

    private val mainHandler = Handler(Looper.getMainLooper())
    private val imeCloseRunnable = Runnable {
        _isKeyboardOpen.value = false
        _imeTopPx.value = null
    }

    override fun onServiceConnected() {
        super.onServiceConnected()
        serviceRef = WeakReference(this)
        _isConnected.value = true
        updateKeyboardVisibility()
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        // Privacy guarantee: only inspects window type (TYPE_INPUT_METHOD), IME bounds, and the
        // active foreground package against a local payment-app pause list. Never reads, logs,
        // or stores screen text or keystrokes.
        when (event?.eventType) {
            AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED -> {
                val pkg = event.packageName?.toString()
                if (!pkg.isNullOrEmpty() && pkg != packageName) {
                    _isPaymentAppForeground.value = isKnownPaymentPackage(pkg)
                }
                updateKeyboardVisibility()
            }
            AccessibilityEvent.TYPE_WINDOWS_CHANGED,
            AccessibilityEvent.TYPE_VIEW_FOCUSED,
            -> updateKeyboardVisibility()
        }
    }

    override fun onInterrupt() {
        // No continuous feedback to interrupt.
    }

    override fun onUnbind(intent: android.content.Intent?): Boolean {
        mainHandler.removeCallbacks(imeCloseRunnable)
        if (serviceRef?.get() === this) {
            serviceRef = null
        }
        _isConnected.value = false
        _isKeyboardOpen.value = false
        _isPaymentAppForeground.value = false
        _imeTopPx.value = null
        return super.onUnbind(intent)
    }

    override fun onDestroy() {
        mainHandler.removeCallbacks(imeCloseRunnable)
        if (serviceRef?.get() === this) {
            serviceRef = null
        }
        _isConnected.value = false
        _isKeyboardOpen.value = false
        _isPaymentAppForeground.value = false
        _imeTopPx.value = null
        super.onDestroy()
    }

    private fun updateKeyboardVisibility() {
        val minImeHeightPx = (MIN_IME_HEIGHT_DP * resources.displayMetrics.density).toInt()
        val rect = Rect()
        var detectedTop: Int? = null
        for (window in windows.orEmpty()) {
            if (window.type == AccessibilityWindowInfo.TYPE_INPUT_METHOD) {
                window.getBoundsInScreen(rect)
                if (isImeHeightVisible(rect.height(), minImeHeightPx)) {
                    detectedTop = rect.top
                    break
                }
            }
        }
        if (detectedTop != null) {
            mainHandler.removeCallbacks(imeCloseRunnable)
            _imeTopPx.value = detectedTop
            _isKeyboardOpen.value = true
        } else {
            // Brief debounce avoids flicker when focus shifts between two input fields.
            mainHandler.removeCallbacks(imeCloseRunnable)
            mainHandler.postDelayed(imeCloseRunnable, IME_HIDE_DEBOUNCE_MS)
        }
    }

    private fun performInsert(text: String): PasteResult {
        val target = findFocusedEditableNode() ?: return PasteResult.NO_FOCUSED_FIELD
        runCatching { target.refresh() }

        if (target.isPassword) {
            return PasteResult.BLOCKED_PASSWORD
        }

        val beforeIsHint = isShowingHint(target)
        val beforeText = if (beforeIsHint) "" else target.text?.toString().orEmpty()
        val selStart = target.textSelectionStart
        val selEnd = target.textSelectionEnd

        // 1. Primary path: ACTION_PASTE respects cursor position, selection, WebViews, and undo stacks.
        val pasteActionSupported = target.actionList.any {
            it.id == AccessibilityNodeInfo.ACTION_PASTE
        }
        val pasteReportedSuccess = if (pasteActionSupported) {
            target.performAction(AccessibilityNodeInfo.ACTION_PASTE)
        } else {
            // Even if the node doesn't explicitly advertise ACTION_PASTE, try once before fallback.
            target.performAction(AccessibilityNodeInfo.ACTION_PASTE)
        }

        if (pasteReportedSuccess) {
            // Some custom/Compose/WebView inputs return true from ACTION_PASTE without changing text.
            val refreshed = runCatching { target.refresh() }.getOrDefault(false)
            if (!refreshed) {
                return PasteResult.PASTED
            }
            val afterIsHint = isShowingHint(target)
            val afterText = if (afterIsHint) "" else target.text?.toString().orEmpty()
            if (afterText != beforeText || (beforeText.isNotEmpty() && selStart != selEnd)) {
                return PasteResult.PASTED
            }
            // Fall through to ACTION_SET_TEXT when ACTION_PASTE appears to be a no-op.
        }

        // 2. Fallback path: cursor-aware ACTION_SET_TEXT.
        val (combined, newCursor) = computeInsertedText(
            existingText = beforeText,
            selectionStart = selStart,
            selectionEnd = selEnd,
            newText = text,
        )

        val args = Bundle().apply {
            putCharSequence(AccessibilityNodeInfo.ACTION_ARGUMENT_SET_TEXT_CHARSEQUENCE, combined)
        }
        if (target.performAction(AccessibilityNodeInfo.ACTION_SET_TEXT, args)) {
            val selectionArgs = Bundle().apply {
                putInt(AccessibilityNodeInfo.ACTION_ARGUMENT_SELECTION_START_INT, newCursor)
                putInt(AccessibilityNodeInfo.ACTION_ARGUMENT_SELECTION_END_INT, newCursor)
            }
            target.performAction(AccessibilityNodeInfo.ACTION_SET_SELECTION, selectionArgs)
            return PasteResult.INSERTED
        }

        // If ACTION_PASTE returned true earlier (e.g. WebView that hides text from refresh), treat as pasted.
        return if (pasteReportedSuccess) PasteResult.PASTED else PasteResult.NO_FOCUSED_FIELD
    }

    private fun isShowingHint(node: AccessibilityNodeInfo): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            node.isShowingHintText
        } else {
            false
        }
    }

    private fun findFocusedEditableNode(): AccessibilityNodeInfo? {
        // 1. Inspect the active window first (skip our own package when another app is visible).
        rootInActiveWindow?.let { activeRoot ->
            if (activeRoot.packageName?.toString() != packageName) {
                findEditableInRoot(activeRoot)?.let { return it }
            }
        }

        // 2. Inspect interactive application windows sorted by focus/active state and z-order.
        val appWindows = windows.orEmpty()
            .filter { it.type == AccessibilityWindowInfo.TYPE_APPLICATION }
            .sortedWith(
                compareByDescending<AccessibilityWindowInfo> { it.isFocused }
                    .thenByDescending { it.isActive }
                    .thenByDescending { it.layer },
            )

        for (window in appWindows) {
            val root = window.root ?: continue
            if (root.packageName?.toString() == packageName) continue
            findEditableInRoot(root)?.let { return it }
        }

        // 3. Final fallback: allow our own app's editable field (e.g., Test Pad) if no other app has focus.
        rootInActiveWindow?.let { activeRoot ->
            findEditableInRoot(activeRoot)?.let { return it }
        }

        return null
    }

    private fun findEditableInRoot(root: AccessibilityNodeInfo): AccessibilityNodeInfo? {
        root.findFocus(AccessibilityNodeInfo.FOCUS_INPUT)?.let { focused ->
            if (focused.isEditable) return focused
            findFirstEditableDescendant(focused, requireFocused = false)?.let { return it }
        }
        return findFirstEditableDescendant(root, requireFocused = true)
    }

    private fun findFirstEditableDescendant(
        node: AccessibilityNodeInfo?,
        requireFocused: Boolean,
        depth: Int = 0,
    ): AccessibilityNodeInfo? {
        if (node == null || depth > MAX_TRAVERSAL_DEPTH) return null
        if (node.isEditable && (!requireFocused || node.isFocused)) {
            return node
        }
        val childCount = node.childCount
        for (i in 0 until childCount) {
            val child = node.getChild(i) ?: continue
            findFirstEditableDescendant(child, requireFocused, depth + 1)?.let { return it }
        }
        return null
    }

    companion object {
        private const val MAX_TRAVERSAL_DEPTH = 24
        private const val CLIPBOARD_PROPAGATION_DELAY_MS = 80L
        private const val MIN_IME_HEIGHT_DP = 100
        private const val IME_HIDE_DEBOUNCE_MS = 120L

        @Volatile
        private var serviceRef: WeakReference<TextPasteAccessibilityService>? = null

        private val _isConnected = MutableStateFlow(false)
        val isConnected: StateFlow<Boolean> = _isConnected.asStateFlow()

        private val _isKeyboardOpen = MutableStateFlow(false)
        val isKeyboardOpen: StateFlow<Boolean> = _isKeyboardOpen.asStateFlow()

        private val _imeTopPx = MutableStateFlow<Int?>(null)
        val imeTopPx: StateFlow<Int?> = _imeTopPx.asStateFlow()

        private val _isPaymentAppForeground = MutableStateFlow(false)
        val isPaymentAppForeground: StateFlow<Boolean> = _isPaymentAppForeground.asStateFlow()

        private val PAYMENT_APP_PACKAGES = setOf(
            "com.google.android.apps.nbu.paisa.user", // Google Pay (India)
            "com.google.android.apps.walletnfcrel",   // Google Wallet
            "com.phonepe.app",                        // PhonePe
            "net.one97.paytm",                        // Paytm
            "in.org.npci.upiapp",                     // BHIM
            "in.amazon.mShop.android.shopping",       // Amazon (Pay)
            "com.dreamplug.androidapp",               // CRED
            "com.mobikwik_new",                       // MobiKwik
            "com.freecharge.android",                 // Freecharge
            "money.super.payments",                   // super.money
            "com.naviapp",                            // Navi
            "indwin.c3.shareapp",                     // Slice
            "money.jupiter",                          // Jupiter
            "com.epifi.paisa",                        // Fi Money
            "com.sbi.lotusintouch",                   // YONO SBI
            "com.csam.icici.bank.imobile",            // iMobile Pay (ICICI)
            "com.snapwork.hdfc",                      // HDFC Bank
            "com.axis.mobile",                        // Axis Mobile
            "com.msf.kbank.mobile",                   // Kotak 811 / Mobile Banking
            "com.paypal.android.p2pmobile",           // PayPal
            "com.venmo",                              // Venmo
            "com.squareup.cash",                      // Cash App
            "com.revolut.revolut",                    // Revolut
            "com.transferwise.android",               // Wise
        )

        internal fun isKnownPaymentPackage(packageName: String): Boolean {
            return packageName in PAYMENT_APP_PACKAGES
        }

        /**
         * Politely disables this AccessibilityService using Android's official [disableSelf] API
         * so strict banking/payment apps that refuse any enabled AccessibilityService can run.
         * The user can re-enable Auto-Paste in System Accessibility Settings whenever ready.
         */
        fun disableForPayments(): Boolean {
            val service = serviceRef?.get() ?: return false
            service.disableSelf()
            _isConnected.value = false
            _isKeyboardOpen.value = false
            _isPaymentAppForeground.value = false
            _imeTopPx.value = null
            return true
        }

        internal fun isImeHeightVisible(imeHeightPx: Int, minHeightPx: Int): Boolean {
            return imeHeightPx >= minHeightPx
        }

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

        /**
         * Copies [text] to the clipboard, waits briefly so the system clipboard commit
         * propagates before [AccessibilityNodeInfo.ACTION_PASTE] fires, then inserts [text].
         */
        suspend fun insertTextIntoFocusedFieldAsync(context: Context, text: String): PasteResult {
            if (text.isBlank()) return PasteResult.NO_FOCUSED_FIELD
            ClipboardHelper.copyText(context, text, showToast = false)
            val service = serviceRef?.get() ?: return PasteResult.SERVICE_DISABLED
            delay(CLIPBOARD_PROPAGATION_DELAY_MS)
            return try {
                service.performInsert(text)
            } catch (_: Exception) {
                PasteResult.NO_FOCUSED_FIELD
            }
        }

        internal fun computeInsertedText(
            existingText: String,
            selectionStart: Int,
            selectionEnd: Int,
            newText: String,
        ): Pair<String, Int> {
            val length = existingText.length
            val hasValidSelection = selectionStart in 0..length && selectionEnd in 0..length
            return if (hasValidSelection) {
                val start = minOf(selectionStart, selectionEnd)
                val end = maxOf(selectionStart, selectionEnd)
                val prefix = existingText.substring(0, start)
                val suffix = existingText.substring(end)
                val needsLeadingSpace = prefix.isNotEmpty() && !prefix.last().isWhitespace()
                val leading = if (needsLeadingSpace) " " else ""
                val inserted = leading + newText
                val combined = prefix + inserted + suffix
                combined to (prefix.length + inserted.length)
            } else {
                val separator = if (existingText.isEmpty() || existingText.last().isWhitespace()) "" else " "
                val combined = existingText + separator + newText
                combined to combined.length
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
