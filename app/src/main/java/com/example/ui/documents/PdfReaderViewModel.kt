package com.example.ui.documents

import android.graphics.Bitmap
import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.local.BookStateEntity
import com.example.data.local.ReaderThemeMode
import com.example.data.repository.LibraryRepository
import com.example.pdf.EmbeddedTocItem
import com.example.pdf.PdfEngine
import com.example.pdf.PdfErrorReason
import com.example.pdf.PdfOpenResult
import com.example.pdf.PdfRenderQuality
import com.example.pdf.PdfSearchHit
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

sealed class ReaderSlot {
    data class PdfPageSlot(val originalPageIndex: Int, val splitHalf: Int? = null) : ReaderSlot()
}

data class UnifiedTocEntry(
    val title: String,
    val pageIndex: Int,
    val level: Int
)

data class PdfReaderUiState(
    val bookUri: String = "",
    val title: String = "",
    val originalTitle: String = "",
    val folderName: String = "",
    val isLoading: Boolean = true,
    val loadError: String? = null,
    val loadErrorReason: PdfErrorReason? = null,
    val rawTotalPages: Int = 0,
    val slots: List<ReaderSlot> = emptyList(),
    val currentSlotIndex: Int = 0,
    val currentBitmap: Bitmap? = null,
    val currentExtractedText: String = "",
    val themeMode: ReaderThemeMode = ReaderThemeMode.AMOLED,
    val autoCrop: Boolean = true,
    val splitDoublePage: Boolean = false,
    val lockHorizontalScroll: Boolean = false,
    val textReflowMode: Boolean = false,
    val bionicReading: Boolean = false,
    val reflowFontSizeSp: Float = 18f,
    val reflowLineHeight: Float = 1.6f,
    val zoomScale: Float = 1f,
    val isContinuousScroll: Boolean = false,
    val programmaticScrollTrigger: Int = 0,
    val isAutoScrolling: Boolean = false,
    val autoScrollSpeed: Float = 1.0f,
    val showResumeAnchor: Boolean = false,
    val lastParagraphPreview: String = "",
    val estimatedChapterMinutesLeft: Int = 0,
    val floatingPreviewPageIndex: Int? = null,
    val floatingPreviewBitmap: Bitmap? = null,
    val tocEntries: List<UnifiedTocEntry> = emptyList(),
    val searchHits: List<PdfSearchHit> = emptyList(),
    val isSearching: Boolean = false,
    val statusMessage: String? = null,
    // Reading Comfort Suite
    val warmthFilterStrength: Float = 0f,
    val readerDimmerAlpha: Float = 0f,
    val focusAutoHideEnabled: Boolean = true,
    val eyeRestIntervalMinutes: Int = 20,
    val eyeRestDue: Boolean = false,
    val secondsUntilEyeRest: Int = 0,
    // System & Hardware Integration
    val volumeButtonsPageTurnEnabled: Boolean = true,
    val volumeScrollStepFraction: Float = 0.22f,
    val adaptiveAmbientComfortEnabled: Boolean = false,
    val keepScreenOnEnabled: Boolean = true,
    val isOcrInProgress: Boolean = false,
    val isCurrentTextFromOcr: Boolean = false,
    val isPreparingDocumentAction: Boolean = false
)

