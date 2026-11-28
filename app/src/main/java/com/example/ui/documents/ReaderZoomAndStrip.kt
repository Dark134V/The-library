package com.example.ui.documents

import android.graphics.Bitmap
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.calculateCentroid
import androidx.compose.foundation.gestures.calculatePan
import androidx.compose.foundation.gestures.calculateZoom
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.isSpecified
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.asComposeColorFilter
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.dp
import com.example.data.local.ReaderThemeMode
import com.example.ui.theme.AmoledBlack
import com.example.ui.theme.EmeraldPrimary
import com.example.ui.theme.ObsidianElevated
import com.example.ui.theme.TextSecondary
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.launch
import kotlin.math.abs

data class ZoomPanResult(
    val scale: Float,
    val pan: Offset
)

object ReaderZoomMath {
    const val MIN_ZOOM = 0.85f
    const val MAX_ZOOM = 8f
    const val VOLUME_SCROLL_MIN_FRACTION = 0.08f
    const val VOLUME_SCROLL_MAX_FRACTION = 0.85f
    const val VOLUME_SCROLL_DEFAULT_FRACTION = 0.22f

    sealed class VolumeKeyVerticalAction {
        data class PanTo(val nextPan: Offset) : VolumeKeyVerticalAction()
        data object TurnNextPage : VolumeKeyVerticalAction()
        data object TurnPrevPage : VolumeKeyVerticalAction()
    }

    fun computeSinglePageVolumeAction(
        isVolumeDown: Boolean,
        currentZoom: Float,
        currentPan: Offset,
        canvasW: Float,
        canvasH: Float,
        stepFraction: Float
    ): VolumeKeyVerticalAction {
        val safeZoom = if (currentZoom.isFinite()) currentZoom else 1f
        if (safeZoom <= 1.02f) {
            return if (isVolumeDown) VolumeKeyVerticalAction.TurnNextPage else VolumeKeyVerticalAction.TurnPrevPage
        }
        val safeH = if (canvasH.isFinite() && canvasH > 0f) canvasH else 1f
        val safeStep = (if (stepFraction.isFinite()) stepFraction else VOLUME_SCROLL_DEFAULT_FRACTION)
            .coerceIn(VOLUME_SCROLL_MIN_FRACTION, VOLUME_SCROLL_MAX_FRACTION)
        val stepPx = safeH * safeStep
        val (_, maxY) = computeDynamicPanBounds(safeZoom, canvasW, safeH)
        val safePanX = if (currentPan.x.isFinite()) currentPan.x else 0f
        val safePanY = if (currentPan.y.isFinite()) currentPan.y else 0f

        return if (isVolumeDown) {
            if (safePanY <= -maxY + 2f) {
                VolumeKeyVerticalAction.TurnNextPage
            } else {
                val targetY = (safePanY - stepPx).coerceIn(-maxY, maxY)
                VolumeKeyVerticalAction.PanTo(Offset(safePanX, targetY))
            }
        } else {
            if (safePanY >= maxY - 2f) {
                VolumeKeyVerticalAction.TurnPrevPage
            } else {
                val targetY = (safePanY + stepPx).coerceIn(-maxY, maxY)
                VolumeKeyVerticalAction.PanTo(Offset(safePanX, targetY))
            }
        }
    }

    fun computeDynamicPanBounds(scale: Float, canvasW: Float, canvasH: Float): Pair<Float, Float> {
        val safeScale = if (scale.isFinite()) scale.coerceIn(MIN_ZOOM, MAX_ZOOM) else 1f
        val safeW = if (canvasW.isFinite() && canvasW > 0f) canvasW else 1f
        val safeH = if (canvasH.isFinite() && canvasH > 0f) canvasH else 1f
        val over = (safeScale - 1f).coerceAtLeast(0f)
        val maxX = (over * safeW * 0.5f) + (if (safeScale > 1.02f) safeW * 0.08f else 0f)
        val maxY = (over * safeH * 0.5f) + (if (safeScale > 1.02f) safeH * 0.08f else 0f)
        return maxX to maxY
    }

