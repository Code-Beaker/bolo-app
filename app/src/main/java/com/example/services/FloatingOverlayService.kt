package com.example.services

import android.animation.ValueAnimator
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.graphics.PixelFormat
import android.hardware.display.DisplayManager
import android.os.Build
import android.os.IBinder
import android.util.DisplayMetrics
import android.view.Display
import android.view.Gravity
import android.view.View
import android.view.WindowManager
import android.view.animation.DecelerateInterpolator
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.platform.ViewCompositionStrategy
import androidx.core.app.NotificationCompat
import androidx.core.app.ServiceCompat
import androidx.core.content.ContextCompat
import androidx.lifecycle.setViewTreeLifecycleOwner
import androidx.lifecycle.setViewTreeViewModelStoreOwner
import androidx.savedstate.setViewTreeSavedStateRegistryOwner
import com.example.MainActivity
import com.example.R
import com.example.SuperWhisperApp
import com.example.models.AppPreferences
import com.example.models.DictationDraft
import com.example.models.DockSide
import com.example.models.OverlayPhase
import com.example.models.TranscriptionSource
import com.example.overlay.DragToCloseTarget
import com.example.overlay.FloatingOverlayContent
import com.example.overlay.OverlayRuntimeState
import com.example.overlay.ServiceLifecycleOwner
import com.example.ui.theme.SuperWhisperTheme
import com.example.utils.ClipboardHelper
import com.example.utils.HapticHelper
import com.example.utils.PermissionHelper
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

class FloatingOverlayService : Service() {

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private var windowManager: WindowManager? = null
    private var overlayView: ComposeView? = null
    private var closeTargetView: ComposeView? = null
    private var layoutParams: WindowManager.LayoutParams? = null
    private var lifecycleOwner: ServiceLifecycleOwner? = null

    private val phaseFlow = MutableStateFlow(OverlayPhase.COLLAPSED)
    private val elapsedFlow = MutableStateFlow(0)
    private val draftFlow = MutableStateFlow<DictationDraft?>(null)
    private val feedbackFlow = MutableStateFlow<String?>(null)
    private val prefsFlow = MutableStateFlow(AppPreferences())
    private val isDraggingFlow = MutableStateFlow(false)
    private val isOverCloseTargetFlow = MutableStateFlow(false)

    private var dragAccumX: Float = 0f
    private var dragAccumY: Float = 0f
    private var savedYBeforeIme: Int? = null
    private var userDraggedDuringIme: Boolean = false

    private var timerJob: Job? = null
    private var permissionWatchJob: Job? = null
    private var processingJob: Job? = null
    private var feedbackJob: Job? = null
    private var imeVisibilityJob: Job? = null
    private var positionAnimatorX: ValueAnimator? = null
    private var positionAnimatorY: ValueAnimator? = null

    private val appContainer by lazy { (application as SuperWhisperApp).container }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onCreate() {
        super.onCreate()
        windowManager = getSystemService(Context.WINDOW_SERVICE) as WindowManager
        createNotificationChannel()

        serviceScope.launch {
            appContainer.preferencesRepository.preferencesFlow.collect { prefs ->
                val dockChanged = prefs.dockSide != prefsFlow.value.dockSide
                prefsFlow.value = prefs
                if (dockChanged && overlayView != null) {
                    snapToSide(prefs.dockSide)
                }
            }
        }
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_STOP_SERVICE -> {
                stopSelfCleanly(disablePreference = true)
                return START_NOT_STICKY
            }
            ACTION_TOGGLE_PAUSE -> {
                val nextPaused = !OverlayRuntimeState.status.value.isPaused
                OverlayRuntimeState.setPaused(nextPaused)
                updateNotification()
                return START_STICKY
            }
            ACTION_PAUSE_SERVICE -> {
                OverlayRuntimeState.setPaused(true)
                updateNotification()
                return START_STICKY
            }
            ACTION_RESUME_SERVICE -> {
                OverlayRuntimeState.setPaused(false)
                updateNotification()
                return START_STICKY
            }
        }

        if (!PermissionHelper.canDrawOverlays(this)) {
            OverlayRuntimeState.setRunning(
                running = false,
                error = "Overlay permission was not granted.",
            )
            stopSelf()
            return START_NOT_STICKY
        }

