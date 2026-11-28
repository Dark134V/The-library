package com.example.ui.documents

import android.app.Activity
import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.net.Uri
import android.view.KeyEvent
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.animate
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.calculateCentroid
import androidx.compose.foundation.gestures.calculatePan
import androidx.compose.foundation.gestures.calculateZoom
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.VerticalDivider
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.FormatListBulleted
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.AutoStories
import androidx.compose.material.icons.filled.Brightness6
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ColorLens
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Crop
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.LockOpen
import androidx.compose.material.icons.filled.PictureInPictureAlt
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Print
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.RemoveRedEye
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.TextFields
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.ViewDay
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.AbsoluteAlignment
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.asComposeColorFilter
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.local.ReaderThemeMode
import com.example.system.AmbientLightComfortCalculator
import com.example.system.LocalVolumeKeyDispatcher
import com.example.system.ReaderDocumentActions
import com.example.system.VolumeKeyScrollPhysics
import com.example.ui.theme.AmiriFontFamily
import com.example.ui.theme.EmeraldBright
import com.example.ui.theme.EmeraldContainer
import com.example.ui.theme.EmeraldPrimary
import com.example.ui.theme.ErrorCrimson
import com.example.ui.theme.ObsidianElevated
import com.example.ui.theme.ObsidianOutline
import com.example.ui.theme.ObsidianSurface
import com.example.ui.theme.ObsidianSurfaceVariant
import com.example.ui.theme.SepiaBackground
import com.example.ui.theme.SepiaText
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.WarmGoldAccent
import com.example.ui.theme.appStrings
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.util.Locale
import kotlin.math.abs
import kotlin.math.roundToInt

