package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.TypeConverter
import androidx.room.TypeConverters
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

class Converters {
    @TypeConverter
    fun fromFolderKind(value: FolderKind): String = value.name

    @TypeConverter
    fun toFolderKind(value: String): FolderKind = try {
        FolderKind.valueOf(value)
    } catch (_: Exception) {
        FolderKind.DOCUMENTS
    }
}

@Database(
    entities = [
        LinkedFolderEntity::class,
        BookStateEntity::class,
        HighlightEntity::class,
        StickyNoteEntity::class,
        ManualTocEntity::class,
        InkStrokeEntity::class,
        InsertedPageEntity::class,
        ReadingSessionEntity::class
    ],
    version = 4,
    exportSchema = false
)
@TypeConverters(Converters::class)
abstract class AppDatabase : RoomDatabase() {
    abstract fun appDao(): AppDao

    companion object {
        val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    "ALTER TABLE book_states ADD COLUMN isContinuousScroll INTEGER NOT NULL DEFAULT 0"
                )
            }
        }

        val MIGRATION_2_3 = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE book_states ADD COLUMN originalTitle TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE book_states ADD COLUMN inHistory INTEGER NOT NULL DEFAULT 1")
                db.execSQL("UPDATE book_states SET originalTitle = title WHERE originalTitle = ''")
            }
        }

        val MIGRATION_3_4 = object : Migration(3, 4) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("DROP TABLE IF EXISTS `audio_progress`")
                db.execSQL("DROP TABLE IF EXISTS `audio_bookmarks`")
                db.execSQL("DROP TABLE IF EXISTS `audio_track_meta`")
                db.execSQL("DROP TABLE IF EXISTS `custom_playlists`")
                db.execSQL("DROP TABLE IF EXISTS `custom_playlist_tracks`")
                db.execSQL("DELETE FROM `linked_folders` WHERE `kind` = 'AUDIO'")
            }
        }

        @Volatile
        private var INSTANCE: AppDatabase? = null

        fun getInstance(context: Context): AppDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "almaktaba_offline.db"
                )
                    .addMigrations(MIGRATION_1_2, MIGRATION_2_3, MIGRATION_3_4)
                    .build()
                    .also { INSTANCE = it }
            }
        }
    }
}
