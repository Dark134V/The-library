package com.example

import android.app.Application
import com.example.data.backup.BackupJsonManager
import com.example.data.local.AppDatabase
import com.example.data.repository.LibraryRepository
import com.example.data.saf.SafFolderScanner
import com.example.pdf.PdfEngine
import com.tom_roush.pdfbox.android.PDFBoxResourceLoader

class AppContainer(app: Application) {
    val database: AppDatabase by lazy { AppDatabase.getInstance(app) }
    val safScanner: SafFolderScanner by lazy { SafFolderScanner(app) }
    val backupManager: BackupJsonManager by lazy { BackupJsonManager(app) }
    val pdfEngine: PdfEngine by lazy { PdfEngine(app) }
    val repository: LibraryRepository by lazy {
        LibraryRepository(
            context = app,
            dao = database.appDao(),
            safScanner = safScanner,
            backupManager = backupManager,
            pdfEngine = pdfEngine
        )
    }
}

class AlMaktabaApp : Application() {
    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        PDFBoxResourceLoader.init(applicationContext)
        container = AppContainer(this)
    }
}
