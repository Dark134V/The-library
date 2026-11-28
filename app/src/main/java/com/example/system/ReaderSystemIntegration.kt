package com.example.system

import android.view.KeyEvent
import androidx.compose.runtime.staticCompositionLocalOf
import com.example.pdf.PdfEngine

data class ComfortTarget(
    val warmthStrength: Float,
    val dimmerAlpha: Float
)

object AmbientLightComfortCalculator {
    fun smoothLux(previousLux: Float?, rawLux: Float): Float {
        val safeRaw = if (rawLux.isFinite() && rawLux >= 0f) rawLux else 0f
        return if (previousLux == null || !previousLux.isFinite()) {
            safeRaw
        } else {
            (0.25f * safeRaw) + (0.75f * previousLux)
        }
    }

    fun computeTargetsForLux(lux: Float): ComfortTarget {
        val safeLux = if (lux.isFinite() && lux >= 0f) lux else 120f
        return when {
            safeLux < 12f -> ComfortTarget(warmthStrength = 0.34f, dimmerAlpha = 0.26f)
            safeLux < 80f -> ComfortTarget(warmthStrength = 0.20f, dimmerAlpha = 0.10f)
            safeLux < 350f -> ComfortTarget(warmthStrength = 0.10f, dimmerAlpha = 0f)
            else -> ComfortTarget(warmthStrength = 0.02f, dimmerAlpha = 0f)
        }
    }
}

object VolumeKeyScrollPhysics {
    const val HOLD_ACTIVATION_DELAY_MS = 240L
    const val FRAME_STEP_MS = 16L

    fun computeContinuousHoldSpeedPxPerSec(viewportHeightPx: Float, stepFraction: Float): Float {
        val safeHeight = if (viewportHeightPx.isFinite() && viewportHeightPx > 0f) {
            viewportHeightPx.coerceAtLeast(300f)
        } else {
            1200f
        }
        val safeStep = (if (stepFraction.isFinite()) stepFraction else 0.22f).coerceIn(0.08f, 0.85f)
        // Scales smoothly from gentle continuous reading (~24% viewport/sec) to brisk (~220% viewport/sec)
        return safeHeight * (safeStep * 2.6f).coerceIn(0.24f, 2.25f)
    }

    fun computeSinglePageHoldCadenceMs(stepFraction: Float): Long {
        val safeStep = (if (stepFraction.isFinite()) stepFraction else 0.22f).coerceIn(0.08f, 0.85f)
        val normalized = ((safeStep - 0.08f) / (0.85f - 0.08f)).coerceIn(0f, 1f)
        // Faster cadence for stronger slider setting, gentle readable cadence for lower setting
        return (560L - (normalized * 280L).toLong()).coerceIn(280L, 560L)
    }
}

class VolumeKeyDispatcher {
    private val lock = Any()
    private var activeOwner: Any? = null
    private var activeHandler: ((KeyEvent) -> Boolean)? = null
    private var activeFocusLostCallback: (() -> Unit)? = null

    private var lastEventRef: KeyEvent? = null
    private var lastEventDownTime: Long = -1L
    private var lastEventTime: Long = -1L
    private var lastEventAction: Int = -1
    private var lastEventKeyCode: Int = -1
    private var lastEventRepeatCount: Int = -1
    private var lastEventConsumed: Boolean = false

    private val defaultLegacyOwner = Any()

    private fun clearDeduplicationStateLocked() {
        lastEventRef = null
        lastEventDownTime = -1L
        lastEventTime = -1L
        lastEventAction = -1
        lastEventKeyCode = -1
        lastEventRepeatCount = -1
        lastEventConsumed = false
    }

    var handler: ((KeyEvent) -> Boolean)?
        get() = synchronized(lock) { activeHandler }
        set(value) {
            if (value != null) {
                register(defaultLegacyOwner, value)
            } else {
                unregister(defaultLegacyOwner)
            }
        }

    fun register(
        ownerToken: Any,
        handler: (KeyEvent) -> Boolean,
        onFocusLost: (() -> Unit)? = null
    ) {
        synchronized(lock) {
            activeOwner = ownerToken
            activeHandler = handler
            activeFocusLostCallback = onFocusLost
            clearDeduplicationStateLocked()
        }
    }

    fun unregister(ownerToken: Any) {
        synchronized(lock) {
            if (activeOwner === ownerToken) {
                activeOwner = null
                activeHandler = null
                activeFocusLostCallback = null
                clearDeduplicationStateLocked()
            }
        }
    }

    fun notifyWindowFocusLost() {
        val callback = synchronized(lock) { activeFocusLostCallback }
        callback?.invoke()
    }

    fun isVolumeKeyCode(keyCode: Int): Boolean {
        return keyCode == KeyEvent.KEYCODE_VOLUME_DOWN || keyCode == KeyEvent.KEYCODE_VOLUME_UP
    }

    fun dispatch(event: KeyEvent): Boolean {
        val currentHandler: ((KeyEvent) -> Boolean)
        synchronized(lock) {
            currentHandler = activeHandler ?: return false
            val isDuplicate = if (event.eventTime > 0L || event.downTime > 0L) {
                event.downTime == lastEventDownTime &&
                    event.eventTime == lastEventTime &&
                    event.action == lastEventAction &&
                    event.keyCode == lastEventKeyCode &&
                    event.repeatCount == lastEventRepeatCount
            } else {
                event === lastEventRef
            }
            if (isDuplicate) {
                return lastEventConsumed
            }
        }

        val consumed = currentHandler.invoke(event)
        synchronized(lock) {
            lastEventRef = event
            lastEventDownTime = event.downTime
            lastEventTime = event.eventTime
            lastEventAction = event.action
            lastEventKeyCode = event.keyCode
            lastEventRepeatCount = event.repeatCount
            lastEventConsumed = consumed
        }
        return consumed
    }
}

val LocalVolumeKeyDispatcher = staticCompositionLocalOf<VolumeKeyDispatcher?> { null }
val LocalPdfEngine = staticCompositionLocalOf<PdfEngine?> { null }