class PdfReaderViewModel(
    private val bookUriString: String,
    private val bookTitle: String,
    private val folderName: String,
    private val repository: LibraryRepository,
    val pdfEngine: PdfEngine
) : ViewModel() {

    private val bookUri = Uri.parse(bookUriString)
    private var bookOpenStartTimeMs = System.currentTimeMillis()
    private var lastPageTurnTimeMs = System.currentTimeMillis()
    private var pagesTurnedCount = 0
    private var avgSecondsPerPage = 45f
    private var loadSlotJob: Job? = null
    private var prefetchJob: Job? = null
    private var zoomRerenderJob: Job? = null
    private var viewportWidthPx: Int = 0
    private var currentRenderedWidthPx: Int = 0
    private var hasClosedCurrentSession = false

    private val _uiState = MutableStateFlow(
        PdfReaderUiState(
            bookUri = bookUriString,
            title = bookTitle,
            originalTitle = bookTitle,
            folderName = folderName
        )
    )
    val uiState: StateFlow<PdfReaderUiState> = _uiState.asStateFlow()

    private val embeddedTocFlow = MutableStateFlow<List<EmbeddedTocItem>>(emptyList())
    private var eyeRestElapsedSeconds = 0

    init {
        initializeBook()
        observeEmbeddedToc()
        observeHardwarePreferences()
        startEyeRestTimer()
    }

    private fun observeHardwarePreferences() {
        viewModelScope.launch {
            repository.volumeButtonsPageTurnFlow.collect { enabled ->
                _uiState.update { it.copy(volumeButtonsPageTurnEnabled = enabled) }
            }
        }
        viewModelScope.launch {
            repository.volumeScrollStepFractionFlow.collect { fraction ->
                _uiState.update { it.copy(volumeScrollStepFraction = fraction) }
            }
        }
        viewModelScope.launch {
            repository.keepScreenOnFlow.collect { keepOn ->
                _uiState.update { it.copy(keepScreenOnEnabled = keepOn) }
            }
        }
    }

    fun retryOpenBook() {
        initializeBook()
    }

    fun relinkBookFile(pickedUri: Uri) {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, loadError = null, loadErrorReason = null) }
            repository.safScanner.takePersistableReadWritePermission(pickedUri)
            val saved = pdfEngine.saveUriToVault(bookUri, pickedUri)
            if (saved) {
                _uiState.update {
                    it.copy(statusMessage = "تم حفظ نسخة دائمة من المستند واستعادة تقدمك بالكامل")
                }
                initializeBook()
            } else {
                _uiState.update {
                    it.copy(
                        isLoading = false,
                        loadError = "تعذر قراءة الملف المختار. يرجى التأكد أنه ملف PDF صالح.",
                        loadErrorReason = PdfErrorReason.CORRUPTED_OR_ENCRYPTED
                    )
                }
            }
        }
    }

    private fun initializeBook() {
        hasClosedCurrentSession = false
        bookOpenStartTimeMs = System.currentTimeMillis()
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, loadError = null, loadErrorReason = null) }
            val saved = repository.getOrInitBookState(bookUriString, bookTitle, folderName)
            var openResult = pdfEngine.inspectPdf(bookUri)

            // Automatic silent recovery for legacy content:// URIs whose grant expired
            if (openResult is PdfOpenResult.Failure &&
                (openResult.reason == PdfErrorReason.PERMISSION_DENIED ||
                    openResult.reason == PdfErrorReason.FILE_NOT_FOUND)
            ) {
                val candidateTitles = listOf(saved.originalTitle, saved.title, bookTitle)
                    .map { it.trim() }
                    .filter { it.isNotBlank() && !repository.safScanner.isTechnicalDocumentName(it) }
                if (candidateTitles.isNotEmpty()) {
                    val shelves = try {
                        repository.scanDocumentShelves()
                    } catch (_: Exception) {
                        emptyList()
                    }
                    val matched = shelves.asSequence()
                        .flatMap { it.books.asSequence() }
                        .firstOrNull { item ->
                            candidateTitles.any { t -> item.name.equals(t, ignoreCase = true) }
                        }
                    if (matched != null) {
                        val recovered = pdfEngine.saveUriToVault(bookUri, Uri.parse(matched.uriString))
                        if (recovered) {
                            openResult = pdfEngine.inspectPdf(bookUri)
                        }
                    }
                }
            }

            val totalPages = when (val finalRes = openResult) {
                is PdfOpenResult.Success -> finalRes.pageCount
                is PdfOpenResult.Failure -> {
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            loadError = finalRes.reason.messageAr,
                            loadErrorReason = finalRes.reason,
                            rawTotalPages = 0
                        )
                    }
                    return@launch
                }
            }

            avgSecondsPerPage = saved.avgSecondsPerPage.coerceIn(10f, 300f)

            val theme = try {
                ReaderThemeMode.valueOf(saved.themeMode)
            } catch (_: Exception) {
                ReaderThemeMode.AMOLED
            }

            val cleanTitle = saved.title.takeIf { !repository.safScanner.isTechnicalDocumentName(it) }
                ?: bookTitle.takeIf { !repository.safScanner.isTechnicalDocumentName(it) }
                ?: repository.resolveSingleDocumentTitle(bookUri)
            val cleanOrigTitle = saved.originalTitle.takeIf { !repository.safScanner.isTechnicalDocumentName(it) }
                ?: cleanTitle

            val defWarmth = repository.defaultWarmthLevelFlow.first()
            val defDimmer = repository.defaultDimmerLevelFlow.first()
            val defFocusAutoHide = repository.defaultFocusAutoHideFlow.first()
            val defEyeRestMinutes = repository.eyeRestIntervalMinutesFlow.first()
            val defVolumeTurn = repository.volumeButtonsPageTurnFlow.first()
            val defVolumeStep = repository.volumeScrollStepFractionFlow.first()
            val defAdaptiveComfort = repository.adaptiveAmbientComfortFlow.first()
            val defKeepScreenOn = repository.keepScreenOnFlow.first()
            eyeRestElapsedSeconds = 0

            val slots = List(totalPages) { pageIdx -> ReaderSlot.PdfPageSlot(pageIdx, splitHalf = null) }
            val targetSlotIdx = saved.currentPage.coerceIn(0, (slots.size - 1).coerceAtLeast(0))

            _uiState.update {
                it.copy(
                    title = cleanTitle,
                    originalTitle = cleanOrigTitle,
                    rawTotalPages = totalPages,
                    slots = slots,
                    currentSlotIndex = targetSlotIdx,
                    themeMode = theme,
                    autoCrop = saved.autoCrop,
                    splitDoublePage = false,
                    lockHorizontalScroll = saved.lockHorizontalScroll,
                    textReflowMode = saved.textReflowMode,
                    bionicReading = saved.bionicReading,
                    reflowFontSizeSp = saved.reflowFontSizeSp,
                    reflowLineHeight = saved.reflowLineHeightMultiplier,
                    zoomScale = saved.zoomScale.coerceIn(0.85f, 8f),
                    isContinuousScroll = saved.isContinuousScroll,
                    lastParagraphPreview = saved.lastParagraphPreview,
                    showResumeAnchor = saved.currentPage > 0,
                    warmthFilterStrength = defWarmth,
                    readerDimmerAlpha = defDimmer,
                    focusAutoHideEnabled = defFocusAutoHide,
                    eyeRestIntervalMinutes = defEyeRestMinutes,
                    eyeRestDue = false,
                    secondsUntilEyeRest = if (defEyeRestMinutes > 0) defEyeRestMinutes * 60 else 0,
                    volumeButtonsPageTurnEnabled = defVolumeTurn,
                    volumeScrollStepFraction = defVolumeStep,
                    adaptiveAmbientComfortEnabled = defAdaptiveComfort,
                    keepScreenOnEnabled = defKeepScreenOn,
                    isLoading = false
                )
            }

            loadCurrentSlotContent()

            // Extract embedded TOC asynchronously so initial page render is immediate
            launch {
                val embedded = pdfEngine.extractEmbeddedToc(bookUri)
                embeddedTocFlow.value = embedded
            }
        }
    }

    private fun observeEmbeddedToc() {
        viewModelScope.launch {
            embeddedTocFlow.collect { embeddedToc ->
                val tocEntries = embeddedToc
                    .map {
                        UnifiedTocEntry(
                            title = it.title,
                            pageIndex = it.pageIndex,
                            level = it.level
                        )
                    }
                    .sortedBy { it.pageIndex }
                _uiState.update { it.copy(tocEntries = tocEntries) }
                recalculateChapterEstimate()
            }
        }
    }

    private fun baseRenderWidthPx(): Int {
        val state = _uiState.value
        return PdfRenderQuality.computeTargetRenderWidth(
            viewportWidthPx = viewportWidthPx,
            zoomScale = 1f,
            isSplitDouble = state.splitDoublePage
        )
    }

    private fun activeTargetRenderWidthPx(zoomScale: Float = _uiState.value.zoomScale): Int {
        return PdfRenderQuality.computeTargetRenderWidth(
            viewportWidthPx = viewportWidthPx,
            zoomScale = zoomScale,
            isSplitDouble = _uiState.value.splitDoublePage
        )
    }

    fun updateViewportWidthPx(widthPx: Int) {
        if (widthPx <= 0 || kotlin.math.abs(widthPx - viewportWidthPx) < 40) return
        val prevBase = baseRenderWidthPx()
        viewportWidthPx = widthPx
        val newBase = baseRenderWidthPx()
        if (!_uiState.value.isLoading && !_uiState.value.isContinuousScroll && kotlin.math.abs(newBase - prevBase) >= 160) {
            loadCurrentSlotContent()
        }
    }

    private fun loadCurrentSlotContent() {
        val state = _uiState.value
        val slotIndex = state.currentSlotIndex
        val slot = state.slots.getOrNull(slotIndex) as? ReaderSlot.PdfPageSlot ?: return

        loadSlotJob?.cancel()
        zoomRerenderJob?.cancel()

        val targetWidth = activeTargetRenderWidthPx(state.zoomScale)

        // Fast-path: display cached bitmap immediately to eliminate flicker during flips
        val cached = pdfEngine.getCachedPageBitmap(
            uri = bookUri,
            pageIndex = slot.originalPageIndex,
            targetWidthPx = targetWidth,
            autoCrop = state.autoCrop,
            splitDoubleHalf = slot.splitHalf
        ) ?: pdfEngine.getCachedPageBitmap(
            uri = bookUri,
            pageIndex = slot.originalPageIndex,
            targetWidthPx = baseRenderWidthPx(),
            autoCrop = state.autoCrop,
            splitDoubleHalf = slot.splitHalf
        )
        if (cached != null) {
            currentRenderedWidthPx = cached.width
            _uiState.update { it.copy(currentBitmap = cached) }
        }

        loadSlotJob = viewModelScope.launch {
            val bmp = pdfEngine.renderPageBitmap(
                uri = bookUri,
                pageIndex = slot.originalPageIndex,
                targetWidthPx = targetWidth,
                autoCrop = state.autoCrop,
                splitDoubleHalf = slot.splitHalf
            )
            if (bmp != null) {
                currentRenderedWidthPx = targetWidth
            }
            _uiState.update { it.copy(currentBitmap = bmp) }

            // Extract PDFBox text + offline ML Kit OCR fallback ONLY when textReflowMode is enabled
            if (_uiState.value.textReflowMode) {
                _uiState.update { it.copy(isOcrInProgress = true, isCurrentTextFromOcr = false) }
                val res = pdfEngine.extractPageTextWithOcrFallback(bookUri, slot.originalPageIndex)
                val extracted = res.text
                val snippet = extracted.lines().lastOrNull { it.isNotBlank() }?.take(140) ?: ""
                _uiState.update {
                    it.copy(
                        currentExtractedText = extracted,
                        isOcrInProgress = false,
                        isCurrentTextFromOcr = res.usedOcr,
                        lastParagraphPreview = if (snippet.isNotBlank()) snippet else it.lastParagraphPreview
                    )
                }
            } else {
                _uiState.update { it.copy(isOcrInProgress = false) }
            }

            // Prefetch adjacent pages in background at base resolution
            prefetchAdjacentSlots(slotIndex, _uiState.value.autoCrop)
            recalculateChapterEstimate()
            persistBookState()
        }
    }

    private fun prefetchAdjacentSlots(currentSlotIdx: Int, autoCrop: Boolean) {
        prefetchJob?.cancel()
        prefetchJob = viewModelScope.launch {
            val slots = _uiState.value.slots
            val baseWidth = baseRenderWidthPx()
            listOf(currentSlotIdx + 1, currentSlotIdx - 1).forEach { idx ->
                val adj = slots.getOrNull(idx) as? ReaderSlot.PdfPageSlot
                if (adj != null) {
                    pdfEngine.renderPageBitmap(
                        uri = bookUri,
                        pageIndex = adj.originalPageIndex,
                        targetWidthPx = baseWidth,
                        autoCrop = autoCrop,
                        splitDoubleHalf = adj.splitHalf
                    )
                }
            }
        }
    }

    fun getCachedSlotBitmap(slot: ReaderSlot.PdfPageSlot): Bitmap? {
        return pdfEngine.getCachedPageBitmap(
            uri = bookUri,
            pageIndex = slot.originalPageIndex,
            targetWidthPx = baseRenderWidthPx(),
            autoCrop = _uiState.value.autoCrop,
            splitDoubleHalf = slot.splitHalf
        )
    }

    suspend fun renderSlotBitmap(slot: ReaderSlot.PdfPageSlot): Bitmap? {
        return pdfEngine.renderPageBitmap(
            uri = bookUri,
            pageIndex = slot.originalPageIndex,
            targetWidthPx = baseRenderWidthPx(),
            autoCrop = _uiState.value.autoCrop,
            splitDoubleHalf = slot.splitHalf
        )
    }

    private fun recalculateChapterEstimate() {
        val state = _uiState.value
        val curOrigPage = currentOriginalPageIndex()
        val nextChapterPage = state.tocEntries
            .firstOrNull { it.pageIndex > curOrigPage }?.pageIndex
            ?: state.rawTotalPages
        val pagesLeftInChapter = (nextChapterPage - curOrigPage).coerceAtLeast(1)
        val minutesLeft = ((pagesLeftInChapter * avgSecondsPerPage) / 60f).toInt().coerceAtLeast(1)
        _uiState.update { it.copy(estimatedChapterMinutesLeft = minutesLeft) }
    }

    fun currentOriginalPageIndex(): Int {
        val state = _uiState.value
        return (state.slots.getOrNull(state.currentSlotIndex) as? ReaderSlot.PdfPageSlot)?.originalPageIndex ?: 0
    }

    fun goToSlot(index: Int) {
        val state = _uiState.value
        val clamped = index.coerceIn(0, (state.slots.size - 1).coerceAtLeast(0))
        if (clamped != state.currentSlotIndex) {
            val now = System.currentTimeMillis()
            val elapsedSec = ((now - lastPageTurnTimeMs) / 1000f).coerceIn(5f, 300f)
            avgSecondsPerPage = (avgSecondsPerPage * 0.7f) + (elapsedSec * 0.3f)
            lastPageTurnTimeMs = now
            pagesTurnedCount++

            _uiState.update {
                it.copy(
                    currentSlotIndex = clamped,
                    zoomScale = 1f,
                    programmaticScrollTrigger = it.programmaticScrollTrigger + 1
                )
            }
            if (!state.isContinuousScroll) {
                loadCurrentSlotContent()
            } else {
                recalculateChapterEstimate()
                persistBookState()
            }
        }
    }

    fun goToOriginalPage(pageIndex: Int) {
        val idx = _uiState.value.slots.indexOfFirst {
            it is ReaderSlot.PdfPageSlot && it.originalPageIndex == pageIndex
        }
        if (idx >= 0) goToSlot(idx)
    }

    fun nextPage() = goToSlot(_uiState.value.currentSlotIndex + 1)
    fun prevPage() = goToSlot(_uiState.value.currentSlotIndex - 1)

    fun dismissResumeAnchor() {
        _uiState.update { it.copy(showResumeAnchor = false) }
    }

    fun setThemeMode(mode: ReaderThemeMode) {
        _uiState.update { it.copy(themeMode = mode) }
        persistBookState()
    }

    private fun startEyeRestTimer() {
        viewModelScope.launch {
            while (isActive) {
                delay(1000L)
                val cur = _uiState.value
                val intervalMin = cur.eyeRestIntervalMinutes
                if (!cur.isLoading && cur.loadError == null && intervalMin > 0 && !cur.eyeRestDue) {
                    eyeRestElapsedSeconds++
                    val targetSec = intervalMin * 60
                    if (eyeRestElapsedSeconds >= targetSec) {
                        _uiState.update { it.copy(eyeRestDue = true, secondsUntilEyeRest = 0) }
                    } else {
                        _uiState.update { it.copy(secondsUntilEyeRest = targetSec - eyeRestElapsedSeconds) }
                    }
                }
            }
        }
    }

    fun setWarmthFilterStrength(strength: Float) {
        val clamped = strength.coerceIn(0f, 0.65f)
        _uiState.update { it.copy(warmthFilterStrength = clamped) }
        viewModelScope.launch { repository.setDefaultWarmthLevel(clamped) }
    }

    fun setReaderDimmerAlpha(alpha: Float) {
        val clamped = alpha.coerceIn(0f, 0.70f)
        _uiState.update { it.copy(readerDimmerAlpha = clamped) }
        viewModelScope.launch { repository.setDefaultDimmerLevel(clamped) }
    }

    fun toggleFocusAutoHide() {
        val next = !_uiState.value.focusAutoHideEnabled
        _uiState.update { it.copy(focusAutoHideEnabled = next) }
        viewModelScope.launch { repository.setDefaultFocusAutoHide(next) }
    }

    fun setEyeRestIntervalMinutes(minutes: Int) {
        val clamped = minutes.coerceIn(0, 60)
        eyeRestElapsedSeconds = 0
        _uiState.update {
            it.copy(
                eyeRestIntervalMinutes = clamped,
                eyeRestDue = false,
                secondsUntilEyeRest = if (clamped > 0) clamped * 60 else 0
            )
        }
        viewModelScope.launch { repository.setEyeRestIntervalMinutes(clamped) }
    }

    fun dismissEyeRestReminder() {
        eyeRestElapsedSeconds = 0
        _uiState.update {
            it.copy(
                eyeRestDue = false,
                secondsUntilEyeRest = if (it.eyeRestIntervalMinutes > 0) it.eyeRestIntervalMinutes * 60 else 0
            )
        }
    }

    fun toggleVolumeButtonsPageTurn() {
        val next = !_uiState.value.volumeButtonsPageTurnEnabled
        _uiState.update { it.copy(volumeButtonsPageTurnEnabled = next) }
        viewModelScope.launch { repository.setVolumeButtonsPageTurn(next) }
    }

    fun setVolumeScrollStepFraction(fraction: Float) {
        val clamped = fraction.coerceIn(0.08f, 0.85f)
        _uiState.update { it.copy(volumeScrollStepFraction = clamped) }
        viewModelScope.launch { repository.setVolumeScrollStepFraction(clamped) }
    }

    fun toggleAdaptiveAmbientComfort() {
        val next = !_uiState.value.adaptiveAmbientComfortEnabled
        _uiState.update { it.copy(adaptiveAmbientComfortEnabled = next) }
        viewModelScope.launch {
            repository.setAdaptiveAmbientComfort(next)
            if (!next) {
                val manualWarmth = repository.defaultWarmthLevelFlow.first()
                val manualDimmer = repository.defaultDimmerLevelFlow.first()
                _uiState.update {
                    it.copy(
                        warmthFilterStrength = manualWarmth,
                        readerDimmerAlpha = manualDimmer
                    )
                }
            }
        }
    }

    fun toggleKeepScreenOn() {
        val next = !_uiState.value.keepScreenOnEnabled
        _uiState.update { it.copy(keepScreenOnEnabled = next) }
        viewModelScope.launch { repository.setKeepScreenOn(next) }
    }

    fun applyAmbientComfortTargets(warmthStrength: Float, dimmerAlpha: Float) {
        val clampedWarmth = warmthStrength.coerceIn(0f, 0.65f)
        val clampedDimmer = dimmerAlpha.coerceIn(0f, 0.70f)
        _uiState.update { cur ->
            if (!cur.adaptiveAmbientComfortEnabled) cur
            else cur.copy(
                warmthFilterStrength = clampedWarmth,
                readerDimmerAlpha = clampedDimmer
            )
        }
    }

    fun toggleAutoCrop() {
        _uiState.update { it.copy(autoCrop = !it.autoCrop) }
        loadCurrentSlotContent()
    }

    fun toggleHorizontalScrollLock() {
        _uiState.update { it.copy(lockHorizontalScroll = !it.lockHorizontalScroll) }
        persistBookState()
    }

    fun toggleTextReflow() {
        val nextReflow = !_uiState.value.textReflowMode
        _uiState.update { it.copy(textReflowMode = nextReflow) }
        if (nextReflow) {
            loadCurrentSlotContent()
        } else {
            persistBookState()
        }
    }

    fun toggleBionicReading() {
        _uiState.update { it.copy(bionicReading = !it.bionicReading) }
        persistBookState()
    }

    fun adjustReflowFontSize(delta: Float) {
        _uiState.update {
            it.copy(reflowFontSizeSp = (it.reflowFontSizeSp + delta).coerceIn(13f, 32f))
        }
        persistBookState()
    }

    fun adjustReflowLineHeight(delta: Float) {
        _uiState.update {
            it.copy(reflowLineHeight = (it.reflowLineHeight + delta).coerceIn(1.2f, 2.4f))
        }
        persistBookState()
    }

    fun toggleContinuousScroll() {
        val next = !_uiState.value.isContinuousScroll
        _uiState.update { it.copy(isContinuousScroll = next, zoomScale = 1f) }
        if (!next) {
            loadCurrentSlotContent()
        } else {
            persistBookState()
        }
    }

    fun updateCurrentSlotFromScroll(slotIndex: Int) {
        val state = _uiState.value
        val clamped = slotIndex.coerceIn(0, (state.slots.size - 1).coerceAtLeast(0))
        if (clamped != state.currentSlotIndex) {
            pagesTurnedCount++
            _uiState.update { it.copy(currentSlotIndex = clamped) }
            recalculateChapterEstimate()
            persistBookState()
        }
    }

    fun updateZoomScale(scale: Float) {
        val clamped = if (scale.isFinite()) scale.coerceIn(0.85f, 8f) else 1f
        _uiState.update { it.copy(zoomScale = clamped) }

        val state = _uiState.value
        if (state.isContinuousScroll || state.textReflowMode) return
        val slot = state.slots.getOrNull(state.currentSlotIndex) as? ReaderSlot.PdfPageSlot ?: return
        val desiredWidth = activeTargetRenderWidthPx(clamped)
        if (kotlin.math.abs(desiredWidth - currentRenderedWidthPx) < 160) return

        zoomRerenderJob?.cancel()
        zoomRerenderJob = viewModelScope.launch {
            delay(180L)
            val latestState = _uiState.value
            val latestSlot = latestState.slots.getOrNull(latestState.currentSlotIndex) as? ReaderSlot.PdfPageSlot
                ?: return@launch
            if (latestSlot.originalPageIndex != slot.originalPageIndex || latestSlot.splitHalf != slot.splitHalf) {
                return@launch
            }
            val finalWidth = activeTargetRenderWidthPx(latestState.zoomScale)
            val sharpBmp = pdfEngine.renderPageBitmap(
                uri = bookUri,
                pageIndex = latestSlot.originalPageIndex,
                targetWidthPx = finalWidth,
                autoCrop = latestState.autoCrop,
                splitDoubleHalf = latestSlot.splitHalf
            )
            if (sharpBmp != null && _uiState.value.currentSlotIndex == latestState.currentSlotIndex) {
                currentRenderedWidthPx = finalWidth
                _uiState.update { it.copy(currentBitmap = sharpBmp) }
            }
        }
    }

    fun toggleAutoScroll() {
        _uiState.update { it.copy(isAutoScrolling = !it.isAutoScrolling) }
    }

    fun setAutoScrollSpeed(speed: Float) {
        _uiState.update { it.copy(autoScrollSpeed = speed.coerceIn(0.5f, 3.0f)) }
    }

    // Floating Footnote / Reference Preview
    fun openFloatingPreview(pageIndex: Int) {
        val clamped = pageIndex.coerceIn(0, (_uiState.value.rawTotalPages - 1).coerceAtLeast(0))
        viewModelScope.launch {
            val bmp = pdfEngine.renderPageBitmap(
                uri = bookUri,
                pageIndex = clamped,
                targetWidthPx = 900,
                autoCrop = _uiState.value.autoCrop
            )
            _uiState.update {
                it.copy(
                    floatingPreviewPageIndex = clamped,
                    floatingPreviewBitmap = bmp
                )
            }
        }
    }

    fun closeFloatingPreview() {
        _uiState.update { it.copy(floatingPreviewPageIndex = null, floatingPreviewBitmap = null) }
    }

    fun searchInBook(query: String) {
        viewModelScope.launch {
            _uiState.update { it.copy(isSearching = true) }
            val hits = pdfEngine.searchTextInPdf(bookUri, query)
            _uiState.update { it.copy(searchHits = hits, isSearching = false) }
        }
    }

    fun showTransientMessage(message: String) {
        _uiState.update { it.copy(statusMessage = message) }
    }

    suspend fun extractCurrentPageTextWithOcrFallback(): String {
        val state = _uiState.value
        val curPage = currentOriginalPageIndex()
        if (state.textReflowMode && state.currentExtractedText.isNotBlank()) {
            return state.currentExtractedText
        }
        val res = pdfEngine.extractPageTextWithOcrFallback(bookUri, curPage)
        return res.text
    }

    fun runDocumentAction(action: suspend () -> Unit) {
        if (_uiState.value.isPreparingDocumentAction) return
        viewModelScope.launch {
            _uiState.update { it.copy(isPreparingDocumentAction = true) }
            try {
                action()
            } finally {
                _uiState.update { it.copy(isPreparingDocumentAction = false) }
            }
        }
    }

    fun clearStatusMessage() {
        _uiState.update { it.copy(statusMessage = null) }
    }

    private fun buildCurrentBookState(): BookStateEntity {
        val state = _uiState.value
        return BookStateEntity(
            uriString = bookUriString,
            title = state.title.ifBlank { bookTitle },
            originalTitle = state.originalTitle.ifBlank { bookTitle },
            folderName = folderName,
            currentPage = currentOriginalPageIndex(),
            totalPages = state.rawTotalPages,
            zoomScale = state.zoomScale,
            themeMode = state.themeMode.name,
            autoCrop = state.autoCrop,
            splitDoublePage = false,
            lockHorizontalScroll = state.lockHorizontalScroll,
            textReflowMode = state.textReflowMode,
            bionicReading = state.bionicReading,
            reflowFontSizeSp = state.reflowFontSizeSp,
            reflowLineHeightMultiplier = state.reflowLineHeight,
            lastParagraphPreview = state.lastParagraphPreview,
            avgSecondsPerPage = avgSecondsPerPage,
            isContinuousScroll = state.isContinuousScroll,
            inHistory = true
        )
    }

    private fun persistBookState() {
        if (_uiState.value.rawTotalPages <= 0) return
        val snapshot = buildCurrentBookState()
        viewModelScope.launch {
            repository.saveBookState(snapshot)
        }
    }

    fun onCloseBook() {
        pdfEngine.closeSessionAsync(bookUri)
        if (hasClosedCurrentSession || _uiState.value.rawTotalPages <= 0) return
        hasClosedCurrentSession = true
        val minutes = (((System.currentTimeMillis() - bookOpenStartTimeMs) / 60000L).toInt()).coerceAtLeast(1)
        val snapshot = buildCurrentBookState()
        repository.persistCloseSessionInBackground(
            bookState = snapshot,
            minutesDelta = minutes,
            pagesDelta = pagesTurnedCount.coerceAtLeast(1)
        )
    }

    override fun onCleared() {
        super.onCleared()
        pdfEngine.closeSessionAsync(bookUri)
    }

    class Factory(
        private val bookUri: String,
        private val bookTitle: String,
        private val folderName: String,
        private val repository: LibraryRepository,
        private val pdfEngine: PdfEngine
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return PdfReaderViewModel(bookUri, bookTitle, folderName, repository, pdfEngine) as T
        }
    }
}