    fun applyTransform(
        currentScale: Float,
        currentPan: Offset,
        zoomChange: Float,
        panChange: Offset,
        centroid: Offset,
        canvasW: Float,
        canvasH: Float,
        lockHorizontal: Boolean
    ): ZoomPanResult {
        val safeScale = if (currentScale.isFinite() && currentScale > 0.01f) {
            currentScale.coerceIn(MIN_ZOOM, MAX_ZOOM)
        } else 1f
        val safeZoom = if (zoomChange.isFinite() && zoomChange > 0.01f) zoomChange else 1f
        val safeW = if (canvasW.isFinite() && canvasW > 0f) canvasW else 1f
        val safeH = if (canvasH.isFinite() && canvasH > 0f) canvasH else 1f

        val newScale = (safeScale * safeZoom).coerceIn(MIN_ZOOM, MAX_ZOOM)
        if (!newScale.isFinite() || newScale <= 1.01f) {
            return ZoomPanResult(
                scale = if (newScale.isFinite()) newScale else 1f,
                pan = Offset.Zero
            )
        }

        val safePanX = if (currentPan.x.isFinite()) currentPan.x else 0f
        val safePanY = if (currentPan.y.isFinite()) currentPan.y else 0f
        val safeDx = if (panChange.x.isFinite()) panChange.x else 0f
        val safeDy = if (panChange.y.isFinite()) panChange.y else 0f

        val safeCentroid = if (centroid.isSpecified && centroid.x.isFinite() && centroid.y.isFinite()) {
            centroid
        } else {
            Offset(safeW * 0.5f, safeH * 0.5f)
        }

        val ratio = newScale / safeScale
        val focal = safeCentroid - Offset(safeW * 0.5f, safeH * 0.5f)
        val rawX = (safePanX - focal.x) * ratio + focal.x + safeDx
        val rawY = (safePanY - focal.y) * ratio + focal.y + safeDy
        val (maxX, maxY) = computeDynamicPanBounds(newScale, safeW, safeH)
        val clampedX = if (lockHorizontal || !rawX.isFinite()) 0f else rawX.coerceIn(-maxX, maxX)
        val clampedY = if (!rawY.isFinite()) 0f else rawY.coerceIn(-maxY, maxY)
        return ZoomPanResult(scale = newScale, pan = Offset(clampedX, clampedY))
    }

    fun doubleTapZoom(
        currentScale: Float,
        tapOffset: Offset,
        canvasW: Float,
        canvasH: Float,
        lockHorizontal: Boolean
    ): ZoomPanResult {
        val safeScale = if (currentScale.isFinite()) currentScale else 1f
        return if (safeScale > 1.15f) {
            ZoomPanResult(scale = 1f, pan = Offset.Zero)
        } else {
            val safeTap = if (tapOffset.isSpecified && tapOffset.x.isFinite() && tapOffset.y.isFinite()) {
                tapOffset
            } else {
                Offset(canvasW * 0.5f, canvasH * 0.5f)
            }
            applyTransform(
                currentScale = 1f,
                currentPan = Offset.Zero,
                zoomChange = 2.5f,
                panChange = Offset.Zero,
                centroid = safeTap,
                canvasW = canvasW,
                canvasH = canvasH,
                lockHorizontal = lockHorizontal
            )
        }
    }
}

