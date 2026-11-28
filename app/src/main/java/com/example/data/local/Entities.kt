package com.example.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey
import kotlinx.serialization.Serializable

enum class FolderKind {
    DOCUMENTS
}

enum class AppDesignStyle(
    val labelAr: String,
    val labelEn: String,
    val subtitleAr: String,
    val subtitleEn: String
) {
    WARM_EDITORIAL(
        labelAr = "المكتبة الدافئة",
        labelEn = "Warm Editorial",
        subtitleAr = "أغلفة كتب ثنائية الأعمدة، ترويسة ورقية دافئة، وتجربة قراءة هادئة مريحة للعين",
        subtitleEn = "2-column sculptural book covers, warm copper & navy banner, calm distraction-free reading"
    ),
    MIDNIGHT_GLASS(
        labelAr = "الليلي الزجاجي",
        labelEn = "Midnight Glass",
        subtitleAr = "بطاقات زجاجية شفافة بحواف مضيئة ورفوف أفقية لبيئة قراءة ليلية صافية",
        subtitleEn = "Frosted glass cards with luminous borders, horizontal shelves & calm night reading"
    );

    fun label(lang: AppLanguage): String = if (lang == AppLanguage.ENGLISH) labelEn else labelAr
    fun subtitle(lang: AppLanguage): String = if (lang == AppLanguage.ENGLISH) subtitleEn else subtitleAr
}

enum class AppLanguage(
    val nativeLabel: String,
    val subtitleAr: String,
    val subtitleEn: String
) {
    ARABIC("العربية", "واجهة عربية كاملة من اليمين لليسار", "Full Arabic RTL interface"),
    ENGLISH("English", "واجهة إنجليزية كاملة من اليسار لليمين", "Full English LTR interface")
}

enum class AppThemeMode(
    val labelAr: String,
    val labelEn: String,
    val subtitleAr: String,
    val subtitleEn: String
) {
    LIGHT(
        labelAr = "فاتح",
        labelEn = "Light",
        subtitleAr = "خلفية نهارية مريحة للقراءة في الإضاءة العالية",
        subtitleEn = "Bright paper-clean canvas for daytime reading"
    ),
    DARK(
        labelAr = "داكن",
        labelEn = "Dark",
        subtitleAr = "درجة داكنة عميقة ومريحة للعين في الإضاءة المنخفضة",
        subtitleEn = "Deep rich dark surfaces comfortable in low light"
    ),
    AMOLED(
        labelAr = "AMOLED",
        labelEn = "AMOLED",
        subtitleAr = "أسود نقي لتوفير الطاقة وراحة العين القصوى في الظلام",
        subtitleEn = "Pure true black for OLED contrast & night comfort"
    );

    fun label(lang: AppLanguage): String = if (lang == AppLanguage.ENGLISH) labelEn else labelAr
    fun subtitle(lang: AppLanguage): String = if (lang == AppLanguage.ENGLISH) subtitleEn else subtitleAr

    fun toReaderThemeMode(): ReaderThemeMode = when (this) {
        LIGHT -> ReaderThemeMode.ORIGINAL
        DARK -> ReaderThemeMode.DARK
        AMOLED -> ReaderThemeMode.AMOLED
    }
}

enum class ReaderThemeMode {
    AMOLED,
    DARK,
    SEPIA,
    ORIGINAL
}

enum class HighlightCategory(
    val labelAr: String,
    val labelEn: String,
    val colorHex: Long
) {
    MAIN_IDEA("فكرة رئيسية", "Main Idea", 0xFFFACC15),
    ACTION_STEP("خطوة عملية", "Action Step", 0xFF34D399),
    TERM_DEF("مصطلح أو تعريف", "Term / Definition", 0xFF38BDF8),
    REVIEW("للمراجعة", "Review", 0xFFF87171);

    fun label(lang: AppLanguage): String = if (lang == AppLanguage.ENGLISH) labelEn else labelAr
}

enum class InkShapeType {
    FREEHAND,
    LINE,
    CIRCLE,
    ARROW,
    RECTANGLE,
    HORIZONTAL_HIGHLIGHTER
}

enum class InsertedPageStyle {
    BLANK,
    LINED
}

@Entity(tableName = "linked_folders")
data class LinkedFolderEntity(
    @PrimaryKey val uriString: String,
    val displayName: String,
    val kind: FolderKind,
    val addedAt: Long = System.currentTimeMillis()
)

@Serializable
@Entity(tableName = "book_states")
data class BookStateEntity(
    @PrimaryKey val uriString: String,
    val title: String,
    val folderName: String = "",
    val currentPage: Int = 0,
    val totalPages: Int = 0,
    val scrollOffsetFraction: Float = 0f,
    val zoomScale: Float = 1f,
    val themeMode: String = ReaderThemeMode.AMOLED.name,
    val autoCrop: Boolean = true,
    val splitDoublePage: Boolean = false,
    val lockHorizontalScroll: Boolean = false,
    val textReflowMode: Boolean = false,
    val bionicReading: Boolean = false,
    val reflowFontSizeSp: Float = 18f,
    val reflowLineHeightMultiplier: Float = 1.6f,
    val lastParagraphPreview: String = "",
    val avgSecondsPerPage: Float = 45f,
    val pageOrderJson: String = "",
    val deletedPagesJson: String = "",
    val isContinuousScroll: Boolean = false,
    val originalTitle: String = "",
    val inHistory: Boolean = true,
    val lastOpenedAt: Long = System.currentTimeMillis()
)

@Serializable
@Entity(tableName = "highlights")
data class HighlightEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val bookUri: String,
    val pageIndex: Int,
    val quoteText: String,
    val category: String,
    val rectLeft: Float = 0.08f,
    val rectTop: Float = 0.2f,
    val rectRight: Float = 0.92f,
    val rectBottom: Float = 0.28f,
    val chapterTitle: String = "",
    val createdAt: Long = System.currentTimeMillis()
)

@Serializable
@Entity(tableName = "sticky_notes")
data class StickyNoteEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val bookUri: String,
    val pageIndex: Int,
    val xFraction: Float,
    val yFraction: Float,
    val markdownContent: String,
    val isFreeTextBox: Boolean = false,
    val isCollapsed: Boolean = true,
    val chapterTitle: String = "",
    val createdAt: Long = System.currentTimeMillis()
)

@Serializable
@Entity(tableName = "manual_toc")
data class ManualTocEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val bookUri: String,
    val pageIndex: Int,
    val title: String,
    val level: Int = 0,
    val createdAt: Long = System.currentTimeMillis()
)

@Serializable
@Entity(tableName = "ink_strokes")
data class InkStrokeEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val bookUri: String,
    val pageIndex: Int,
    val shapeType: String,
    val colorArgb: Long,
    val strokeWidth: Float = 5f,
    val pointsJson: String,
    val createdAt: Long = System.currentTimeMillis()
)

@Serializable
@Entity(tableName = "inserted_pages")
data class InsertedPageEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val bookUri: String,
    val afterOriginalPageIndex: Int,
    val style: String,
    val notesText: String = "",
    val createdAt: Long = System.currentTimeMillis()
)

@Serializable
@Entity(tableName = "reading_sessions")
data class ReadingSessionEntity(
    @PrimaryKey val dateIso: String,
    val minutesRead: Int = 0,
    val pagesTurned: Int = 0
)
