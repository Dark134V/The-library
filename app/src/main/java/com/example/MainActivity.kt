package com.example

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.view.KeyEvent
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.core.content.IntentCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.system.BookShortcutsManager
import com.example.system.LocalVolumeKeyDispatcher
import com.example.system.VolumeKeyDispatcher
import com.example.ui.navigation.AlMaktabaRoot
import com.example.ui.theme.ActiveAppTheme
import com.example.ui.theme.AlMaktabaTheme
import kotlinx.coroutines.flow.MutableStateFlow

data class ExternalPdfRequest(
    val uri: Uri,
    val titleHint: String? = null,
    val folderHint: String? = null,
    val isFromShortcut: Boolean = false,
    val nonce: Long = System.nanoTime()
)

class MainActivity : ComponentActivity() {
    private val externalPdfRequestFlow = MutableStateFlow<ExternalPdfRequest?>(null)
    private val volumeKeyDispatcher = VolumeKeyDispatcher()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        handleIncomingIntent(intent)
        val appContainer = (application as AlMaktabaApp).container
        setContent {
            val themeMode by appContainer.repository.appThemeModeFlow.collectAsStateWithLifecycle(
                initialValue = ActiveAppTheme.currentMode
            )
            val designStyle by appContainer.repository.appDesignStyleFlow.collectAsStateWithLifecycle(
                initialValue = ActiveAppTheme.currentDesignStyle
            )
            val language by appContainer.repository.appLanguageFlow.collectAsStateWithLifecycle(
                initialValue = ActiveAppTheme.currentLanguage
            )
            val externalPdfRequest by externalPdfRequestFlow.collectAsStateWithLifecycle()

            LaunchedEffect(themeMode) {
                ActiveAppTheme.currentMode = themeMode
            }
            LaunchedEffect(designStyle) {
                ActiveAppTheme.currentDesignStyle = designStyle
            }
            LaunchedEffect(language) {
                ActiveAppTheme.currentLanguage = language
            }
            AlMaktabaTheme(
                themeMode = themeMode,
                designStyle = designStyle
            ) {
                CompositionLocalProvider(LocalVolumeKeyDispatcher provides volumeKeyDispatcher) {
                    AlMaktabaRoot(
                        container = appContainer,
                        externalPdfRequest = externalPdfRequest,
                        onExternalPdfConsumed = { externalPdfRequestFlow.value = null }
                    )
                }
            }
        }
    }

    override fun dispatchKeyEvent(event: KeyEvent): Boolean {
        if (volumeKeyDispatcher.isVolumeKeyCode(event.keyCode) && volumeKeyDispatcher.dispatch(event)) {
            return true
        }
        return super.dispatchKeyEvent(event)
    }

    override fun onKeyDown(keyCode: Int, event: KeyEvent): Boolean {
        if (volumeKeyDispatcher.isVolumeKeyCode(keyCode) && volumeKeyDispatcher.dispatch(event)) {
            return true
        }
        return super.onKeyDown(keyCode, event)
    }

    override fun onKeyUp(keyCode: Int, event: KeyEvent): Boolean {
        if (volumeKeyDispatcher.isVolumeKeyCode(keyCode) && volumeKeyDispatcher.dispatch(event)) {
            return true
        }
        return super.onKeyUp(keyCode, event)
    }

    override fun onWindowFocusChanged(hasFocus: Boolean) {
        super.onWindowFocusChanged(hasFocus)
        if (!hasFocus) {
            volumeKeyDispatcher.notifyWindowFocusLost()
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handleIncomingIntent(intent)
    }

    private fun handleIncomingIntent(intent: Intent?) {
        if (intent?.action == BookShortcutsManager.ACTION_OPEN_BOOK_SHORTCUT) {
            val uriStr = intent.getStringExtra(BookShortcutsManager.EXTRA_BOOK_URI)
            if (!uriStr.isNullOrBlank()) {
                externalPdfRequestFlow.value = ExternalPdfRequest(
                    uri = Uri.parse(uriStr),
                    titleHint = intent.getStringExtra(BookShortcutsManager.EXTRA_BOOK_TITLE),
                    folderHint = intent.getStringExtra(BookShortcutsManager.EXTRA_BOOK_FOLDER),
                    isFromShortcut = true
                )
                return
            }
        }
        val uri = parseExternalPdfUri(intent) ?: return
        externalPdfRequestFlow.value = ExternalPdfRequest(uri = uri)
    }

    companion object {
        fun parseExternalPdfUri(intent: Intent?): Uri? {
            if (intent == null) return null
            return when (intent.action) {
                Intent.ACTION_VIEW -> intent.data ?: intent.clipData?.getItemAt(0)?.uri
                Intent.ACTION_SEND -> {
                    val extraUri = IntentCompat.getParcelableExtra(intent, Intent.EXTRA_STREAM, Uri::class.java)
                    extraUri ?: intent.clipData?.getItemAt(0)?.uri
                }
                else -> null
            }
        }
    }
}