        OverlayRuntimeState.setPaused(false)
        startAsForeground()
        attachOverlayIfNeeded()
        startKeyboardVisibilityObserver()
        OverlayRuntimeState.setRunning(running = true)
        startPermissionWatcher()
        return START_STICKY
    }

    private fun startAsForeground() {
        val notification = buildNotification()
        val fgsType = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            if (PermissionHelper.hasMicrophonePermission(this)) {
                ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE or
                    ServiceInfo.FOREGROUND_SERVICE_TYPE_MICROPHONE
            } else {
                ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE
            }
        } else {
            0
        }
        try {
            ServiceCompat.startForeground(this, NOTIFICATION_ID, notification, fgsType)
        } catch (e: Exception) {
            OverlayRuntimeState.setRunning(running = false, error = "Could not start foreground service.")
            stopSelf()
        }
    }

    private fun createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                getString(R.string.notification_channel_name),
                NotificationManager.IMPORTANCE_LOW,
            ).apply {
                description = getString(R.string.notification_channel_desc)
                setShowBadge(false)
            }
            getSystemService(NotificationManager::class.java)?.createNotificationChannel(channel)
        }
    }

    private fun updateNotification() {
        getSystemService(NotificationManager::class.java)
            ?.notify(NOTIFICATION_ID, buildNotification())
    }

    private fun buildNotification(): Notification {
        val isPaused = OverlayRuntimeState.status.value.isPaused
        val openIntent = Intent(this, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP
        }
        val openPending = PendingIntent.getActivity(
            this,
            0,
            openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )

        val pauseIntent = Intent(this, FloatingOverlayService::class.java).apply {
            action = ACTION_TOGGLE_PAUSE
        }
        val pausePending = PendingIntent.getService(
            this,
            2,
            pauseIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )

        val stopIntent = Intent(this, FloatingOverlayService::class.java).apply {
            action = ACTION_STOP_SERVICE
        }
        val stopPending = PendingIntent.getService(
            this,
            1,
            stopIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )

        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_notification_bolo)
            .setColor(0xFF1701AE.toInt())
            .setContentTitle(
                if (isPaused) {
                    getString(R.string.notification_paused_title)
                } else {
                    getString(R.string.notification_title)
                },
            )
            .setContentText(
                if (isPaused) {
                    getString(R.string.notification_paused_text)
                } else {
                    getString(R.string.notification_text)
                },
            )
            .setOngoing(true)
            .setSilent(true)
            .setContentIntent(openPending)
            .addAction(
                0,
                if (isPaused) {
                    getString(R.string.notification_action_resume)
                } else {
                    getString(R.string.notification_action_pause)
                },
                pausePending,
            )
            .addAction(0, getString(R.string.notification_action_stop), stopPending)
            .build()
    }

    private fun attachOverlayIfNeeded() {
        if (overlayView != null) return

        val (screenW, screenH) = currentScreenSizePx()
        val initialMarginX = dpToPx(12)
        val initialY = (screenH * 0.56f).roundToInt().coerceAtLeast(dpToPx(96))
        val initialX = if (prefsFlow.value.dockSide == DockSide.LEFT) {
            initialMarginX
        } else {
            (screenW - dpToPx(68)).coerceAtLeast(initialMarginX)
        }

        val type = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
        } else {
            @Suppress("DEPRECATION")
            WindowManager.LayoutParams.TYPE_PHONE
        }

        val params = WindowManager.LayoutParams(
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.WRAP_CONTENT,
            type,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
            PixelFormat.TRANSLUCENT,
        ).apply {
            gravity = Gravity.TOP or Gravity.START
            x = initialX
            y = initialY
        }
        layoutParams = params

        val owner = ServiceLifecycleOwner().also {
            it.onCreate()
            it.onStart()
        }
        lifecycleOwner = owner

        // Add non-touchable bottom close target first so the dragged pill always renders above it
        val closeParams = WindowManager.LayoutParams(
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.WRAP_CONTENT,
            type,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE or
                WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
            PixelFormat.TRANSLUCENT,
        ).apply {
            gravity = Gravity.BOTTOM or Gravity.CENTER_HORIZONTAL
            y = dpToPx(44)
        }

        val closeView = ComposeView(this).apply {
            setViewCompositionStrategy(ViewCompositionStrategy.DisposeOnViewTreeLifecycleDestroyed)
            setViewTreeLifecycleOwner(owner)
            setViewTreeViewModelStoreOwner(owner)
            setViewTreeSavedStateRegistryOwner(owner)
            setContent {
                val prefs by prefsFlow.collectAsState()
                val dragging by isDraggingFlow.collectAsState()
                val targeted by isOverCloseTargetFlow.collectAsState()
                SuperWhisperTheme(
                    themeMode = prefs.themeMode,
                    fontMode = prefs.fontMode,
                    accentColor = prefs.accentColor,
                ) {
                    DragToCloseTarget(
                        visible = dragging,
                        isTargeted = targeted,
                    )
                }
            }
        }

        val view = ComposeView(this).apply {
            setViewCompositionStrategy(ViewCompositionStrategy.DisposeOnViewTreeLifecycleDestroyed)
            setViewTreeLifecycleOwner(owner)
            setViewTreeViewModelStoreOwner(owner)
            setViewTreeSavedStateRegistryOwner(owner)
            setContent {
                val prefs by prefsFlow.collectAsState()
                val phase by phaseFlow.collectAsState()
                val elapsed by elapsedFlow.collectAsState()
                val draft by draftFlow.collectAsState()
                val feedback by feedbackFlow.collectAsState()

                SuperWhisperTheme(
                    themeMode = prefs.themeMode,
                    fontMode = prefs.fontMode,
                    accentColor = prefs.accentColor,
                ) {
                    FloatingOverlayContent(
                        preferences = prefs,
                        phase = phase,
                        elapsedSeconds = elapsed,
                        draft = draft,
                        feedbackBanner = feedback,
                        onStartRecording = { startRecording() },
                        onPauseResume = { togglePause() },
                        onStopRecording = { stopAndPreview() },
                        onCollapse = { collapseToIdle() },
                        onCopyDraft = { copyCurrentDraft("Copied to clipboard") },
                        onInsertDraft = {
                            insertCurrentDraftIntoFocusedField()
                        },
                        onRetry = { startRecording() },
                        onDragStart = { startDrag() },
                        onDragDelta = { dx, dy -> moveOverlayBy(dx, dy) },
                        onDragEnd = { finishDrag() },
                    )
                }
            }
        }

        view.addOnLayoutChangeListener { _, _, _, _, _, _, _, _, _ ->
            if (!isDraggingFlow.value) {
                clampOverlayWithinBounds(centerIfWide = phaseFlow.value != OverlayPhase.COLLAPSED)
            }
        }

        try {
            windowManager?.addView(closeView, closeParams)
            closeTargetView = closeView
            windowManager?.addView(view, params)
            overlayView = view
            applyKeyboardVisibility(
                a11yConnected = TextPasteAccessibilityService.isConnected.value,
                keyboardOpen = TextPasteAccessibilityService.isKeyboardOpen.value,
                imeTopPx = TextPasteAccessibilityService.imeTopPx.value,
                phase = phaseFlow.value,
            )
        } catch (e: Exception) {
            runCatching { windowManager?.removeView(closeView) }
            closeTargetView = null
            owner.onDestroy()
            lifecycleOwner = null
            OverlayRuntimeState.setRunning(
                running = false,
                error = "Unable to display overlay window. Please verify overlay permission.",
            )
            stopSelf()
        }
    }

    private fun startKeyboardVisibilityObserver() {
        imeVisibilityJob?.cancel()
        positionAnimatorX?.cancel()
        positionAnimatorY?.cancel()
        imeVisibilityJob = serviceScope.launch {
            combine(
                TextPasteAccessibilityService.isConnected,
                TextPasteAccessibilityService.isKeyboardOpen,
                TextPasteAccessibilityService.imeTopPx,
                TextPasteAccessibilityService.isPaymentAppForeground,
                OverlayRuntimeState.status,
                phaseFlow,
            ) { values ->
                val a11yConnected = values[0] as Boolean
                val keyboardOpen = values[1] as Boolean
                val imeTopPx = values[2] as Int?
                val paymentAppOpen = values[3] as Boolean
                val status = values[4] as com.example.overlay.OverlayServiceStatus
                val phase = values[5] as OverlayPhase
                Triple(
                    ImeOverlayState(a11yConnected, keyboardOpen, imeTopPx, phase),
                    paymentAppOpen,
                    status.isPaused,
                )
            }.collect { (state, paymentAppOpen, isPaused) ->
                applyKeyboardVisibility(
                    a11yConnected = state.a11yConnected,
                    keyboardOpen = state.keyboardOpen,
                    imeTopPx = state.imeTopPx,
                    phase = state.phase,
                    paymentAppOpen = paymentAppOpen,
                    isPaused = isPaused,
                )
            }
        }
    }

    private fun applyKeyboardVisibility(
        a11yConnected: Boolean,
        keyboardOpen: Boolean,
        imeTopPx: Int?,
        phase: OverlayPhase,
        paymentAppOpen: Boolean = false,
        isPaused: Boolean = false,
    ) {
        val view = overlayView ?: return
        val params = layoutParams ?: return
        val visible = shouldShowOverlay(
            phase = phase,
            a11yConnected = a11yConnected,
            keyboardOpen = keyboardOpen,
            paymentAppForeground = paymentAppOpen,
            isPaused = isPaused,
        )

        if (!visible) {
            if (view.visibility != View.GONE) {
                view.animate().cancel()
                view.visibility = View.GONE
            }
            if (isDraggingFlow.value) {
                isDraggingFlow.value = false
                isOverCloseTargetFlow.value = false
            }
            if (!userDraggedDuringIme) {
                savedYBeforeIme?.let { restoredY ->
                    savedYBeforeIme = null
                    params.y = restoredY
                    runCatching { windowManager?.updateViewLayout(view, params) }
                }
            } else {
                savedYBeforeIme = null
                userDraggedDuringIme = false
            }
            return
        }

        val wasHidden = view.visibility != View.VISIBLE
        if (wasHidden) {
            view.animate().cancel()
            view.alpha = 0f
            view.scaleX = 0.88f
            view.scaleY = 0.88f
            view.visibility = View.VISIBLE
            view.setLayerType(View.LAYER_TYPE_HARDWARE, null)
            view.animate()
                .alpha(1f)
                .scaleX(1f)
                .scaleY(1f)
                .setDuration(140L)
                .setInterpolator(DecelerateInterpolator())
                .withEndAction { view.setLayerType(View.LAYER_TYPE_NONE, null) }
                .start()
        }

        if (keyboardOpen && imeTopPx != null && !isDraggingFlow.value) {
            val viewH = view.height.takeIf { it > 0 } ?: dpToPx(44)
            val targetY = computeYAboveIme(
                currentY = params.y,
                viewHeightPx = viewH,
                imeTopPx = imeTopPx,
                marginPx = dpToPx(12),
                minYPx = dpToPx(36),
            )
            if (targetY != params.y) {
                if (savedYBeforeIme == null) {
                    savedYBeforeIme = params.y
                }
                if (wasHidden) {
                    params.y = targetY
                    runCatching { windowManager?.updateViewLayout(view, params) }
                } else {
                    animateOverlayYTo(targetY)
                }
            }
        } else if (!keyboardOpen && savedYBeforeIme != null && !userDraggedDuringIme) {
            val restoreY = savedYBeforeIme!!
            savedYBeforeIme = null
            animateOverlayYTo(restoreY)
        }
    }

    private data class ImeOverlayState(
        val a11yConnected: Boolean,
        val keyboardOpen: Boolean,
        val imeTopPx: Int?,
        val phase: OverlayPhase,
    )

    private fun startRecording() {
        if (appContainer.transcriptionEngine.modelState.value != com.example.engine.ModelLoadState.Ready) {
            val msg = when (val s = appContainer.transcriptionEngine.modelState.value) {
                com.example.engine.ModelLoadState.NotDownloaded -> "Download model in app first"
                com.example.engine.ModelLoadState.Loading -> "Model loading…"
                is com.example.engine.ModelLoadState.Error -> s.message
                com.example.engine.ModelLoadState.Ready -> ""
            }
            OverlayRuntimeState.setRunning(running = true, error = msg)
            showFeedback(msg)
            return
        }
        if (!PermissionHelper.hasMicrophonePermission(this)) {
            OverlayRuntimeState.setRunning(
                running = true,
                error = "Grant microphone permission in Bolo! to dictate.",
            )
            showFeedback("Mic permission required")
            return
        }
        processingJob?.cancel()
        feedbackJob?.cancel()
        val startResult = appContainer.transcriptionEngine.startRecording()
        if (startResult.isFailure) {
            val message = startResult.exceptionOrNull()?.message ?: "Could not start microphone."
            OverlayRuntimeState.setRunning(running = true, error = message)
            showFeedback(message)
            return
        }
        feedbackFlow.value = null
        elapsedFlow.value = 0
        draftFlow.value = null
        phaseFlow.value = OverlayPhase.RECORDING
        HapticHelper.perform(this, prefsFlow.value.hapticFeedbackEnabled, HapticHelper.Style.START)
        startTimerLoop()
    }

    private fun togglePause() {
        when (phaseFlow.value) {
            OverlayPhase.RECORDING -> {
                appContainer.transcriptionEngine.pauseRecording()
                phaseFlow.value = OverlayPhase.PAUSED
                timerJob?.cancel()
                HapticHelper.perform(this, prefsFlow.value.hapticFeedbackEnabled, HapticHelper.Style.TICK)
            }
            OverlayPhase.PAUSED -> {
                appContainer.transcriptionEngine.resumeRecording()
                phaseFlow.value = OverlayPhase.RECORDING
                HapticHelper.perform(this, prefsFlow.value.hapticFeedbackEnabled, HapticHelper.Style.START)
                startTimerLoop()
            }
            else -> Unit
        }
    }

    private fun stopAndPreview() {
        timerJob?.cancel()
        HapticHelper.perform(this, prefsFlow.value.hapticFeedbackEnabled, HapticHelper.Style.STOP)
        val duration = elapsedFlow.value.coerceAtLeast(1)
        phaseFlow.value = OverlayPhase.PROCESSING
        processingJob?.cancel()
        processingJob = serviceScope.launch {
            val rawResult = appContainer.transcriptionEngine.stopAndTranscribe(
                durationSeconds = duration,
                languageCode = prefsFlow.value.defaultLanguage.code,
                source = TranscriptionSource.OVERLAY,
            )
            val rawDraft = rawResult.getOrElse { err ->
                OverlayRuntimeState.setRunning(
                    running = true,
                    error = err.message ?: "Offline transcription failed.",
                )
                phaseFlow.value = OverlayPhase.COLLAPSED
                snapToSide(prefsFlow.value.dockSide)
                return@launch
            }
            val rules = appContainer.dictionaryRepository.allWords.first()
            val replacedText = com.example.data.DictionaryRepository.applyReplacements(rawDraft.text, rules)
            val generated = rawDraft.copy(
                text = replacedText,
                wordCount = com.example.utils.TimeFormatter.countWords(replacedText),
            )
            draftFlow.value = generated
            if (generated.text.isNotBlank()) {
                if (prefsFlow.value.autoPasteOnStop) {
                    val result = TextPasteAccessibilityService.insertTextIntoFocusedFieldAsync(
                        this@FloatingOverlayService,
                        generated.text,
                    )
                    showFeedback(TextPasteAccessibilityService.userMessageFor(result))
                    if (result == PasteResult.PASTED || result == PasteResult.INSERTED) {
                        HapticHelper.perform(this@FloatingOverlayService, prefsFlow.value.hapticFeedbackEnabled, HapticHelper.Style.CONFIRM)
                    }
                } else {
                    ClipboardHelper.copyText(this@FloatingOverlayService, generated.text, showToast = false)
                }
                val shouldSave = appContainer.preferencesRepository.preferencesFlow.first().autoSaveHistory
                if (shouldSave) {
                    appContainer.appScope.launch(Dispatchers.IO) {
                        appContainer.transcriptionRepository.saveDraft(generated)
                    }
                }
            }
            elapsedFlow.value = 0
            phaseFlow.value = OverlayPhase.COLLAPSED
            snapToSide(prefsFlow.value.dockSide)
        }
    }

    private fun collapseToIdle() {
        timerJob?.cancel()
        processingJob?.cancel()
        feedbackJob?.cancel()
        appContainer.transcriptionEngine.cancelRecording()
        feedbackFlow.value = null
        elapsedFlow.value = 0
        phaseFlow.value = OverlayPhase.COLLAPSED
        HapticHelper.perform(this, prefsFlow.value.hapticFeedbackEnabled, HapticHelper.Style.TICK)
        snapToSide(prefsFlow.value.dockSide)
    }

    private fun insertCurrentDraftIntoFocusedField() {
        val text = draftFlow.value?.text ?: return
        serviceScope.launch {
            val result = TextPasteAccessibilityService.insertTextIntoFocusedFieldAsync(
                this@FloatingOverlayService,
                text,
            )
            HapticHelper.perform(this@FloatingOverlayService, prefsFlow.value.hapticFeedbackEnabled, HapticHelper.Style.CONFIRM)
            showFeedback(TextPasteAccessibilityService.userMessageFor(result))
        }
    }

    private fun copyCurrentDraft(message: String) {
        val text = draftFlow.value?.text ?: return
        if (ClipboardHelper.copyText(this, text, showToast = false)) {
            HapticHelper.perform(this, prefsFlow.value.hapticFeedbackEnabled, HapticHelper.Style.CONFIRM)
            showFeedback(message)
        }
    }

    private fun showFeedback(message: String) {
        feedbackFlow.value = message
        feedbackJob?.cancel()
        feedbackJob = serviceScope.launch {
            delay(2800L)
            feedbackFlow.value = null
        }
    }

    private fun startTimerLoop() {
        timerJob?.cancel()
        timerJob = serviceScope.launch {
            while (isActive && phaseFlow.value == OverlayPhase.RECORDING) {
                delay(1000L)
                if (phaseFlow.value == OverlayPhase.RECORDING) {
                    elapsedFlow.value += 1
                }
            }
        }
    }

    private fun startPermissionWatcher() {
        permissionWatchJob?.cancel()
        permissionWatchJob = serviceScope.launch {
            while (isActive) {
                delay(2500L)
                if (!PermissionHelper.canDrawOverlays(this@FloatingOverlayService)) {
                    OverlayRuntimeState.setRunning(
                        running = false,
                        error = "Overlay permission was revoked.",
                    )
                    stopSelfCleanly(disablePreference = true)
                    break
                }
            }
        }
    }

    private fun startDrag() {
        val params = layoutParams ?: return
        positionAnimatorX?.cancel()
        positionAnimatorY?.cancel()
        overlayView?.animate()?.cancel()
        overlayView?.alpha = 1f
        overlayView?.scaleX = 1f
        overlayView?.scaleY = 1f
        dragAccumX = params.x.toFloat()
        dragAccumY = params.y.toFloat()
        isOverCloseTargetFlow.value = false
        isDraggingFlow.value = true
    }

    private fun moveOverlayBy(dx: Float, dy: Float) {
        val params = layoutParams ?: return
        val view = overlayView ?: return
        val (screenW, screenH) = currentScreenSizePx()
        val viewW = view.width.coerceAtLeast(dpToPx(40))
        val viewH = view.height.coerceAtLeast(dpToPx(40))
        val minY = dpToPx(36).toFloat()
        val maxY = (screenH - viewH - dpToPx(16)).coerceAtLeast(minY.roundToInt()).toFloat()
        val maxX = (screenW - viewW).coerceAtLeast(0).toFloat()

        dragAccumX = (dragAccumX + dx).coerceIn(0f, maxX)
        dragAccumY = (dragAccumY + dy).coerceIn(minY, maxY)
        val nextX = dragAccumX.roundToInt()
        val nextY = dragAccumY.roundToInt()

        val pillCenterX = nextX + viewW / 2f
        val pillCenterY = nextY + viewH / 2f
        val inBottomZone = pillCenterY >= screenH - dpToPx(170)
        val inCenterZone = kotlin.math.abs(pillCenterX - screenW / 2f) <= dpToPx(110)
        val nowTargeted = inBottomZone && inCenterZone
        if (nowTargeted != isOverCloseTargetFlow.value) {
            isOverCloseTargetFlow.value = nowTargeted
            if (nowTargeted) {
                HapticHelper.perform(this, prefsFlow.value.hapticFeedbackEnabled, HapticHelper.Style.TICK)
            }
        }

        // Skip redundant WindowManager IPC calls when integer pixel coordinates did not change.
        if (nextX == params.x && nextY == params.y) return
        params.x = nextX
        params.y = nextY

        try {
            windowManager?.updateViewLayout(view, params)
        } catch (_: Exception) {
            // Window may have just detached
        }
    }

    private fun finishDrag() {
        val shouldClose = isOverCloseTargetFlow.value
        isDraggingFlow.value = false
        isOverCloseTargetFlow.value = false
        if (shouldClose) {
            HapticHelper.perform(this, prefsFlow.value.hapticFeedbackEnabled, HapticHelper.Style.STOP)
            stopSelfCleanly(disablePreference = true)
            return
        }
        if (!isOverCloseTargetFlow.value && TextPasteAccessibilityService.isKeyboardOpen.value) {
            userDraggedDuringIme = true
        }
        snapHorizontallyToNearestEdge()
    }

    private fun snapHorizontallyToNearestEdge() {
        val params = layoutParams ?: return
        val view = overlayView ?: return
        if (phaseFlow.value != OverlayPhase.COLLAPSED) {
            clampOverlayWithinBounds(centerIfWide = false)
            return
        }
        val (screenW, _) = currentScreenSizePx()
        val center = params.x + view.width / 2
        val targetSide = if (center < screenW / 2) DockSide.LEFT else DockSide.RIGHT
        snapToSide(targetSide)
        HapticHelper.perform(this, prefsFlow.value.hapticFeedbackEnabled, HapticHelper.Style.TICK)
    }

    private fun snapToSide(side: DockSide) {
        val params = layoutParams ?: return
        val view = overlayView ?: return
        val (screenW, _) = currentScreenSizePx()
        val margin = dpToPx(12)
        val viewW = view.width.coerceAtLeast(dpToPx(40))
        val targetX = if (side == DockSide.LEFT) {
            margin
        } else {
            (screenW - viewW - margin).coerceAtLeast(margin)
        }
        if (targetX == params.x) return
        positionAnimatorX?.cancel()
        positionAnimatorX = ValueAnimator.ofInt(params.x, targetX).apply {
            duration = 160L
            interpolator = DecelerateInterpolator()
            addUpdateListener { anim ->
                val currentView = overlayView ?: return@addUpdateListener
                val currentParams = layoutParams ?: return@addUpdateListener
                currentParams.x = anim.animatedValue as Int
                try {
                    windowManager?.updateViewLayout(currentView, currentParams)
                } catch (_: Exception) {
                    anim.cancel()
                }
            }
            start()
        }
    }

    private fun animateOverlayYTo(targetY: Int, durationMs: Long = 160L) {
        val params = layoutParams ?: return
        if (targetY == params.y) return
        positionAnimatorY?.cancel()
        positionAnimatorY = ValueAnimator.ofInt(params.y, targetY).apply {
            duration = durationMs
            interpolator = DecelerateInterpolator()
            addUpdateListener { anim ->
                val currentView = overlayView ?: return@addUpdateListener
                val currentParams = layoutParams ?: return@addUpdateListener
                currentParams.y = anim.animatedValue as Int
                try {
                    windowManager?.updateViewLayout(currentView, currentParams)
                } catch (_: Exception) {
                    anim.cancel()
                }
            }
            start()
        }
    }

    private fun clampOverlayWithinBounds(centerIfWide: Boolean) {
        val params = layoutParams ?: return
        val view = overlayView ?: return
        if (view.width == 0 || view.height == 0) return
        val (screenW, screenH) = currentScreenSizePx()
        val margin = dpToPx(12)
        val maxX = (screenW - view.width - margin).coerceAtLeast(margin)
        val minY = dpToPx(36)
        val maxY = (screenH - view.height - dpToPx(36)).coerceAtLeast(minY)

        val targetX = if (centerIfWide && view.width > dpToPx(120)) {
            ((screenW - view.width) / 2).coerceIn(margin, maxX)
        } else {
            params.x.coerceIn(margin, maxX)
        }
        val targetY = params.y.coerceIn(minY, maxY)

        if (targetX != params.x || targetY != params.y) {
            positionAnimatorX?.cancel()
            positionAnimatorY?.cancel()
            params.x = targetX
            params.y = targetY
            try {
                windowManager?.updateViewLayout(view, params)
            } catch (_: Exception) {
                // Ignore if view detached
            }
        }
    }

    private fun animateOverlayXTo(targetX: Int, durationMs: Long = 160L) {
        val params = layoutParams ?: return
        if (targetX == params.x) return
        positionAnimatorX?.cancel()
        positionAnimatorX = ValueAnimator.ofInt(params.x, targetX).apply {
            duration = durationMs
            interpolator = DecelerateInterpolator()
            addUpdateListener { anim ->
                val currentView = overlayView ?: return@addUpdateListener
                val currentParams = layoutParams ?: return@addUpdateListener
                currentParams.x = anim.animatedValue as Int
                try {
                    windowManager?.updateViewLayout(currentView, currentParams)
                } catch (_: Exception) {
                    anim.cancel()
                }
            }
            start()
        }
    }

    private fun currentScreenSizePx(): Pair<Int, Int> {
        val displayManager = getSystemService(DisplayManager::class.java)
        val display = displayManager?.getDisplay(Display.DEFAULT_DISPLAY)
        val metrics = DisplayMetrics()
        if (display != null) {
            @Suppress("DEPRECATION")
            display.getRealMetrics(metrics)
        } else {
            metrics.setTo(resources.displayMetrics)
        }
        return metrics.widthPixels to metrics.heightPixels
    }

    private fun dpToPx(dp: Int): Int = (dp * resources.displayMetrics.density).roundToInt()

    private fun stopSelfCleanly(disablePreference: Boolean) {
        if (disablePreference) {
            serviceScope.launch(Dispatchers.IO) {
                appContainer.preferencesRepository.setOverlayEnabled(false)
            }
        }
        stopSelf()
    }

    override fun onDestroy() {
        timerJob?.cancel()
        processingJob?.cancel()
        permissionWatchJob?.cancel()
        feedbackJob?.cancel()
        imeVisibilityJob?.cancel()
        positionAnimatorX?.cancel()
        positionAnimatorY?.cancel()
        appContainer.transcriptionEngine.cancelRecording()
        try {
            overlayView?.let { windowManager?.removeView(it) }
        } catch (_: Exception) {
            // View may already be detached
        }
        try {
            closeTargetView?.let { windowManager?.removeView(it) }
        } catch (_: Exception) {
            // View may already be detached
        }
        overlayView = null
        closeTargetView = null
        lifecycleOwner?.onDestroy()
        lifecycleOwner = null
        OverlayRuntimeState.setRunning(running = false)
        serviceScope.cancel()
        super.onDestroy()
    }

    companion object {
        private const val CHANNEL_ID = "bolo_overlay_channel"
        private const val NOTIFICATION_ID = 4201
        const val ACTION_START_SERVICE = "com.example.action.START_OVERLAY"
        const val ACTION_STOP_SERVICE = "com.example.action.STOP_OVERLAY"
        const val ACTION_TOGGLE_PAUSE = "com.example.action.TOGGLE_PAUSE_OVERLAY"
        const val ACTION_PAUSE_SERVICE = "com.example.action.PAUSE_OVERLAY"
        const val ACTION_RESUME_SERVICE = "com.example.action.RESUME_OVERLAY"

        internal fun shouldShowOverlay(
            phase: OverlayPhase,
            a11yConnected: Boolean,
            keyboardOpen: Boolean,
            paymentAppForeground: Boolean = false,
            isPaused: Boolean = false,
        ): Boolean = when {
            isPaused -> false
            paymentAppForeground && phase == OverlayPhase.COLLAPSED -> false
            phase != OverlayPhase.COLLAPSED -> true
            !a11yConnected -> true
            else -> keyboardOpen
        }

        internal fun computeYAboveIme(
            currentY: Int,
            viewHeightPx: Int,
            imeTopPx: Int,
            marginPx: Int,
            minYPx: Int,
        ): Int {
            val maxAboveIme = (imeTopPx - viewHeightPx - marginPx).coerceAtLeast(minYPx)
            return if (currentY > maxAboveIme) maxAboveIme else currentY
        }

        fun start(context: Context): Boolean {
            if (!PermissionHelper.canDrawOverlays(context)) {
                OverlayRuntimeState.setRunning(
                    running = false,
                    error = "Enable 'Display over other apps' first.",
                )
                return false
            }
            val intent = Intent(context, FloatingOverlayService::class.java).apply {
                action = ACTION_START_SERVICE
            }
            ContextCompat.startForegroundService(context, intent)
            return true
        }

        fun stop(context: Context) {
            context.stopService(Intent(context, FloatingOverlayService::class.java))
            OverlayRuntimeState.setRunning(running = false)
        }

        suspend fun syncWithPreferences(context: Context, prefsRepo: com.example.data.PreferencesRepository) {
            val prefs = prefsRepo.preferencesFlow.first()
            if (prefs.overlayEnabled && PermissionHelper.canDrawOverlays(context)) {
                start(context)
            }
        }
    }
}