@Composable
fun ContinuousPdfStripView(
    state: PdfReaderUiState,
    viewModel: PdfReaderViewModel,
    listState: LazyListState,
    onToggleControls: () -> Unit,
    modifier: Modifier = Modifier
) {
    val currentZoom by rememberUpdatedState(state.zoomScale)
    val lockHoriz by rememberUpdatedState(state.lockHorizontalScroll)
    val coroutineScope = rememberCoroutineScope()
    var panOffset by remember { mutableStateOf(Offset.Zero) }

    LaunchedEffect(state.zoomScale) {
        if (!state.zoomScale.isFinite() || state.zoomScale <= 1.01f) {
            panOffset = Offset.Zero
        }
    }

    LaunchedEffect(listState) {
        snapshotFlow { listState.firstVisibleItemIndex }
            .distinctUntilChanged()
            .collect { idx ->
                viewModel.updateCurrentSlotFromScroll(idx)
            }
    }

    val colorFilter = remember(state.themeMode) {
        viewModel.pdfEngine.buildThemeColorFilter(state.themeMode)?.asComposeColorFilter()
    }

    BoxWithConstraints(modifier = modifier.fillMaxSize()) {
        LaunchedEffect(constraints.maxWidth) {
            viewModel.updateViewportWidthPx(constraints.maxWidth)
        }
        val canvasW = constraints.maxWidth.toFloat().coerceAtLeast(1f)
        val canvasH = constraints.maxHeight.toFloat().coerceAtLeast(1f)
        val currentCanvasW by rememberUpdatedState(canvasW)
        val currentCanvasH by rememberUpdatedState(canvasH)

        val gestureModifier = Modifier
            .pointerInput(Unit) {
                awaitEachGesture {
                    awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
                    var activeDragStarted = false
                    do {
                        val event = awaitPointerEvent(PointerEventPass.Initial)
                        val pressedCount = event.changes.count { it.pressed }
                        if (pressedCount == 0) continue

                        val w = currentCanvasW
                        val h = currentCanvasH
                        if (pressedCount >= 2) {
                            val zoomChange = event.calculateZoom()
                            val panChange = event.calculatePan()
                            val centroid = event.calculateCentroid(useCurrent = true)
                            val res = ReaderZoomMath.applyTransform(
                                currentScale = currentZoom,
                                currentPan = panOffset,
                                zoomChange = zoomChange,
                                panChange = panChange,
                                centroid = centroid,
                                canvasW = w,
                                canvasH = h,
                                lockHorizontal = lockHoriz
                            )
                            viewModel.updateZoomScale(res.scale)
                            val desiredDeltaY = res.pan.y - panOffset.y
                            val scaleDenom = res.scale.coerceAtLeast(1f)
                            val consumed = if (abs(desiredDeltaY) > 0.1f) {
                                listState.dispatchRawDelta(-desiredDeltaY / scaleDenom)
                            } else 0f
                            val leftoverY = desiredDeltaY + (consumed * scaleDenom)
                            val (_, maxY) = ReaderZoomMath.computeDynamicPanBounds(res.scale, w, h)
                            val nextY = if (res.scale <= 1.01f) 0f else (panOffset.y + leftoverY).coerceIn(-maxY, maxY)
                            panOffset = Offset(res.pan.x, nextY)
                            event.changes.forEach { it.consume() }
                        } else if (pressedCount == 1 && currentZoom > 1.05f) {
                            val panChange = event.calculatePan()
                            if (abs(panChange.x) > 1.5f || abs(panChange.y) > 1.5f) {
                                activeDragStarted = true
                            }
                            if (activeDragStarted) {
                                val (maxX, maxY) = ReaderZoomMath.computeDynamicPanBounds(currentZoom, w, h)
                                val nextX = if (lockHoriz) 0f else (panOffset.x + panChange.x).coerceIn(-maxX, maxX)
                                val scaleDenom = currentZoom.coerceAtLeast(1f)
                                val consumed = if (abs(panChange.y) > 0.1f) {
                                    listState.dispatchRawDelta(-panChange.y / scaleDenom)
                                } else 0f
                                val leftoverY = panChange.y + (consumed * scaleDenom)
                                val nextY = (panOffset.y + leftoverY).coerceIn(-maxY, maxY)
                                panOffset = Offset(nextX, nextY)
                                event.changes.forEach { it.consume() }
                            }
                        }
                    } while (event.changes.any { it.pressed })
                }
            }
            .pointerInput(Unit) {
                detectTapGestures(
                    onTap = { onToggleControls() },
                    onDoubleTap = { tap ->
                        val w = currentCanvasW
                        val h = currentCanvasH
                        val res = ReaderZoomMath.doubleTapZoom(
                            currentScale = currentZoom,
                            tapOffset = tap,
                            canvasW = w,
                            canvasH = h,
                            lockHorizontal = lockHoriz
                        )
                        viewModel.updateZoomScale(res.scale)
                        panOffset = if (res.scale <= 1.01f) Offset.Zero else Offset(res.pan.x, 0f)
                        coroutineScope.launch {
                            val deltaY = tap.y - (h * 0.5f)
                            if (res.scale > 1.15f) {
                                listState.dispatchRawDelta(deltaY * 0.6f)
                            }
                        }
                    }
                )
            }

        Box(
            modifier = Modifier
                .fillMaxSize()
                .then(gestureModifier)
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
            LazyColumn(
                state = listState,
                userScrollEnabled = state.zoomScale <= 1.05f,
                contentPadding = PaddingValues(top = 60.dp, bottom = 84.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.fillMaxSize()
            ) {
                itemsIndexed(
                    items = state.slots,
                    key = { idx, slot ->
                        when (slot) {
                            is ReaderSlot.PdfPageSlot -> "pdf_${slot.originalPageIndex}_${slot.splitHalf ?: -1}_$idx"
                        }
                    },
                    contentType = { _, _ -> "pdf_page" }
                ) { _, slot ->
                    if (slot is ReaderSlot.PdfPageSlot) {
                        ContinuousPdfPageItem(
                            slot = slot,
                            themeMode = state.themeMode,
                            autoCrop = state.autoCrop,
                            viewModel = viewModel,
                            colorFilter = colorFilter
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ContinuousPdfPageItem(
    slot: ReaderSlot.PdfPageSlot,
    themeMode: ReaderThemeMode,
    autoCrop: Boolean,
    viewModel: PdfReaderViewModel,
    colorFilter: androidx.compose.ui.graphics.ColorFilter?
) {
    val bmp by produceState<Bitmap?>(
        initialValue = viewModel.getCachedSlotBitmap(slot),
        key1 = slot.originalPageIndex,
        key2 = slot.splitHalf,
        key3 = autoCrop
    ) {
        value = viewModel.renderSlotBitmap(slot)
    }

    val aspect = remember(bmp) {
        val b = bmp
        if (b != null && !b.isRecycled && b.height > 0) {
            (b.width.toFloat() / b.height.toFloat()).coerceIn(0.45f, 1.8f)
        } else 0.707f
    }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .aspectRatio(aspect)
            .background(
                when (themeMode) {
                    ReaderThemeMode.AMOLED -> Color(0xFF000000)
                    ReaderThemeMode.DARK -> Color(0xFF141C18)
                    else -> ObsidianElevated
                }
            )
    ) {
        val curBmp = bmp
        if (curBmp != null && !curBmp.isRecycled) {
            Image(
                bitmap = curBmp.asImageBitmap(),
                contentDescription = "صفحة ${slot.originalPageIndex + 1}",
                contentScale = ContentScale.FillBounds,
                filterQuality = FilterQuality.High,
                colorFilter = colorFilter,
                modifier = Modifier.fillMaxSize()
            )
        } else {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator(color = EmeraldPrimary, modifier = Modifier.size(28.dp))
            }
        }

        // Subtle Page Number pill in corner
        Surface(
            color = AmoledBlack.copy(alpha = 0.55f),
            shape = RoundedCornerShape(8.dp),
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(8.dp)
        ) {
            Text(
                text = "ص ${slot.originalPageIndex + 1}",
                style = MaterialTheme.typography.labelSmall,
                color = TextSecondary,
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
            )
        }
    }
}