@Composable
fun PdfReaderScreen(
    viewModel: PdfReaderViewModel,
    onNavigateBack: () -> Unit
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val snackbarHostState = remember { SnackbarHostState() }

    val readerStrings = appStrings()

    val relinkPdfLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { pickedUri: Uri? ->
        if (pickedUri != null) {
            viewModel.relinkBookFile(pickedUri)
        }
    }

    val exportPageImageLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("image/png")
    ) { outputUri: Uri? ->
        if (outputUri != null) {
            val curState = viewModel.uiState.value
            val pageIdx = viewModel.currentOriginalPageIndex()
            viewModel.runDocumentAction {
                val ok = ReaderDocumentActions.exportPagePngToOutputUri(
                    context = context,
                    pdfEngine = viewModel.pdfEngine,
                    bookUri = Uri.parse(curState.bookUri),
                    pageIndex = pageIdx,
                    autoCrop = curState.autoCrop,
                    outputUri = outputUri
                )
                viewModel.showTransientMessage(
                    if (ok) readerStrings.pageImageSavedMsg else readerStrings.exportOrShareFailedMsg
                )
            }
        }
    }

    var showControls by remember { mutableStateOf(true) }
    var showMoreTools by remember { mutableStateOf(false) }
    var showComfortSheet by remember { mutableStateOf(false) }
    var showTocSheet by remember { mutableStateOf(false) }
    var showSearchDialog by remember { mutableStateOf(false) }
    var showFootnotePrompt by remember { mutableStateOf(false) }
    var showShareSheet by remember { mutableStateOf(false) }
    var footnotePageInput by remember { mutableStateOf("") }
    var lastInteractionTick by remember { mutableIntStateOf(0) }

    // Brightness state (physical left-edge vertical drag + Comfort Sheet slider)
    var brightnessLevel by remember { mutableFloatStateOf(-1f) }
    var brightnessIndicatorVisible by remember { mutableStateOf(false) }

    // Pan & Zoom state
    var panOffset by remember { mutableStateOf(Offset.Zero) }
    val reflowScrollState = rememberScrollState()
    val continuousListState = rememberLazyListState()

    // Reset pan and reflow scroll when moving to another page/slot in Page mode
    LaunchedEffect(state.currentSlotIndex, state.isContinuousScroll) {
        if (!state.isContinuousScroll) {
            panOffset = Offset.Zero
            reflowScrollState.scrollTo(0)
        }
    }

    LaunchedEffect(state.zoomScale) {
        if (!state.zoomScale.isFinite() || state.zoomScale <= 1.01f) {
            panOffset = Offset.Zero
        }
    }

    // Sync LazyListState when toggling into Continuous Scroll or jumping via TOC/Search/Buttons
    LaunchedEffect(state.isContinuousScroll, state.slots.size, state.programmaticScrollTrigger) {
        if (state.isContinuousScroll && state.slots.isNotEmpty()) {
            val target = state.currentSlotIndex.coerceIn(0, state.slots.lastIndex)
            if (continuousListState.firstVisibleItemIndex != target) {
                if (state.programmaticScrollTrigger > 0) {
                    continuousListState.animateScrollToItem(target)
                } else {
                    continuousListState.scrollToItem(target)
                }
            }
        }
    }

    val view = LocalView.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val volumeDispatcher = LocalVolumeKeyDispatcher.current
    val volumeOwnerToken = remember { Any() }
    val readerFocusRequester = remember { FocusRequester() }
    val volumeCoroutineScope = rememberCoroutineScope()
    var stepScrollJob by remember { mutableStateOf<Job?>(null) }
    var holdScrollJob by remember { mutableStateOf<Job?>(null) }
    var heldVolumeDirection by remember { mutableIntStateOf(0) }
    var pendingStepDeltaPx by remember { mutableFloatStateOf(0f) }
    var activePanTargetY by remember { mutableStateOf<Float?>(null) }
    var viewportWidthForKeysPx by remember { mutableFloatStateOf(1080f) }
    var viewportHeightForKeysPx by remember { mutableFloatStateOf(1920f) }
    val latestReaderState by rememberUpdatedState(state)
    val latestPanOffset by rememberUpdatedState(panOffset)
    var manualComfortOverride by remember { mutableStateOf(false) }

    // Keep screen awake cleanly while inside the reader when enabled
    DisposableEffect(view, state.keepScreenOnEnabled, state.loadError) {
        val shouldKeepOn = state.keepScreenOnEnabled && state.loadError == null
        view.keepScreenOn = shouldKeepOn
        onDispose {
            view.keepScreenOn = false
        }
    }

    // True Immersive Full Focus Mode: hide status & navigation system bars when reading controls hide
    val immersiveBarsHidden = !showControls &&
        state.loadError == null &&
        !showComfortSheet &&
        !showTocSheet &&
        !showSearchDialog &&
        !showFootnotePrompt &&
        !showShareSheet

    DisposableEffect(context, view, immersiveBarsHidden) {
        val window = (context as? Activity)?.window
        val controller = window?.let { WindowCompat.getInsetsController(it, view) }
        if (controller != null) {
            controller.systemBarsBehavior =
                WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
            if (immersiveBarsHidden) {
                controller.hide(WindowInsetsCompat.Type.systemBars())
            } else {
                controller.show(WindowInsetsCompat.Type.systemBars())
            }
        }
        onDispose {
            controller?.show(WindowInsetsCompat.Type.systemBars())
        }
    }

    // Re-claim reader focus whenever controls auto-hide into immersive mode or dialogs close
    LaunchedEffect(
        immersiveBarsHidden,
        showControls,
        showComfortSheet,
        showTocSheet,
        showSearchDialog,
        showFootnotePrompt,
        showShareSheet,
        state.loadError
    ) {
        if (state.loadError == null &&
            !showComfortSheet &&
            !showTocSheet &&
            !showSearchDialog &&
            !showFootnotePrompt &&
            !showShareSheet
        ) {
            try {
                readerFocusRequester.requestFocus()
            } catch (_: Exception) {
            }
        }
    }

    val stopVolumeScrolling = remember {
        {
            heldVolumeDirection = 0
            pendingStepDeltaPx = 0f
            activePanTargetY = null
            holdScrollJob?.cancel()
            holdScrollJob = null
            stepScrollJob?.cancel()
            stepScrollJob = null
        }
    }

    // Intercept hardware volume keys with token-safe registration, rapid-tap accumulation,
    // and smooth press-and-hold continuous scrolling across all reading modes
    DisposableEffect(
        volumeDispatcher,
        lifecycleOwner,
        state.volumeButtonsPageTurnEnabled,
        state.loadError
    ) {
        val dispatcher = volumeDispatcher
        val shouldCapture = dispatcher != null &&
            state.volumeButtonsPageTurnEnabled &&
            state.loadError == null

        fun startStepDrainLoop() {
            if (stepScrollJob?.isActive == true) return
            stepScrollJob = volumeCoroutineScope.launch {
                val frameMs = VolumeKeyScrollPhysics.FRAME_STEP_MS
                while (isActive && abs(pendingStepDeltaPx) > 0.5f) {
                    val remaining = pendingStepDeltaPx
                    val slice = if (abs(remaining) < 6f) remaining else remaining * 0.28f
                    pendingStepDeltaPx -= slice
                    val curState = latestReaderState
                    when {
                        curState.textReflowMode -> {
                            val nextVal = (reflowScrollState.value + slice.roundToInt())
                                .coerceIn(0, reflowScrollState.maxValue)
                            reflowScrollState.scrollTo(nextVal)
                        }
                        curState.isContinuousScroll -> {
                            val scaleDenom = curState.zoomScale.coerceAtLeast(1f)
                            continuousListState.dispatchRawDelta(slice / scaleDenom)
                        }
                        else -> {
                            pendingStepDeltaPx = 0f
                        }
                    }
                    delay(frameMs)
                }
                pendingStepDeltaPx = 0f
            }
        }

        fun triggerSingleStep(isDownKey: Boolean) {
            val curState = latestReaderState
            val stepFraction = curState.volumeScrollStepFraction.coerceIn(
                ReaderZoomMath.VOLUME_SCROLL_MIN_FRACTION,
                ReaderZoomMath.VOLUME_SCROLL_MAX_FRACTION
            )
            val stepPx = viewportHeightForKeysPx.coerceAtLeast(300f) * stepFraction

            when {
                curState.textReflowMode -> {
                    val atBottom = reflowScrollState.maxValue == 0 ||
                        reflowScrollState.value >= reflowScrollState.maxValue - 2
                    val atTop = reflowScrollState.maxValue == 0 ||
                        reflowScrollState.value <= 2
                    if (isDownKey && atBottom) {
                        pendingStepDeltaPx = 0f
                        viewModel.nextPage()
                    } else if (!isDownKey && atTop) {
                        pendingStepDeltaPx = 0f
                        viewModel.prevPage()
                    } else {
                        pendingStepDeltaPx += if (isDownKey) stepPx else -stepPx
                        startStepDrainLoop()
                    }
                }
                curState.isContinuousScroll -> {
                    pendingStepDeltaPx += if (isDownKey) stepPx else -stepPx
                    startStepDrainLoop()
                }
                else -> {
                    val basePan = Offset(
                        x = latestPanOffset.x,
                        y = activePanTargetY ?: latestPanOffset.y
                    )
                    when (
                        val action = ReaderZoomMath.computeSinglePageVolumeAction(
                            isVolumeDown = isDownKey,
                            currentZoom = curState.zoomScale,
                            currentPan = basePan,
                            canvasW = viewportWidthForKeysPx,
                            canvasH = viewportHeightForKeysPx,
                            stepFraction = stepFraction
                        )
                    ) {
                        is ReaderZoomMath.VolumeKeyVerticalAction.PanTo -> {
                            stepScrollJob?.cancel()
                            val startY = latestPanOffset.y
                            val targetY = action.nextPan.y
                            activePanTargetY = targetY
                            stepScrollJob = volumeCoroutineScope.launch {
                                try {
                                    animate(
                                        initialValue = startY,
                                        targetValue = targetY,
                                        animationSpec = tween(durationMillis = 165)
                                    ) { animatedY, _ ->
                                        panOffset = Offset(action.nextPan.x, animatedY)
                                    }
                                } finally {
                                    if (activePanTargetY == targetY) {
                                        activePanTargetY = null
                                    }
                                }
                            }
                        }
                        ReaderZoomMath.VolumeKeyVerticalAction.TurnNextPage -> {
                            activePanTargetY = null
                            viewModel.nextPage()
                        }
                        ReaderZoomMath.VolumeKeyVerticalAction.TurnPrevPage -> {
                            activePanTargetY = null
                            viewModel.prevPage()
                        }
                    }
                }
            }
        }

        fun startHoldContinuousLoop(direction: Int) {
            holdScrollJob?.cancel()
            holdScrollJob = volumeCoroutineScope.launch {
                delay(VolumeKeyScrollPhysics.HOLD_ACTIVATION_DELAY_MS)
                if (heldVolumeDirection != direction) return@launch
                stepScrollJob?.cancel()
                pendingStepDeltaPx = 0f
                activePanTargetY = null

                var lastPageFlipMs = System.currentTimeMillis()
                while (isActive && heldVolumeDirection == direction) {
                    val curState = latestReaderState
                    val isDown = direction > 0
                    val stepFraction = curState.volumeScrollStepFraction.coerceIn(
                        ReaderZoomMath.VOLUME_SCROLL_MIN_FRACTION,
                        ReaderZoomMath.VOLUME_SCROLL_MAX_FRACTION
                    )
                    val speedPxPerSec = VolumeKeyScrollPhysics.computeContinuousHoldSpeedPxPerSec(
                        viewportHeightPx = viewportHeightForKeysPx,
                        stepFraction = stepFraction
                    )
                    val frameDelta = speedPxPerSec * (VolumeKeyScrollPhysics.FRAME_STEP_MS / 1000f)
                    val cadenceMs = VolumeKeyScrollPhysics.computeSinglePageHoldCadenceMs(stepFraction)
                    val nowMs = System.currentTimeMillis()

                    when {
                        curState.textReflowMode -> {
                            val atBottom = reflowScrollState.maxValue == 0 ||
                                reflowScrollState.value >= reflowScrollState.maxValue - 2
                            val atTop = reflowScrollState.maxValue == 0 ||
                                reflowScrollState.value <= 2
                            if (isDown && atBottom) {
                                if (nowMs - lastPageFlipMs >= cadenceMs) {
                                    lastPageFlipMs = nowMs
                                    viewModel.nextPage()
                                }
                            } else if (!isDown && atTop) {
                                if (nowMs - lastPageFlipMs >= cadenceMs) {
                                    lastPageFlipMs = nowMs
                                    viewModel.prevPage()
                                }
                            } else {
                                val deltaInt = (if (isDown) frameDelta else -frameDelta).roundToInt()
                                val stepInt = if (deltaInt == 0) (if (isDown) 1 else -1) else deltaInt
                                val nextVal = (reflowScrollState.value + stepInt)
                                    .coerceIn(0, reflowScrollState.maxValue)
                                reflowScrollState.scrollTo(nextVal)
                            }
                        }
                        curState.isContinuousScroll -> {
                            val scaleDenom = curState.zoomScale.coerceAtLeast(1f)
                            val signedDelta = if (isDown) frameDelta else -frameDelta
                            continuousListState.dispatchRawDelta(signedDelta / scaleDenom)
                        }
                        else -> {
                            val zoom = curState.zoomScale
                            if (zoom <= 1.02f) {
                                if (nowMs - lastPageFlipMs >= cadenceMs) {
                                    lastPageFlipMs = nowMs
                                    if (isDown) viewModel.nextPage() else viewModel.prevPage()
                                }
                            } else {
                                val (_, maxY) = ReaderZoomMath.computeDynamicPanBounds(
                                    scale = zoom,
                                    canvasW = viewportWidthForKeysPx,
                                    canvasH = viewportHeightForKeysPx
                                )
                                val curPan = latestPanOffset
                                if (isDown && curPan.y <= -maxY + 2f) {
                                    if (nowMs - lastPageFlipMs >= cadenceMs) {
                                        lastPageFlipMs = nowMs
                                        viewModel.nextPage()
                                    }
                                } else if (!isDown && curPan.y >= maxY - 2f) {
                                    if (nowMs - lastPageFlipMs >= cadenceMs) {
                                        lastPageFlipMs = nowMs
                                        viewModel.prevPage()
                                    }
                                } else {
                                    val nextY = (curPan.y + (if (isDown) -frameDelta else frameDelta))
                                        .coerceIn(-maxY, maxY)
                                    panOffset = Offset(curPan.x, nextY)
                                }
                            }
                        }
                    }
                    delay(VolumeKeyScrollPhysics.FRAME_STEP_MS)
                }
            }
        }

        val volumeKeyHandler: (KeyEvent) -> Boolean = { event ->
            val isDownKey = event.keyCode == KeyEvent.KEYCODE_VOLUME_DOWN
            val isUpKey = event.keyCode == KeyEvent.KEYCODE_VOLUME_UP
            if (isDownKey || isUpKey) {
                val direction = if (isDownKey) 1 else -1
                when (event.action) {
                    KeyEvent.ACTION_DOWN -> {
                        if (event.repeatCount == 0) {
                            lastInteractionTick++
                            heldVolumeDirection = direction
                            triggerSingleStep(isDownKey)
                            startHoldContinuousLoop(direction)
                        } else if (heldVolumeDirection != direction) {
                            heldVolumeDirection = direction
                            startHoldContinuousLoop(direction)
                        }
                        true
                    }
                    KeyEvent.ACTION_UP -> {
                        if (heldVolumeDirection == direction || event.isCanceled) {
                            heldVolumeDirection = 0
                            holdScrollJob?.cancel()
                            holdScrollJob = null
                        }
                        true
                    }
                    else -> true
                }
            } else {
                false
            }
        }

        fun bindHandler() {
            if (shouldCapture) {
                dispatcher?.register(
                    ownerToken = volumeOwnerToken,
                    handler = volumeKeyHandler,
                    onFocusLost = { stopVolumeScrolling() }
                )
            } else {
                stopVolumeScrolling()
                dispatcher?.unregister(volumeOwnerToken)
            }
        }

        bindHandler()

        val resumeObserver = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_RESUME -> {
                    bindHandler()
                    try {
                        readerFocusRequester.requestFocus()
                    } catch (_: Exception) {
                    }
                }
                Lifecycle.Event.ON_PAUSE -> {
                    stopVolumeScrolling()
                }
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(resumeObserver)

        onDispose {
            lifecycleOwner.lifecycle.removeObserver(resumeObserver)
            stopVolumeScrolling()
            dispatcher?.unregister(volumeOwnerToken)
        }
    }

    // Smart Ambient Light Sensor (TYPE_LIGHT) with EMA smoothing & lifecycle-aware unregister
    DisposableEffect(
        context,
        lifecycleOwner,
        state.adaptiveAmbientComfortEnabled,
        state.loadError,
        manualComfortOverride
    ) {
        val sensorManager = context.getSystemService(Context.SENSOR_SERVICE) as? SensorManager
        val lightSensor = sensorManager?.getDefaultSensor(Sensor.TYPE_LIGHT)
        val shouldListen = state.adaptiveAmbientComfortEnabled &&
            state.loadError == null &&
            !manualComfortOverride &&
            lightSensor != null

        var smoothedLux: Float? = null
        var lastAppliedMs = 0L

        val listener = object : SensorEventListener {
            override fun onSensorChanged(event: SensorEvent) {
                val rawLux = event.values.firstOrNull() ?: return
                val nextSmoothed = AmbientLightComfortCalculator.smoothLux(smoothedLux, rawLux)
                smoothedLux = nextSmoothed

                val now = System.currentTimeMillis()
                if (lastAppliedMs != 0L && now - lastAppliedMs < 1500L) return

                val target = AmbientLightComfortCalculator.computeTargetsForLux(nextSmoothed)
                val curState = viewModel.uiState.value
                val warmthDiff = abs(curState.warmthFilterStrength - target.warmthStrength)
                val dimmerDiff = abs(curState.readerDimmerAlpha - target.dimmerAlpha)
                if (warmthDiff >= 0.04f || dimmerDiff >= 0.04f || lastAppliedMs == 0L) {
                    lastAppliedMs = now
                    viewModel.applyAmbientComfortTargets(
                        warmthStrength = target.warmthStrength,
                        dimmerAlpha = target.dimmerAlpha
                    )
                }
            }

            override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) = Unit
        }

        val observer = LifecycleEventObserver { _, event ->
            if (!shouldListen) return@LifecycleEventObserver
            when (event) {
                Lifecycle.Event.ON_RESUME -> {
                    sensorManager?.registerListener(listener, lightSensor, SensorManager.SENSOR_DELAY_UI)
                }
                Lifecycle.Event.ON_PAUSE -> {
                    sensorManager?.unregisterListener(listener)
                }
                else -> Unit
            }
        }

        if (shouldListen) {
            lifecycleOwner.lifecycle.addObserver(observer)
            if (lifecycleOwner.lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED)) {
                sensorManager?.registerListener(listener, lightSensor, SensorManager.SENSOR_DELAY_UI)
            }
        }

        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
            sensorManager?.unregisterListener(listener)
        }
    }

    // Save book + silent backup.json on close (non-cancellable via repository scope)
    BackHandler {
        viewModel.onCloseBook()
        onNavigateBack()
    }

    DisposableEffect(Unit) {
        onDispose {
            viewModel.onCloseBook()
        }
    }

    LaunchedEffect(state.statusMessage) {
        val msg = state.statusMessage
        if (msg != null) {
            snackbarHostState.showSnackbar(msg)
            viewModel.clearStatusMessage()
        }
    }

    // Full Focus Mode: Auto-hide reader chrome after inactivity & while scrolling
    LaunchedEffect(
        showControls,
        state.focusAutoHideEnabled,
        lastInteractionTick,
        showComfortSheet,
        showTocSheet,
        showSearchDialog,
        showFootnotePrompt,
        showShareSheet,
        showMoreTools,
        state.loadError
    ) {
        if (showControls &&
            state.focusAutoHideEnabled &&
            !showComfortSheet &&
            !showTocSheet &&
            !showSearchDialog &&
            !showFootnotePrompt &&
            !showShareSheet &&
            !showMoreTools &&
            state.loadError == null
        ) {
            delay(4200L)
            showControls = false
        }
    }

    LaunchedEffect(
        continuousListState.isScrollInProgress,
        reflowScrollState.isScrollInProgress,
        state.focusAutoHideEnabled
    ) {
        if ((continuousListState.isScrollInProgress || reflowScrollState.isScrollInProgress) &&
            state.focusAutoHideEnabled &&
            showControls
        ) {
            showControls = false
        }
    }

    // Smooth Auto-Scroll loop
    LaunchedEffect(state.isAutoScrolling, state.autoScrollSpeed, state.textReflowMode, state.isContinuousScroll) {
        if (state.isAutoScrolling) {
            while (isActive) {
                when {
                    state.textReflowMode -> {
                        val delta = (state.autoScrollSpeed * 2.5f).roundToInt().coerceAtLeast(1)
                        reflowScrollState.scrollTo((reflowScrollState.value + delta).coerceAtMost(reflowScrollState.maxValue))
                    }
                    state.isContinuousScroll -> {
                        continuousListState.dispatchRawDelta(state.autoScrollSpeed * 2.2f)
                    }
                    else -> {
                        panOffset = Offset(
                            x = panOffset.x,
                            y = panOffset.y - (state.autoScrollSpeed * 1.8f)
                        )
                    }
                }
                delay(24L)
            }
        }
    }

    val bgColor = when (state.themeMode) {
        ReaderThemeMode.AMOLED -> Color(0xFF000000)
        ReaderThemeMode.DARK -> Color(0xFF141C18)
        ReaderThemeMode.SEPIA -> SepiaBackground
        ReaderThemeMode.ORIGINAL -> Color(0xFFEAEFEC)
    }

    val curOrigPage = viewModel.currentOriginalPageIndex()
    val pageProgress = if (state.slots.isNotEmpty()) {
        ((state.currentSlotIndex + 1).toFloat() / state.slots.size.toFloat()).coerceIn(0f, 1f)
    } else 0f

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(bgColor)
            .windowInsetsPadding(WindowInsets.displayCutout)
            .focusRequester(readerFocusRequester)
            .focusable()
            .onPreviewKeyEvent { keyEvent ->
                val native = keyEvent.nativeKeyEvent
                volumeDispatcher?.isVolumeKeyCode(native.keyCode) == true &&
                    volumeDispatcher.dispatch(native)
            }
    ) {
        viewportWidthForKeysPx = constraints.maxWidth.toFloat().coerceAtLeast(1f)
        viewportHeightForKeysPx = constraints.maxHeight.toFloat().coerceAtLeast(1f)
        val useSupportingSidePane = maxWidth >= 840.dp && showTocSheet

        Row(modifier = Modifier.fillMaxSize()) {
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
            ) {
        if (state.isLoading) {
            CircularProgressIndicator(
                color = EmeraldPrimary,
                modifier = Modifier.align(Alignment.Center)
            )
        } else if (state.loadError != null) {
            Surface(
                color = ObsidianSurface,
                shape = RoundedCornerShape(26.dp),
                border = BorderStroke(0.85.dp, ErrorCrimson.copy(alpha = 0.45f)),
                modifier = Modifier
                    .align(Alignment.Center)
                    .padding(24.dp)
                    .widthIn(max = 420.dp)
                    .fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(26.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(64.dp)
                            .clip(CircleShape)
                            .background(ErrorCrimson.copy(alpha = 0.14f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Filled.ErrorOutline,
                            contentDescription = null,
                            tint = ErrorCrimson,
                            modifier = Modifier.size(34.dp)
                        )
                    }
                    Text(
                        text = "تعذر فتح المستند",
                        fontFamily = AmiriFontFamily,
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Bold,
                        color = TextPrimary
                    )
                    Text(
                        text = state.loadError ?: "",
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextSecondary,
                        textAlign = TextAlign.Center
                    )
                    Button(
                        onClick = { relinkPdfLauncher.launch(arrayOf("application/pdf")) },
                        shape = RoundedCornerShape(16.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = EmeraldPrimary),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("relink_pdf_btn")
                    ) {
                        Icon(Icons.Filled.FolderOpen, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("إعادة ربط الملف وحفظه للأبد")
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        OutlinedButton(
                            onClick = { viewModel.retryOpenBook() },
                            shape = RoundedCornerShape(14.dp),
                            border = BorderStroke(0.75.dp, ObsidianOutline),
                            modifier = Modifier.weight(1f).height(44.dp)
                        ) {
                            Icon(Icons.Filled.Refresh, contentDescription = null, modifier = Modifier.size(17.dp))
                            Spacer(Modifier.width(5.dp))
                            Text("إعادة المحاولة")
                        }
                        OutlinedButton(
                            onClick = onNavigateBack,
                            shape = RoundedCornerShape(14.dp),
                            border = BorderStroke(0.75.dp, ObsidianOutline),
                            modifier = Modifier.weight(1f).height(44.dp)
                        ) {
                            Text("العودة للمكتبة")
                        }
                    }
                }
            }
        } else if (state.isContinuousScroll && !state.textReflowMode) {
            ContinuousPdfStripView(
                state = state,
                viewModel = viewModel,
                listState = continuousListState,
                onToggleControls = { showControls = !showControls },
                modifier = Modifier.fillMaxSize()
            )
        } else if (state.textReflowMode) {
            val textColor = when (state.themeMode) {
                ReaderThemeMode.AMOLED -> Color(0xFFF3F6F4)
                ReaderThemeMode.DARK -> Color(0xFFF1F5F3)
                ReaderThemeMode.SEPIA -> SepiaText
                ReaderThemeMode.ORIGINAL -> Color(0xFF0F1D17)
            }
            var totalReflowSwipe by remember { mutableFloatStateOf(0f) }
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .pointerInput(state.currentSlotIndex) {
                        detectHorizontalDragGestures(
                            onDragStart = { totalReflowSwipe = 0f },
                            onHorizontalDrag = { _, dragAmount -> totalReflowSwipe += dragAmount },
                            onDragEnd = {
                                if (totalReflowSwipe > 110f) {
                                    viewModel.nextPage()
                                } else if (totalReflowSwipe < -110f) {
                                    viewModel.prevPage()
                                }
                            }
                        )
                    }
                    .verticalScroll(reflowScrollState)
                    .clickable { showControls = !showControls }
                    .padding(horizontal = 20.dp, vertical = 64.dp)
            ) {
                val strings = appStrings()
                if (state.isOcrInProgress) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.padding(bottom = 12.dp)
                    ) {
                        CircularProgressIndicator(
                            color = EmeraldPrimary,
                            strokeWidth = 2.dp,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = strings.ocrScanningPage,
                            style = MaterialTheme.typography.bodySmall,
                            color = EmeraldBright
                        )
                    }
                } else if (state.isCurrentTextFromOcr && state.currentExtractedText.isNotBlank()) {
                    Surface(
                        color = EmeraldContainer,
                        shape = RoundedCornerShape(999.dp),
                        modifier = Modifier.padding(bottom = 10.dp)
                    ) {
                        Text(
                            text = strings.ocrExtractedBadge,
                            style = MaterialTheme.typography.labelSmall,
                            color = EmeraldPrimary,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                        )
                    }
                }
                val rawText = state.currentExtractedText.ifBlank {
                    if (state.isOcrInProgress) "" else strings.ocrNoTextFallbackHint
                }
                if (rawText.isNotBlank()) {
                    SelectionContainer {
                        if (state.bionicReading) {
                            Text(
                                text = viewModel.pdfEngine.buildBionicAnnotatedString(rawText),
                                fontFamily = AmiriFontFamily,
                                fontSize = state.reflowFontSizeSp.sp,
                                lineHeight = (state.reflowFontSizeSp * state.reflowLineHeight).sp,
                                color = textColor
                            )
                        } else {
                            Text(
                                text = rawText,
                                fontFamily = AmiriFontFamily,
                                fontSize = state.reflowFontSizeSp.sp,
                                lineHeight = (state.reflowFontSizeSp * state.reflowLineHeight).sp,
                                color = textColor
                            )
                        }
                    }
                }
            }
        } else {
            // PDF Bitmap Canvas + Free Pinch-Zoom (0.85x-8x) & Centroid Panning + Page Turn Swipe
            val currentZoomState by rememberUpdatedState(state.zoomScale)
            val currentHorizLock by rememberUpdatedState(state.lockHorizontalScroll)
            BoxWithConstraints(
                modifier = Modifier.fillMaxSize()
            ) {
                LaunchedEffect(constraints.maxWidth) {
                    viewModel.updateViewportWidthPx(constraints.maxWidth)
                }
                val canvasW = constraints.maxWidth.toFloat().coerceAtLeast(1f)
                val canvasH = constraints.maxHeight.toFloat().coerceAtLeast(1f)
                val currentCanvasW by rememberUpdatedState(canvasW)
                val currentCanvasH by rememberUpdatedState(canvasH)

                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .pointerInput(state.currentSlotIndex) {
                            awaitEachGesture {
                                awaitFirstDown(requireUnconsumed = false)
                                var totalHorizDrag = 0f
                                var isMultiTouch = false
                                var zoomPanStarted = false
                                do {
                                    val event = awaitPointerEvent()
                                    val pressedCount = event.changes.count { it.pressed }
                                    if (pressedCount == 0) continue

                                    if (pressedCount >= 2) isMultiTouch = true

                                    val zoomChange = event.calculateZoom()
                                    val panChange = event.calculatePan()
                                    val centroid = event.calculateCentroid(useCurrent = true)
                                    val isPinching = isMultiTouch || abs(zoomChange - 1f) > 0.004f
                                    val movedEnoughWhileZoomed = currentZoomState > 1.02f &&
                                        (abs(panChange.x) > 1.2f || abs(panChange.y) > 1.2f || zoomPanStarted)

                                    if (isPinching || movedEnoughWhileZoomed) {
                                        zoomPanStarted = true
                                        val transformed = ReaderZoomMath.applyTransform(
                                            currentScale = currentZoomState,
                                            currentPan = panOffset,
                                            zoomChange = zoomChange,
                                            panChange = panChange,
                                            centroid = centroid,
                                            canvasW = currentCanvasW,
                                            canvasH = currentCanvasH,
                                            lockHorizontal = currentHorizLock
                                        )
                                        viewModel.updateZoomScale(transformed.scale)
                                        panOffset = transformed.pan
                                        event.changes.forEach { it.consume() }
                                    } else if (currentZoomState <= 1.02f) {
                                        totalHorizDrag += panChange.x
                                        if (abs(totalHorizDrag) > viewConfiguration.touchSlop) {
                                            event.changes.forEach { it.consume() }
                                        }
                                    }
                                } while (event.changes.any { it.pressed })

                                if (!isMultiTouch && currentZoomState <= 1.02f) {
                                    if (totalHorizDrag > 100f) {
                                        viewModel.nextPage()
                                    } else if (totalHorizDrag < -100f) {
                                        viewModel.prevPage()
                                    }
                                }
                            }
                        }
                        .pointerInput(Unit) {
                            detectTapGestures(
                                onTap = { showControls = !showControls },
                                onDoubleTap = { tap ->
                                    val res = ReaderZoomMath.doubleTapZoom(
                                        currentScale = currentZoomState,
                                        tapOffset = tap,
                                        canvasW = currentCanvasW,
                                        canvasH = currentCanvasH,
                                        lockHorizontal = currentHorizLock
                                    )
                                    viewModel.updateZoomScale(res.scale)
                                    panOffset = res.pan
                                }
                            )
                        }
                        .graphicsLayer {
                            val safeScale = if (state.zoomScale.isFinite()) {
                                state.zoomScale.coerceIn(ReaderZoomMath.MIN_ZOOM, ReaderZoomMath.MAX_ZOOM)
                            } else 1f
                            val safeX = if (panOffset.x.isFinite()) panOffset.x else 0f
                            val safeY = if (panOffset.y.isFinite()) panOffset.y else 0f
                            scaleX = safeScale
                            scaleY = safeScale
                            translationX = safeX
                            translationY = safeY
                        }
                ) {
                    val bmp = state.currentBitmap
                    if (bmp != null && !bmp.isRecycled) {
                        val filter = remember(state.themeMode) {
                            viewModel.pdfEngine.buildThemeColorFilter(state.themeMode)?.asComposeColorFilter()
                        }
                        Image(
                            bitmap = bmp.asImageBitmap(),
                            contentDescription = "صفحة ${curOrigPage + 1}",
                            contentScale = ContentScale.Fit,
                            filterQuality = FilterQuality.High,
                            colorFilter = filter,
                            modifier = Modifier.fillMaxSize()
                        )
                    }
                }
            }
        }

        // Optical Reading Comfort Overlays (non-intercepting tint + calm dimmer over page content only)
        if (state.loadError == null) {
            if (state.warmthFilterStrength > 0.005f) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Color(0xFFFF8C24).copy(
                                alpha = (state.warmthFilterStrength * 0.42f).coerceIn(0f, 0.30f)
                            )
                        )
                )
            }
            if (state.readerDimmerAlpha > 0.005f) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Color.Black.copy(alpha = state.readerDimmerAlpha.coerceIn(0f, 0.70f)))
                )
            }
        }

        // Gentle Eye-Rest Break Reminder Banner
        androidx.compose.animation.AnimatedVisibility(
            visible = state.eyeRestDue && state.loadError == null,
            modifier = Modifier
                .align(Alignment.TopCenter)
                .padding(top = if (showControls) 76.dp else 18.dp, start = 14.dp, end = 14.dp)
        ) {
            EyeRestReminderBanner(
                onRested = viewModel::dismissEyeRestReminder,
                onTurnOff = { viewModel.setEyeRestIntervalMinutes(0) }
            )
        }

        // Physical Left-Edge Brightness Gesture Zone (28.dp wide strip)
        Box(
            modifier = Modifier
                .align(AbsoluteAlignment.CenterLeft)
                .width(28.dp)
                .fillMaxHeight(0.75f)
                .pointerInput(Unit) {
                    detectDragGestures(
                        onDragStart = {
                            val win = (context as? Activity)?.window
                            val current = win?.attributes?.screenBrightness ?: 0.5f
                            brightnessLevel = if (current < 0f) 0.5f else current
                            brightnessIndicatorVisible = true
                        },
                        onDrag = { change, dragAmount ->
                            change.consume()
                            brightnessLevel = (brightnessLevel - dragAmount.y / 600f).coerceIn(0.05f, 1f)
                            val win = (context as? Activity)?.window
                            win?.attributes = win?.attributes?.apply {
                                screenBrightness = brightnessLevel
                            }
                        },
                        onDragEnd = { brightnessIndicatorVisible = false },
                        onDragCancel = { brightnessIndicatorVisible = false }
                    )
                }
        )

        if (brightnessIndicatorVisible) {
            Surface(
                color = ObsidianElevated.copy(alpha = 0.92f),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .align(AbsoluteAlignment.CenterLeft)
                    .padding(start = 36.dp)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(Icons.Filled.Brightness6, contentDescription = null, tint = EmeraldBright)
                    Text("${(brightnessLevel * 100).roundToInt()}%", style = MaterialTheme.typography.labelLarge)
                }
            }
        }

        // Resume Anchor Banner
        if (state.showResumeAnchor && state.loadError == null) {
            ResumeAnchorBanner(
                lastParagraph = state.lastParagraphPreview,
                estimatedMinutesLeft = state.estimatedChapterMinutesLeft,
                onDismiss = viewModel::dismissResumeAnchor,
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .padding(top = 64.dp, start = 14.dp, end = 14.dp)
            )
        }

        // Floating Footnote / Reference Preview Card
        if (state.floatingPreviewPageIndex != null) {
            var cardOffset by remember { mutableStateOf(Offset(20f, 160f)) }
            Card(
                colors = CardDefaults.cardColors(containerColor = ObsidianSurfaceVariant),
                border = BorderStroke(1.5.dp, EmeraldPrimary),
                shape = RoundedCornerShape(18.dp),
                modifier = Modifier
                    .offset { IntOffset(cardOffset.x.roundToInt(), cardOffset.y.roundToInt()) }
                    .width(260.dp)
                    .pointerInput(Unit) {
                        detectDragGestures { change, dragAmount ->
                            change.consume()
                            cardOffset += dragAmount
                        }
                    }
            ) {
                Column(modifier = Modifier.padding(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "معاينة هامش: ص ${state.floatingPreviewPageIndex!! + 1}",
                            style = MaterialTheme.typography.labelLarge,
                            color = EmeraldBright
                        )
                        Row {
                            TextButton(
                                onClick = {
                                    viewModel.goToOriginalPage(state.floatingPreviewPageIndex!!)
                                    viewModel.closeFloatingPreview()
                                }
                            ) {
                                Text("انتقال")
                            }
                            IconButton(
                                onClick = viewModel::closeFloatingPreview,
                                modifier = Modifier.size(32.dp)
                            ) {
                                Icon(Icons.Filled.Close, contentDescription = "رجوع بدون فقدان الموضع")
                            }
                        }
                    }
                    state.floatingPreviewBitmap?.let { bmp ->
                        Image(
                            bitmap = bmp.asImageBitmap(),
                            contentDescription = "صفحة الهامش",
                            contentScale = ContentScale.FillWidth,
                            filterQuality = FilterQuality.High,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(220.dp)
                                .clip(RoundedCornerShape(10.dp))
                        )
                    }
                }
            }
        }

        // Floating Zoom Reset Pill when zoomed
        if (abs(state.zoomScale - 1f) > 0.08f && !state.textReflowMode && state.loadError == null) {
            Surface(
                color = ObsidianElevated.copy(alpha = 0.92f),
                border = BorderStroke(1.dp, EmeraldPrimary.copy(alpha = 0.65f)),
                shape = RoundedCornerShape(999.dp),
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(top = if (showControls) 68.dp else 14.dp, end = 14.dp)
                    .clickable {
                        viewModel.updateZoomScale(1f)
                        panOffset = Offset.Zero
                    }
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = "${String.format(Locale.US, "%.1f", state.zoomScale)}x • 1x",
                        style = MaterialTheme.typography.labelMedium,
                        color = EmeraldBright,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }

        // Top Floating Toolbar
        androidx.compose.animation.AnimatedVisibility(
            visible = showControls && state.loadError == null,
            modifier = Modifier
                .align(Alignment.TopCenter)
                .windowInsetsPadding(WindowInsets.statusBars)
        ) {
            Surface(
                color = ObsidianSurface.copy(alpha = 0.96f),
                border = BorderStroke(0.75.dp, ObsidianOutline.copy(alpha = 0.85f)),
                shape = RoundedCornerShape(22.dp),
                shadowElevation = 4.dp,
                modifier = Modifier
                    .widthIn(max = 860.dp)
                    .fillMaxWidth()
                    .padding(horizontal = 10.dp, vertical = 6.dp)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 8.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                        IconButton(
                            onClick = {
                                viewModel.onCloseBook()
                                onNavigateBack()
                            },
                            modifier = Modifier.minimumInteractiveComponentSize()
                        ) {
                            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "رجوع")
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = state.title,
                                style = MaterialTheme.typography.titleSmall,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = if (state.rawTotalPages > 0) {
                                    "ص ${curOrigPage + 1}/${state.rawTotalPages} • ~${state.estimatedChapterMinutesLeft} د للفصل"
                                } else state.folderName,
                                style = MaterialTheme.typography.labelSmall,
                                color = EmeraldBright
                            )
                        }
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        IconButton(
                            onClick = { showSearchDialog = true },
                            modifier = Modifier.testTag("reader_search_btn")
                        ) {
                            Icon(Icons.Filled.Search, contentDescription = "بحث")
                        }
                        IconButton(
                            onClick = { showFootnotePrompt = true },
                            modifier = Modifier.testTag("reader_footnote_btn")
                        ) {
                            Icon(Icons.Filled.PictureInPictureAlt, contentDescription = "معاينة هامش عائمة")
                        }
                        IconButton(
                            onClick = { showTocSheet = !showTocSheet },
                            modifier = Modifier.testTag("reader_toc_btn")
                        ) {
                            Icon(Icons.AutoMirrored.Filled.FormatListBulleted, contentDescription = "الفهرس")
                        }
                    }
                }
            }
        }

        // Bottom Pure Reading Controls
        androidx.compose.animation.AnimatedVisibility(
            visible = showControls && state.loadError == null,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .windowInsetsPadding(WindowInsets.navigationBars)
                .padding(horizontal = 10.dp, vertical = 8.dp)
        ) {
            Surface(
                color = ObsidianSurface.copy(alpha = 0.96f),
                border = BorderStroke(0.75.dp, ObsidianOutline.copy(alpha = 0.85f)),
                shape = RoundedCornerShape(24.dp),
                shadowElevation = 6.dp,
                modifier = Modifier
                    .widthIn(max = 760.dp)
                    .fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (state.isPreparingDocumentAction) {
                        LinearProgressIndicator(
                            color = EmeraldPrimary,
                            trackColor = ObsidianOutline.copy(alpha = 0.4f),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(2.5.dp)
                        )
                    }
                    if (showMoreTools) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            FilterChip(
                                selected = state.isContinuousScroll,
                                onClick = viewModel::toggleContinuousScroll,
                                label = { Text(if (state.isContinuousScroll) "شريط طويل" else "صفحات") },
                                leadingIcon = {
                                    Icon(
                                        if (state.isContinuousScroll) Icons.Filled.ViewDay else Icons.Filled.AutoStories,
                                        contentDescription = null,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            )
                            FilterChip(
                                selected = state.autoCrop,
                                onClick = viewModel::toggleAutoCrop,
                                label = { Text("قص الهوامش") },
                                leadingIcon = { Icon(Icons.Filled.Crop, contentDescription = null, modifier = Modifier.size(16.dp)) }
                            )
                            FilterChip(
                                selected = state.lockHorizontalScroll,
                                onClick = viewModel::toggleHorizontalScrollLock,
                                label = { Text("قفل أفقي") },
                                leadingIcon = {
                                    Icon(
                                        if (state.lockHorizontalScroll) Icons.Filled.Lock else Icons.Filled.LockOpen,
                                        contentDescription = null,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            )
                            FilterChip(
                                selected = state.isAutoScrolling,
                                onClick = viewModel::toggleAutoScroll,
                                label = { Text("تمرير آلي") },
                                leadingIcon = { Icon(Icons.Filled.PlayArrow, contentDescription = null, modifier = Modifier.size(16.dp)) }
                            )
                            FilterChip(
                                selected = false,
                                onClick = {
                                    lastInteractionTick++
                                    viewModel.runDocumentAction {
                                        val txt = viewModel.extractCurrentPageTextWithOcrFallback()
                                        if (txt.isNotBlank()) {
                                            ReaderDocumentActions.copyTextToClipboard(
                                                context = context,
                                                label = "${state.title} - ${readerStrings.pageLabel(curOrigPage + 1)}",
                                                text = txt
                                            )
                                            viewModel.showTransientMessage(readerStrings.pageTextCopiedMsg)
                                        } else {
                                            viewModel.showTransientMessage(readerStrings.noPageTextFoundMsg)
                                        }
                                    }
                                },
                                label = { Text(readerStrings.copyPageTextAction) },
                                leadingIcon = { Icon(Icons.Filled.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp)) },
                                modifier = Modifier.testTag("chip_copy_page_text")
                            )
                            FilterChip(
                                selected = false,
                                onClick = {
                                    lastInteractionTick++
                                    showShareSheet = true
                                },
                                label = { Text(readerStrings.shareAction) },
                                leadingIcon = { Icon(Icons.Filled.Share, contentDescription = null, modifier = Modifier.size(16.dp)) },
                                modifier = Modifier.testTag("chip_share_book")
                            )
                            FilterChip(
                                selected = false,
                                onClick = {
                                    lastInteractionTick++
                                    val suggested = ReaderDocumentActions.sanitizeExportFileName(
                                        title = state.title,
                                        suffix = "p${curOrigPage + 1}",
                                        extension = "png"
                                    )
                                    exportPageImageLauncher.launch(suggested)
                                },
                                label = { Text(readerStrings.savePageImageAction) },
                                leadingIcon = { Icon(Icons.Filled.Image, contentDescription = null, modifier = Modifier.size(16.dp)) },
                                modifier = Modifier.testTag("chip_save_page_image")
                            )
                            FilterChip(
                                selected = false,
                                onClick = {
                                    lastInteractionTick++
                                    val started = ReaderDocumentActions.printPdfDocument(
                                        context = context,
                                        pdfEngine = viewModel.pdfEngine,
                                        bookUri = Uri.parse(state.bookUri),
                                        jobTitle = state.title
                                    )
                                    if (!started) {
                                        viewModel.showTransientMessage(readerStrings.printUnavailableMsg)
                                    }
                                },
                                label = { Text(readerStrings.printDocumentAction) },
                                leadingIcon = { Icon(Icons.Filled.Print, contentDescription = null, modifier = Modifier.size(16.dp)) },
                                modifier = Modifier.testTag("chip_print_pdf")
                            )
                        }
                    }

                    if (state.textReflowMode) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            FilterChip(
                                selected = state.bionicReading,
                                onClick = viewModel::toggleBionicReading,
                                label = { Text("Bionic Reading") },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = EmeraldContainer
                                )
                            )
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                IconButton(onClick = { viewModel.adjustReflowFontSize(-2f) }) {
                                    Icon(Icons.Filled.Remove, contentDescription = "تصغير الخط")
                                }
                                Text("${state.reflowFontSizeSp.toInt()}sp", style = MaterialTheme.typography.labelMedium)
                                IconButton(onClick = { viewModel.adjustReflowFontSize(2f) }) {
                                    Icon(Icons.Filled.Add, contentDescription = "تكبير الخط")
                                }
                                IconButton(onClick = { viewModel.adjustReflowLineHeight(0.15f) }) {
                                    Icon(Icons.Filled.AutoAwesome, contentDescription = "تباعد الأسطر")
                                }
                            }
                        }
                    }

                    if (state.isAutoScrolling) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text("التمرير الآلي", style = MaterialTheme.typography.labelMedium, color = EmeraldBright)
                            Slider(
                                value = state.autoScrollSpeed,
                                onValueChange = viewModel::setAutoScrollSpeed,
                                valueRange = 0.5f..3.0f,
                                colors = SliderDefaults.colors(thumbColor = EmeraldPrimary, activeTrackColor = EmeraldPrimary),
                                modifier = Modifier.weight(1f)
                            )
                            IconButton(onClick = viewModel::toggleAutoScroll) {
                                Icon(Icons.Filled.Stop, contentDescription = "إيقاف التمرير")
                            }
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        IconButton(
                            onClick = {
                                lastInteractionTick++
                                viewModel.prevPage()
                            },
                            modifier = Modifier.minimumInteractiveComponentSize()
                        ) {
                            Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = "الصفحة السابقة")
                        }
                        IconButton(
                            onClick = {
                                lastInteractionTick++
                                showComfortSheet = true
                            },
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("reader_comfort_btn")
                        ) {
                            val comfortActive = state.warmthFilterStrength > 0.02f || state.readerDimmerAlpha > 0.02f
                            Icon(
                                imageVector = Icons.Filled.RemoveRedEye,
                                contentDescription = appStrings().eyeComfortTitle,
                                tint = if (comfortActive) WarmGoldAccent else EmeraldBright
                            )
                        }
                        IconButton(
                            onClick = {
                                lastInteractionTick++
                                val next = when (state.themeMode) {
                                    ReaderThemeMode.AMOLED -> ReaderThemeMode.DARK
                                    ReaderThemeMode.DARK -> ReaderThemeMode.SEPIA
                                    ReaderThemeMode.SEPIA -> ReaderThemeMode.ORIGINAL
                                    ReaderThemeMode.ORIGINAL -> ReaderThemeMode.AMOLED
                                }
                                viewModel.setThemeMode(next)
                            },
                            modifier = Modifier.minimumInteractiveComponentSize()
                        ) {
                            Icon(Icons.Filled.ColorLens, contentDescription = "تبديل الثيم", tint = EmeraldBright)
                        }
                        IconButton(
                            onClick = {
                                lastInteractionTick++
                                viewModel.toggleTextReflow()
                            },
                            modifier = Modifier.minimumInteractiveComponentSize()
                        ) {
                            Icon(
                                Icons.Filled.TextFields,
                                contentDescription = "النص المتدفق",
                                tint = if (state.textReflowMode) EmeraldPrimary else TextSecondary
                            )
                        }
                        IconButton(
                            onClick = {
                                lastInteractionTick++
                                viewModel.toggleContinuousScroll()
                            },
                            modifier = Modifier.minimumInteractiveComponentSize()
                        ) {
                            Icon(
                                imageVector = if (state.isContinuousScroll) Icons.Filled.ViewDay else Icons.Filled.AutoStories,
                                contentDescription = if (state.isContinuousScroll) "وضع الشريط الطويل" else "وضع الصفحات",
                                tint = if (state.isContinuousScroll) EmeraldPrimary else TextSecondary
                            )
                        }
                        IconButton(
                            onClick = {
                                lastInteractionTick++
                                showMoreTools = !showMoreTools
                            },
                            modifier = Modifier.minimumInteractiveComponentSize()
                        ) {
                            Icon(
                                Icons.Filled.Tune,
                                contentDescription = "أدوات القراءة الإضافية",
                                tint = if (showMoreTools) EmeraldPrimary else TextSecondary
                            )
                        }
                        IconButton(
                            onClick = {
                                lastInteractionTick++
                                viewModel.nextPage()
                            },
                            modifier = Modifier.minimumInteractiveComponentSize()
                        ) {
                            Icon(Icons.AutoMirrored.Filled.KeyboardArrowLeft, contentDescription = "الصفحة التالية")
                        }
                    }
                }
            }
        }

        // 2px Linear Progress Bar fixed at very bottom edge
        Box(
            modifier = Modifier
                .align(Alignment.BottomStart)
                .fillMaxWidth()
                .height(2.dp)
                .background(ObsidianOutline)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(pageProgress)
                    .fillMaxHeight()
                    .background(EmeraldPrimary)
            )
        }

        SnackbarHost(
            hostState = snackbarHostState,
            modifier = Modifier
                .align(Alignment.TopCenter)
                .padding(top = 60.dp)
        )
            } // End Reader Canvas Box

            if (useSupportingSidePane) {
                VerticalDivider(color = ObsidianOutline)
                Surface(
                    color = ObsidianSurface,
                    modifier = Modifier
                        .width(340.dp)
                        .fillMaxHeight()
                        .windowInsetsPadding(WindowInsets.safeDrawing)
                ) {
                    TocPanelContent(
                        tocEntries = state.tocEntries,
                        onJumpToPage = viewModel::goToOriginalPage,
                        onCloseHeader = { showTocSheet = false },
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(horizontal = 16.dp, vertical = 12.dp)
                    )
                }
            }
        }
        if (showTocSheet && maxWidth < 840.dp) {
            TocSheet(
                tocEntries = state.tocEntries,
                onJumpToPage = viewModel::goToOriginalPage,
                onDismiss = { showTocSheet = false }
            )
        }
    }

    if (showSearchDialog) {
        PdfSearchDialog(
            hits = state.searchHits,
            isSearching = state.isSearching,
            onSearch = viewModel::searchInBook,
            onJumpToPage = viewModel::goToOriginalPage,
            onDismiss = { showSearchDialog = false }
        )
    }

    if (showFootnotePrompt) {
        AlertDialog(
            onDismissRequest = { showFootnotePrompt = false },
            containerColor = ObsidianSurface,
            title = { Text("معاينة صفحة هامش عائمة") },
            text = {
                OutlinedTextField(
                    value = footnotePageInput,
                    onValueChange = { footnotePageInput = it.filter { ch -> ch.isDigit() } },
                    label = { Text("رقم الصفحة المرجعية (1 - ${state.rawTotalPages})") },
                    singleLine = true
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        val p = (footnotePageInput.toIntOrNull() ?: 1) - 1
                        viewModel.openFloatingPreview(p)
                        showFootnotePrompt = false
                    }
                ) { Text("معاينة") }
            },
            dismissButton = {
                TextButton(onClick = { showFootnotePrompt = false }) { Text("إلغاء") }
            }
        )
    }

    if (showComfortSheet) {
        ReadingComfortSheet(
            state = state,
            currentBrightness = brightnessLevel,
            onSelectTheme = viewModel::setThemeMode,
            onWarmthChange = { v ->
                manualComfortOverride = true
                viewModel.setWarmthFilterStrength(v)
            },
            onDimmerChange = { v ->
                manualComfortOverride = true
                viewModel.setReaderDimmerAlpha(v)
            },
            onBrightnessChange = { nextBrightness ->
                brightnessLevel = nextBrightness.coerceIn(0.05f, 1f)
                val win = (context as? Activity)?.window
                win?.attributes = win?.attributes?.apply {
                    screenBrightness = brightnessLevel
                }
            },
            onToggleFocusAutoHide = viewModel::toggleFocusAutoHide,
            onEnterFocusNow = {
                showComfortSheet = false
                showControls = false
            },
            onSelectEyeRestInterval = viewModel::setEyeRestIntervalMinutes,
            onToggleVolumePageTurn = viewModel::toggleVolumeButtonsPageTurn,
            onVolumeScrollStepChange = viewModel::setVolumeScrollStepFraction,
            onToggleAdaptiveComfort = {
                manualComfortOverride = false
                viewModel.toggleAdaptiveAmbientComfort()
            },
            onToggleKeepScreenOn = viewModel::toggleKeepScreenOn,
            onDismiss = {
                showComfortSheet = false
                lastInteractionTick++
            }
        )
    }

    if (showShareSheet) {
        ShareDocumentSheet(
            bookTitle = state.title,
            pageNumberOneBased = curOrigPage + 1,
            onSharePageText = {
                viewModel.runDocumentAction {
                    val txt = viewModel.extractCurrentPageTextWithOcrFallback()
                    if (txt.isNotBlank()) {
                        ReaderDocumentActions.shareTextViaSystemChooser(
                            context = context,
                            text = txt,
                            subject = "${state.title} (${readerStrings.pageLabel(curOrigPage + 1)})",
                            chooserTitle = readerStrings.shareSheetTitle
                        )
                    } else {
                        viewModel.showTransientMessage(readerStrings.noPageTextFoundMsg)
                    }
                }
            },
            onSharePageImage = {
                viewModel.runDocumentAction {
                    val pngFile = ReaderDocumentActions.exportPageToSharePngFile(
                        context = context,
                        pdfEngine = viewModel.pdfEngine,
                        bookUri = Uri.parse(state.bookUri),
                        pageIndex = curOrigPage,
                        title = state.title,
                        autoCrop = state.autoCrop
                    )
                    if (pngFile != null) {
                        ReaderDocumentActions.shareFileViaSystemChooser(
                            context = context,
                            file = pngFile,
                            mimeType = "image/png",
                            chooserTitle = readerStrings.shareSheetTitle
                        )
                    } else {
                        viewModel.showTransientMessage(readerStrings.exportOrShareFailedMsg)
                    }
                }
            },
            onShareFullPdf = {
                viewModel.runDocumentAction {
                    val pdfFile = ReaderDocumentActions.preparePdfShareFile(
                        context = context,
                        pdfEngine = viewModel.pdfEngine,
                        bookUri = Uri.parse(state.bookUri),
                        title = state.title
                    )
                    if (pdfFile != null) {
                        ReaderDocumentActions.shareFileViaSystemChooser(
                            context = context,
                            file = pdfFile,
                            mimeType = "application/pdf",
                            chooserTitle = readerStrings.shareSheetTitle
                        )
                    } else {
                        viewModel.showTransientMessage(readerStrings.exportOrShareFailedMsg)
                    }
                }
            },
            onDismiss = {
                showShareSheet = false
                lastInteractionTick++
            }
        )
    }
}
