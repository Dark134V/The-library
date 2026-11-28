package com.example

import com.example.data.local.AppDesignStyle
import com.example.data.local.AppLanguage
import com.example.data.local.AppThemeMode
import com.example.data.local.InkShapeType
import com.example.data.repository.formatReadingDuration
import com.example.pdf.NormPoint
import com.example.pdf.SmartShapeSnap
import com.example.system.AmbientLightComfortCalculator
import com.example.system.ReaderDocumentActions
import com.example.system.VolumeKeyScrollPhysics
import com.example.ui.documents.PdfReaderUiState
import com.example.ui.theme.ActiveAppTheme
import com.example.ui.theme.EmeraldPrimary
import com.example.ui.theme.appStrings
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

class AlMaktabaCoreTests {

    @Test
    fun smartShapeSnap_detectsCircle() {
        val pts = (0..24).map { i ->
            val a = (i / 24.0) * 2.0 * PI
            NormPoint((0.5 + 0.2 * cos(a)).toFloat(), (0.5 + 0.2 * sin(a)).toFloat())
        }
        val res = SmartShapeSnap.processStroke(pts, horizontalLockMode = false)
        assertEquals(InkShapeType.CIRCLE, res.shapeType)
    }

    @Test
    fun smartShapeSnap_detectsRectangle() {
        val pts = listOf(
            NormPoint(0.2f, 0.2f),
            NormPoint(0.5f, 0.2f),
            NormPoint(0.8f, 0.2f),
            NormPoint(0.8f, 0.5f),
            NormPoint(0.8f, 0.8f),
            NormPoint(0.5f, 0.8f),
            NormPoint(0.2f, 0.8f),
            NormPoint(0.2f, 0.5f),
            NormPoint(0.2f, 0.21f),
            NormPoint(0.2f, 0.2f)
        )
        val res = SmartShapeSnap.processStroke(pts, horizontalLockMode = false)
        assertEquals(InkShapeType.RECTANGLE, res.shapeType)
        assertEquals(5, res.points.size)
    }

    @Test
    fun smartShapeSnap_locksHorizontalHighlighter() {
        val pts = listOf(
            NormPoint(0.1f, 0.40f),
            NormPoint(0.5f, 0.44f),
            NormPoint(0.9f, 0.36f)
        )
        val res = SmartShapeSnap.processStroke(pts, horizontalLockMode = true)
        assertEquals(InkShapeType.HORIZONTAL_HIGHLIGHTER, res.shapeType)
        assertEquals(res.points[0].y, res.points[1].y, 0.0001f)
    }

    @Test
    fun smartShapeSnap_detectsStraightLine() {
        val pts = listOf(
            NormPoint(0.1f, 0.5f),
            NormPoint(0.3f, 0.5f),
            NormPoint(0.5f, 0.5f),
            NormPoint(0.7f, 0.5f),
            NormPoint(0.9f, 0.5f)
        )
        val res = SmartShapeSnap.processStroke(pts, horizontalLockMode = false)
        assertEquals(InkShapeType.LINE, res.shapeType)
        assertEquals(2, res.points.size)
    }

    @Test
    fun smartShapeSnap_detectsArrowWithBarb() {
        val pts = listOf(
            NormPoint(0.1f, 0.5f),
            NormPoint(0.4f, 0.5f),
            NormPoint(0.7f, 0.5f),
            NormPoint(0.82f, 0.48f),
            NormPoint(0.72f, 0.54f),
            NormPoint(0.84f, 0.5f)
        )
        val res = SmartShapeSnap.processStroke(pts, horizontalLockMode = false)
        assertEquals(InkShapeType.ARROW, res.shapeType)
        assertEquals(5, res.points.size)
    }

