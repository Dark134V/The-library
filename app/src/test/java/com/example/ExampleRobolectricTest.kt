package com.example

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Color
import android.net.Uri
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.unit.dp
import androidx.core.content.FileProvider
import androidx.test.core.app.ApplicationProvider
import com.example.data.backup.BackupJsonManager
import com.example.data.backup.FullBackupPayload
import com.example.data.local.AppDesignStyle
import com.example.data.local.AppLanguage
import com.example.data.local.AppThemeMode
import com.example.data.local.BookStateEntity
import com.example.data.local.HighlightCategory
import com.example.data.local.HighlightEntity
import com.example.data.local.ManualTocEntity
import com.example.data.local.ReaderThemeMode
import com.example.data.local.StickyNoteEntity
import com.example.data.repository.LibraryRepository
import com.example.data.repository.formatReadingDuration
import com.example.data.saf.SafFolderScanner
import com.example.pdf.PdfEngine
import com.example.pdf.PdfOpenResult
import com.example.pdf.PdfRenderQuality
import com.example.system.BookShortcutsManager
import com.example.system.ReaderDocumentActions
import com.example.system.VolumeKeyDispatcher
import java.io.File
import com.example.ui.documents.PdfReaderUiState
import com.example.ui.documents.ReaderZoomMath
import com.example.ui.theme.ActiveAppTheme
import com.example.ui.theme.AdaptiveLayoutTier
import com.example.ui.theme.AdaptiveWindowSpec
import com.example.ui.theme.AmoledBlack
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ExampleRobolectricTest {

    @Test
    fun `read app_name string from context`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val appName = context.getString(R.string.app_name)
        assertEquals("المكتبة", appName)
    }

    @Test
    fun `backup manager exports structured markdown notes`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val mgr = BackupJsonManager(context)
        val md = mgr.buildBookNotesMarkdown(
            bookTitle = "مقدمة ابن خلدون",
            chapters = listOf(ManualTocEntity(bookUri = "u", pageIndex = 0, title = "الفصل الأول")),
            highlights = listOf(
                HighlightEntity(
                    bookUri = "u",
                    pageIndex = 2,
                    quoteText = "العمران البشري",
                    category = HighlightCategory.MAIN_IDEA.name
                )
            ),
            stickyNotes = listOf(
                StickyNoteEntity(
                    bookUri = "u",
                    pageIndex = 2,
                    xFraction = 0.5f,
                    yFraction = 0.5f,
                    markdownContent = "ملاحظة مهمة"
                )
            )
        )
        assertTrue(md.contains("# مقدمة ابن خلدون"))
        assertTrue(md.contains("## الفصل الأول"))
        assertTrue(md.contains("فكرة رئيسية"))
        assertTrue(md.contains("العمران البشري"))
        assertTrue(md.contains("ملاحظة مهمة"))
    }

    @Test
    fun `bionic reading adds bold spans`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val pdfEngine = PdfEngine(context)
        val annotated = pdfEngine.buildBionicAnnotatedString("Hello world")
        assertTrue(annotated.spanStyles.isNotEmpty())
        assertEquals("Hello world", annotated.text)
    }

    @Test
    fun `backup manager round trips FullBackupPayload and PdfEngine reports missing file error`() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val mgr = BackupJsonManager(context)
        val payload = FullBackupPayload(
            exportedAtIso = "2026-11-17T12:00:00",
            books = listOf(
                BookStateEntity(
                    uriString = "content://test/book.pdf",
                    title = "تاريخ الطبري",
                    currentPage = 12,
                    totalPages = 300
                )
            ),
            highlights = emptyList(),
            stickyNotes = emptyList(),
            manualToc = emptyList(),
            inkStrokes = emptyList(),
            insertedPages = emptyList(),
            readingSessions = emptyList()
        )
        val localFile = mgr.writeSilentBackup(payload, null)
        assertTrue(localFile.exists())
        val restored = mgr.readBackupPayload(null)
        assertNotNull(restored)
        assertEquals("تاريخ الطبري", restored?.books?.firstOrNull()?.title)
        assertEquals(12, restored?.books?.firstOrNull()?.currentPage)

        val pdfEngine = PdfEngine(context)
        assertNotNull(pdfEngine.buildThemeColorFilter(ReaderThemeMode.AMOLED))
        val openResult = pdfEngine.inspectPdf(Uri.parse("file:///non_existent_book.pdf"))
        assertTrue(openResult is PdfOpenResult.Failure)

        val scanner = SafFolderScanner(context)
        assertEquals("مقدمة_الكتاب", scanner.resolveSingleDocumentTitle(Uri.parse("content://docs/مقدمة_الكتاب.PDF")))
    }

    @Test
    fun `reader free zoom supports up to 8x and dynamic pan bounds`() {
        val zoomed = ReaderZoomMath.applyTransform(
            currentScale = 2f,
            currentPan = Offset.Zero,
            zoomChange = 3f,
            panChange = Offset(500f, -600f),
            centroid = Offset(500f, 1000f),
            canvasW = 1000f,
            canvasH = 2000f,
            lockHorizontal = false
        )
        assertEquals(6f, zoomed.scale, 0.01f)
        val (maxX, maxY) = ReaderZoomMath.computeDynamicPanBounds(6f, 1000f, 2000f)
        assertTrue(maxX > 2000f)
        assertTrue(maxY > 4000f)

        val capped = ReaderZoomMath.applyTransform(
            currentScale = 6f,
            currentPan = Offset.Zero,
            zoomChange = 2f,
            panChange = Offset.Zero,
            centroid = Offset(500f, 1000f),
            canvasW = 1000f,
            canvasH = 2000f,
            lockHorizontal = false
        )
        assertEquals(ReaderZoomMath.MAX_ZOOM, capped.scale, 0.01f)
    }

    @Test
    fun `reader zoom math sanitizes unspecified centroids and nan pans at high zoom`() {
        val resUnspecified = ReaderZoomMath.applyTransform(
            currentScale = 4.5f,
            currentPan = Offset(120f, -240f),
            zoomChange = 1.2f,
            panChange = Offset.Unspecified,
            centroid = Offset.Unspecified,
            canvasW = 1080f,
            canvasH = 1920f,
            lockHorizontal = false
        )
        assertTrue(resUnspecified.scale.isFinite())
        assertTrue(resUnspecified.pan.x.isFinite())
        assertTrue(resUnspecified.pan.y.isFinite())

        val resNanInput = ReaderZoomMath.applyTransform(
            currentScale = Float.NaN,
            currentPan = Offset(Float.NaN, Float.POSITIVE_INFINITY),
            zoomChange = Float.NaN,
            panChange = Offset(10f, 10f),
            centroid = Offset(540f, 960f),
            canvasW = 1080f,
            canvasH = 1920f,
            lockHorizontal = true
        )
        assertTrue(resNanInput.scale.isFinite())
        assertTrue(resNanInput.pan.x.isFinite())
        assertTrue(resNanInput.pan.y.isFinite())
        assertEquals(0f, resNanInput.pan.x, 0.001f)

        val tappedIn = ReaderZoomMath.doubleTapZoom(
            currentScale = 1f,
            tapOffset = Offset(700f, 1200f),
            canvasW = 1080f,
            canvasH = 1920f,
            lockHorizontal = false
        )
        assertEquals(2.5f, tappedIn.scale, 0.01f)
        assertTrue(tappedIn.pan.x.isFinite() && tappedIn.pan.y.isFinite())

        val tappedReset = ReaderZoomMath.doubleTapZoom(
            currentScale = tappedIn.scale,
            tapOffset = Offset(700f, 1200f),
            canvasW = 1080f,
            canvasH = 1920f,
            lockHorizontal = false
        )
        assertEquals(1f, tappedReset.scale, 0.01f)
        assertEquals(Offset.Zero, tappedReset.pan)
    }

    @Test
    fun `adaptive window spec maps phone, portrait tablet, and landscape tablet tiers`() {
        val phone = AdaptiveWindowSpec.fromDimensions(400.dp, 860.dp)
        assertEquals(AdaptiveLayoutTier.COMPACT, phone.tier)
        assertFalse(phone.useNavigationRail)
        assertFalse(phone.isTwoPane)
        assertFalse(phone.isWideSupportingPane)
        assertEquals(1, phone.bookGridColumns)

        val tabletPortrait = AdaptiveWindowSpec.fromDimensions(760.dp, 1024.dp)
        assertEquals(AdaptiveLayoutTier.MEDIUM, tabletPortrait.tier)
        assertTrue(tabletPortrait.useNavigationRail)
        assertTrue(tabletPortrait.isTwoPane)
        assertFalse(tabletPortrait.isWideSupportingPane)
        assertEquals(2, tabletPortrait.bookGridColumns)

        val tabletLandscape = AdaptiveWindowSpec.fromDimensions(1100.dp, 760.dp)
        assertEquals(AdaptiveLayoutTier.EXPANDED, tabletLandscape.tier)
        assertTrue(tabletLandscape.useNavigationRail)
        assertTrue(tabletLandscape.isTwoPane)
        assertTrue(tabletLandscape.isWideSupportingPane)
        assertEquals(3, tabletLandscape.bookGridColumns)
    }

    @Test
    fun `pdf render quality sharpens base viewport width and supersamples on high zoom`() {
        assertEquals(PdfRenderQuality.DEFAULT_BASE_WIDTH_PX, PdfRenderQuality.computeBaseRenderWidth(0))
        assertEquals(PdfRenderQuality.MIN_BASE_WIDTH_PX, PdfRenderQuality.computeBaseRenderWidth(720))
        assertEquals(1890, PdfRenderQuality.computeBaseRenderWidth(1080))
        assertEquals(PdfRenderQuality.MAX_BASE_WIDTH_PX, PdfRenderQuality.computeBaseRenderWidth(1600))

        val normalZoomWidth = PdfRenderQuality.computeTargetRenderWidth(
            viewportWidthPx = 1080,
            zoomScale = 1.2f,
            isSplitDouble = false
        )
        assertEquals(1890, normalZoomWidth)

        val highZoomWidth = PdfRenderQuality.computeTargetRenderWidth(
            viewportWidthPx = 1080,
            zoomScale = 2.4f,
            isSplitDouble = false
        )
        assertTrue(highZoomWidth > 1890)
        assertTrue(highZoomWidth <= PdfRenderQuality.MAX_ZOOM_RENDER_WIDTH_PX)

        val splitMaxWidth = PdfRenderQuality.computeTargetRenderWidth(
            viewportWidthPx = 1400,
            zoomScale = 4.0f,
            isSplitDouble = true
        )
        assertEquals(PdfRenderQuality.MAX_ZOOM_RENDER_WIDTH_PX, splitMaxWidth)
    }

    @Test
    fun `pdf engine row-based auto-crop detects content bounds without full frame allocation`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val pdfEngine = PdfEngine(context)

        val blank = Bitmap.createBitmap(100, 100, Bitmap.Config.ARGB_8888).apply {
            eraseColor(Color.WHITE)
        }
        assertEquals(null, pdfEngine.detectNonWhiteBoundsFast(blank))
        blank.recycle()

        val page = Bitmap.createBitmap(100, 100, Bitmap.Config.ARGB_8888).apply {
            eraseColor(Color.WHITE)
            for (y in 20..70) {
                for (x in 15..85) {
                    setPixel(x, y, Color.BLACK)
                }
            }
        }
        val bounds = pdfEngine.detectNonWhiteBoundsFast(page)
        assertNotNull(bounds)
        assertTrue((bounds?.left ?: 999) <= 16)
        assertTrue((bounds?.top ?: 999) <= 21)
        assertTrue((bounds?.right ?: 0) >= 84)
        assertTrue((bounds?.bottom ?: 0) >= 69)
        page.recycle()

        val defaultState = PdfReaderUiState()
        assertFalse(defaultState.textReflowMode)
        assertFalse(defaultState.isContinuousScroll)
        assertFalse(defaultState.isAutoScrolling)
        assertFalse(defaultState.splitDoublePage)

        val scanner = SafFolderScanner(context)
        assertTrue(scanner.isTechnicalDocumentName("document:1000019283"))
        assertTrue(scanner.isTechnicalDocumentName("msf:10000543"))
        assertTrue(scanner.isTechnicalDocumentName("100009876"))
        assertFalse(scanner.isTechnicalDocumentName("مقدمة ابن خلدون"))
        assertFalse(scanner.isTechnicalDocumentName("Clean Architecture"))

        assertEquals(ReaderThemeMode.ORIGINAL, AppThemeMode.LIGHT.toReaderThemeMode())
        assertEquals(ReaderThemeMode.DARK, AppThemeMode.DARK.toReaderThemeMode())
        assertEquals(ReaderThemeMode.AMOLED, AppThemeMode.AMOLED.toReaderThemeMode())
        assertNotNull(pdfEngine.buildThemeColorFilter(ReaderThemeMode.DARK))

        ActiveAppTheme.currentDesignStyle = AppDesignStyle.WARM_EDITORIAL
        ActiveAppTheme.currentMode = AppThemeMode.LIGHT
        assertEquals(androidx.compose.ui.graphics.Color(0xFFF6EFE2), AmoledBlack)
        ActiveAppTheme.currentMode = AppThemeMode.DARK
        assertEquals(androidx.compose.ui.graphics.Color(0xFF101722), AmoledBlack)
        ActiveAppTheme.currentMode = AppThemeMode.AMOLED
        assertEquals(androidx.compose.ui.graphics.Color(0xFF000000), AmoledBlack)
    }

    @Test
    fun `external pdf intent parser handles view, send, clipData, and ignores unrelated actions`() {
        val whatsappUri = Uri.parse("content://com.whatsapp.provider.media/item/reciprocity.pdf")
        val viewIntent = Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(whatsappUri, "application/pdf")
        }
        assertEquals(whatsappUri, MainActivity.parseExternalPdfUri(viewIntent))

        val sharedUri = Uri.parse("content://com.android.providers.downloads.documents/document/42")
        val sendIntent = Intent(Intent.ACTION_SEND).apply {
            type = "application/pdf"
            putExtra(Intent.EXTRA_STREAM, sharedUri)
        }
        assertEquals(sharedUri, MainActivity.parseExternalPdfUri(sendIntent))

        val clipUri = Uri.parse("file:///storage/emulated/0/Download/book.pdf")
        val clipIntent = Intent(Intent.ACTION_VIEW).apply {
            clipData = ClipData.newRawUri("pdf", clipUri)
        }
        assertEquals(clipUri, MainActivity.parseExternalPdfUri(clipIntent))

        assertNull(MainActivity.parseExternalPdfUri(null))
        assertNull(MainActivity.parseExternalPdfUri(Intent(Intent.ACTION_MAIN)))
    }

    @Test
    fun `reading duration formatter and repository comfort defaults persist reliably`() = runBlocking {
        assertEquals("0 د", formatReadingDuration(0, AppLanguage.ARABIC))
        assertEquals("45 د", formatReadingDuration(45, AppLanguage.ARABIC))
        assertEquals("2 س 15 د", formatReadingDuration(135, AppLanguage.ARABIC))
        assertEquals("2h 15m", formatReadingDuration(135, AppLanguage.ENGLISH))

        val context = ApplicationProvider.getApplicationContext<Context>()
        val container = (context.applicationContext as AlMaktabaApp).container
        val repo: LibraryRepository = container.repository

        // Fresh defaults: warmth and dimmer 0f, adaptive ambient comfort disabled, volume step 0.22f
        assertEquals(0f, repo.defaultWarmthLevelFlow.first(), 0.001f)
        assertEquals(0f, repo.defaultDimmerLevelFlow.first(), 0.001f)
        assertFalse(repo.adaptiveAmbientComfortFlow.first())
        assertEquals(0.22f, repo.volumeScrollStepFractionFlow.first(), 0.001f)

        repo.setDefaultWarmthLevel(0.35f)
        repo.setDefaultDimmerLevel(0.25f)
        repo.setDefaultFocusAutoHide(false)
        repo.setEyeRestIntervalMinutes(30)
        repo.setVolumeScrollStepFraction(0.45f)

        assertEquals(0.35f, repo.defaultWarmthLevelFlow.first(), 0.001f)
        assertEquals(0.25f, repo.defaultDimmerLevelFlow.first(), 0.001f)
        assertEquals(false, repo.defaultFocusAutoHideFlow.first())
        assertEquals(30, repo.eyeRestIntervalMinutesFlow.first())
        assertEquals(0.45f, repo.volumeScrollStepFractionFlow.first(), 0.001f)

        // Clamping lower & upper bounds for volume scroll step
        repo.setVolumeScrollStepFraction(0.01f)
        assertEquals(0.08f, repo.volumeScrollStepFractionFlow.first(), 0.001f)
        repo.setVolumeScrollStepFraction(1.50f)
        assertEquals(0.85f, repo.volumeScrollStepFractionFlow.first(), 0.001f)

        val pdfEngine = PdfEngine(context)
        val uri1 = Uri.parse("content://com.android.providers.downloads.documents/document/12345")
        val uri2 = Uri.parse("content://com.android.providers.downloads.documents/document/99999")
        val vault1a = pdfEngine.getVaultFileForUri(uri1)
        val vault1b = pdfEngine.getVaultFileForUri(uri1)
        val vault2 = pdfEngine.getVaultFileForUri(uri2)
        assertEquals(vault1a.absolutePath, vault1b.absolutePath)
        assertTrue(vault1a.absolutePath != vault2.absolutePath)
        assertFalse(pdfEngine.hasVaultCopy(uri1))

        repo.setVolumeButtonsPageTurn(false)
        repo.setAdaptiveAmbientComfort(true)
        repo.setKeepScreenOn(false)
        assertFalse(repo.volumeButtonsPageTurnFlow.first())
        assertTrue(repo.adaptiveAmbientComfortFlow.first())
        assertFalse(repo.keepScreenOnFlow.first())

        val coverFile1 = pdfEngine.getCoverFileForUri(uri1.toString())
        val coverFile2 = pdfEngine.getCoverFileForUri(uri2.toString())
        assertTrue(coverFile1.absolutePath.contains("book_covers"))
        assertTrue(coverFile1.absolutePath != coverFile2.absolutePath)

        val shortcutId1 = BookShortcutsManager.buildShortcutId(uri1.toString())
        val shortcutId2 = BookShortcutsManager.buildShortcutId(uri2.toString())
        assertTrue(shortcutId1.startsWith("book_"))
        assertTrue(shortcutId1 != shortcutId2)
        BookShortcutsManager.syncRecentBookShortcuts(
            context = context,
            recentBooks = listOf(
                BookStateEntity(
                    uriString = uri1.toString(),
                    title = "Book One",
                    folderName = "Shelf",
                    inHistory = true
                )
            ),
            pdfEngine = pdfEngine
        )

        val dispatcher = VolumeKeyDispatcher()
        val volDown = android.view.KeyEvent(
            1000L,
            1005L,
            android.view.KeyEvent.ACTION_DOWN,
            android.view.KeyEvent.KEYCODE_VOLUME_DOWN,
            0
        )
        assertFalse(dispatcher.dispatch(volDown))
        assertTrue(dispatcher.isVolumeKeyCode(android.view.KeyEvent.KEYCODE_VOLUME_DOWN))
        assertTrue(dispatcher.isVolumeKeyCode(android.view.KeyEvent.KEYCODE_VOLUME_UP))
        assertFalse(dispatcher.isVolumeKeyCode(android.view.KeyEvent.KEYCODE_BACK))

        val oldOwner = Any()
        val newOwner = Any()
        var oldCalls = 0
        var newCalls = 0
        var focusLostCalls = 0

        dispatcher.register(oldOwner, handler = { oldCalls++; true })
        dispatcher.register(
            ownerToken = newOwner,
            handler = { newCalls++; true },
            onFocusLost = { focusLostCalls++ }
        )
        // Old exiting screen calling unregister MUST NOT clear the active new screen's handler
        dispatcher.unregister(oldOwner)

        // Dispatching the exact same KeyEvent twice (e.g. dispatchKeyEvent + onKeyDown) must deduplicate
        assertTrue(dispatcher.dispatch(volDown))
        assertTrue(dispatcher.dispatch(volDown))
        assertEquals(0, oldCalls)
        assertEquals(1, newCalls)

        dispatcher.notifyWindowFocusLost()
        assertEquals(1, focusLostCalls)

        dispatcher.unregister(newOwner)
        val volUp = android.view.KeyEvent(
            2000L,
            2005L,
            android.view.KeyEvent.ACTION_DOWN,
            android.view.KeyEvent.KEYCODE_VOLUME_UP,
            0
        )
        assertFalse(dispatcher.dispatch(volUp))

        // Single-page volume key behavior: page turn at 100%, gentle vertical pan when zoomed
        assertEquals(
            ReaderZoomMath.VolumeKeyVerticalAction.TurnNextPage,
            ReaderZoomMath.computeSinglePageVolumeAction(
                isVolumeDown = true,
                currentZoom = 1f,
                currentPan = Offset.Zero,
                canvasW = 1000f,
                canvasH = 2000f,
                stepFraction = 0.20f
            )
        )
        val panRes = ReaderZoomMath.computeSinglePageVolumeAction(
            isVolumeDown = true,
            currentZoom = 2.5f,
            currentPan = Offset(50f, 0f),
            canvasW = 1000f,
            canvasH = 2000f,
            stepFraction = 0.20f
        ) as ReaderZoomMath.VolumeKeyVerticalAction.PanTo
        assertEquals(50f, panRes.nextPan.x, 0.01f)
        assertEquals(-400f, panRes.nextPan.y, 0.01f)

        val (_, maxY) = ReaderZoomMath.computeDynamicPanBounds(2.5f, 1000f, 2000f)
        assertEquals(
            ReaderZoomMath.VolumeKeyVerticalAction.TurnNextPage,
            ReaderZoomMath.computeSinglePageVolumeAction(
                isVolumeDown = true,
                currentZoom = 2.5f,
                currentPan = Offset(0f, -maxY),
                canvasW = 1000f,
                canvasH = 2000f,
                stepFraction = 0.20f
            )
        )

        // Copy text to system clipboard + prepare PDF file in share cache with FileProvider URI
        ReaderDocumentActions.copyTextToClipboard(context, "Page 1", "نص للاختبار من الكتاب")
        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
        assertEquals("نص للاختبار من الكتاب", clipboard.primaryClip?.getItemAt(0)?.text?.toString())

        val samplePdf = File(context.cacheDir, "sample_share_test.pdf").apply {
            writeText("%PDF-1.4\n%sample\n")
        }
        val prepared = ReaderDocumentActions.preparePdfShareFile(
            context = context,
            pdfEngine = pdfEngine,
            bookUri = Uri.fromFile(samplePdf),
            title = "كتاب التجربة"
        )
        assertNotNull(prepared)
        assertTrue(prepared!!.exists())
        val contentUri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            prepared
        )
        assertTrue(contentUri.toString().contains("fileprovider"))
    }
}