    @Test
    fun dualDesignStylesAndBilingualStrings_workDeterministically() {
        ActiveAppTheme.currentMode = AppThemeMode.AMOLED
        ActiveAppTheme.currentDesignStyle = AppDesignStyle.WARM_EDITORIAL
        val warmPrimary = EmeraldPrimary
        ActiveAppTheme.currentDesignStyle = AppDesignStyle.MIDNIGHT_GLASS
        val glassPrimary = EmeraldPrimary
        assertTrue("Style 1 & Style 2 must have distinct accents", warmPrimary != glassPrimary)
        ActiveAppTheme.currentDesignStyle = AppDesignStyle.WARM_EDITORIAL

        val arStrings = appStrings(AppLanguage.ARABIC)
        val enStrings = appStrings(AppLanguage.ENGLISH)
        assertEquals("المكتبة", arStrings.tabLibrary)
        assertEquals("Library", enStrings.tabLibrary)
        assertEquals("Settings", enStrings.tabSettings)
        assertEquals("Eye Comfort & Focus", enStrings.eyeComfortTitle)
        assertEquals("راحة العينين والتركيز", arStrings.eyeComfortTitle)

        assertEquals("0m", formatReadingDuration(0, AppLanguage.ENGLISH))
        assertEquals("0 د", formatReadingDuration(0, AppLanguage.ARABIC))
        assertEquals("2h 15m", formatReadingDuration(135, AppLanguage.ENGLISH))
        assertEquals("2 س 15 د", formatReadingDuration(135, AppLanguage.ARABIC))
    }

    @Test
    fun pdfReaderUiState_eyeComfortDefaultsAreCalmAndSafe() {
        val state = PdfReaderUiState()
        assertFalse(state.eyeRestDue)
        assertTrue(state.focusAutoHideEnabled)
        assertEquals(0f, state.warmthFilterStrength, 0.001f)
        assertEquals(0f, state.readerDimmerAlpha, 0.001f)
        assertEquals(20, state.eyeRestIntervalMinutes)
        assertTrue(state.volumeButtonsPageTurnEnabled)
        assertEquals(0.22f, state.volumeScrollStepFraction, 0.001f)
        assertFalse(state.adaptiveAmbientComfortEnabled)
        assertTrue(state.keepScreenOnEnabled)
        assertFalse(state.isOcrInProgress)
        assertFalse(state.isCurrentTextFromOcr)
    }

    @Test
    fun ambientLightComfortCalculator_mapsLuxRangesAndSmooths() {
        val darkTarget = AmbientLightComfortCalculator.computeTargetsForLux(5f)
        val brightTarget = AmbientLightComfortCalculator.computeTargetsForLux(600f)
        assertTrue(darkTarget.warmthStrength > brightTarget.warmthStrength)
        assertTrue(darkTarget.dimmerAlpha > brightTarget.dimmerAlpha)
        assertEquals(0f, brightTarget.dimmerAlpha, 0.001f)

        val first = AmbientLightComfortCalculator.smoothLux(null, 100f)
        assertEquals(100f, first, 0.001f)
        val second = AmbientLightComfortCalculator.smoothLux(first, 200f)
        assertEquals(125f, second, 0.001f)
    }

    @Test
    fun readerDocumentActions_sanitizesExportFileNamesCleanly() {
        assertEquals(
            "مقدمة_ابن_خلدون_p3.png",
            ReaderDocumentActions.sanitizeExportFileName("مقدمة / ابن خلدون", "p3", "png")
        )
        assertEquals(
            "Clean_Code.pdf",
            ReaderDocumentActions.sanitizeExportFileName("Clean:Code?!", "", "pdf")
        )
        assertEquals(
            "almaktaba_doc_p1.png",
            ReaderDocumentActions.sanitizeExportFileName("   ///   ", "p1", ".png")
        )
    }

    @Test
    fun volumeKeyScrollPhysics_scalesContinuousSpeedAndSinglePageCadence() {
        val gentleSpeed = VolumeKeyScrollPhysics.computeContinuousHoldSpeedPxPerSec(2000f, 0.10f)
        val strongSpeed = VolumeKeyScrollPhysics.computeContinuousHoldSpeedPxPerSec(2000f, 0.75f)
        assertTrue(strongSpeed > gentleSpeed * 3f)

        val gentleCadence = VolumeKeyScrollPhysics.computeSinglePageHoldCadenceMs(0.08f)
        val strongCadence = VolumeKeyScrollPhysics.computeSinglePageHoldCadenceMs(0.85f)
        assertEquals(560L, gentleCadence)
        assertEquals(280L, strongCadence)
        assertTrue(gentleCadence > strongCadence)
    }
}
