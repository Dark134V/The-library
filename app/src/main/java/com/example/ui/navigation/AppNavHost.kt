package com.example.ui.navigation

import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.toRoute
import com.example.AppContainer
import com.example.ExternalPdfRequest
import com.example.data.local.AppDesignStyle
import com.example.data.local.AppLanguage
import com.example.system.LocalPdfEngine
import com.example.ui.documents.DocumentsShelfScreen
import com.example.ui.documents.LibraryViewModel
import com.example.ui.documents.PdfReaderScreen
import com.example.ui.documents.PdfReaderViewModel
import com.example.ui.settings.SettingsScreen
import com.example.ui.theme.ActiveAppTheme
import com.example.ui.theme.AmoledBlack
import com.example.ui.theme.CanvasGradientBottom
import com.example.ui.theme.EmeraldPrimary
import com.example.ui.theme.ObsidianOutline
import com.example.ui.theme.ObsidianSurface
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.appStrings
import kotlinx.serialization.Serializable

@Serializable
object DocumentsRoute

@Serializable
object SettingsRoute

@Serializable
data class PdfReaderRoute(
    val uriString: String,
    val title: String,
    val folderName: String
)

@Composable
fun AlMaktabaRoot(
    container: AppContainer,
    externalPdfRequest: ExternalPdfRequest? = null,
    onExternalPdfConsumed: () -> Unit = {}
) {
    val navController = rememberNavController()
    val libraryViewModel: LibraryViewModel = viewModel(
        factory = LibraryViewModel.Factory(container.repository)
    )
    var isOpeningExternalPdf by remember { mutableStateOf(false) }

    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentDest = backStackEntry?.destination
    val isReaderScreen = currentDest?.hasRoute<PdfReaderRoute>() == true

    val language = ActiveAppTheme.currentLanguage
    val designStyle = ActiveAppTheme.currentDesignStyle
    val strings = appStrings(language)
    val layoutDirection = if (language == AppLanguage.ENGLISH) LayoutDirection.Ltr else LayoutDirection.Rtl

    LaunchedEffect(externalPdfRequest?.nonce) {
        val req = externalPdfRequest ?: return@LaunchedEffect
        isOpeningExternalPdf = true
        try {
            if (req.isFromShortcut) {
                navController.navigate(
                    PdfReaderRoute(
                        uriString = req.uri.toString(),
                        title = req.titleHint?.ifBlank { null }
                            ?: container.repository.resolveSingleDocumentTitle(req.uri),
                        folderName = req.folderHint?.ifBlank { null }
                            ?: strings.openedDocumentsShelf
                    )
                ) {
                    popUpTo(DocumentsRoute) {
                        inclusive = false
                    }
                    launchSingleTop = true
                }
            } else {
                val (durableUri, resolvedTitle) = container.repository.prepareAndRegisterSinglePdf(req.uri)
                libraryViewModel.refreshShelves()
                navController.navigate(
                    PdfReaderRoute(
                        uriString = durableUri,
                        title = resolvedTitle,
                        folderName = strings.openedDocumentsShelf
                    )
                ) {
                    popUpTo(DocumentsRoute) {
                        inclusive = false
                    }
                    launchSingleTop = true
                }
            }
        } catch (_: Exception) {
        } finally {
            isOpeningExternalPdf = false
            onExternalPdfConsumed()
        }
    }

    val canvasBrush = remember(AmoledBlack, CanvasGradientBottom) {
        Brush.verticalGradient(
            colors = listOf(AmoledBlack, CanvasGradientBottom)
        )
    }

    CompositionLocalProvider(
        LocalLayoutDirection provides layoutDirection,
        LocalPdfEngine provides container.pdfEngine
    ) {
        val isHeroBannerTop = !isReaderScreen &&
            designStyle == AppDesignStyle.WARM_EDITORIAL &&
            currentDest?.hasRoute<DocumentsRoute>() == true

        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(canvasBrush)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .then(
                        if (isReaderScreen || isHeroBannerTop) Modifier
                        else Modifier.windowInsetsPadding(WindowInsets.statusBars)
                    )
            ) {
                NavHost(
                    navController = navController,
                    startDestination = DocumentsRoute,
                    enterTransition = { fadeIn(animationSpec = tween(180)) },
                    exitTransition = { fadeOut(animationSpec = tween(140)) },
                    popEnterTransition = { fadeIn(animationSpec = tween(180)) },
                    popExitTransition = { fadeOut(animationSpec = tween(140)) }
                ) {
                    composable<DocumentsRoute> {
                        DocumentsShelfScreen(
                            viewModel = libraryViewModel,
                            onOpenPdf = { uri, title, folder ->
                                navController.navigate(
                                    PdfReaderRoute(
                                        uriString = uri,
                                        title = title,
                                        folderName = folder
                                    )
                                ) {
                                    launchSingleTop = true
                                }
                            },
                            onOpenSettings = {
                                navController.navigate(SettingsRoute) {
                                    launchSingleTop = true
                                }
                            }
                        )
                    }

                    composable<SettingsRoute> {
                        SettingsScreen(
                            repository = container.repository,
                            libraryViewModel = libraryViewModel,
                            onNavigateBack = {
                                navController.popBackStack()
                            }
                        )
                    }

                    composable<PdfReaderRoute> { entry ->
                        val args = entry.toRoute<PdfReaderRoute>()
                        val readerVm: PdfReaderViewModel = viewModel(
                            key = args.uriString,
                            factory = PdfReaderViewModel.Factory(
                                bookUri = args.uriString,
                                bookTitle = args.title,
                                folderName = args.folderName,
                                repository = container.repository,
                                pdfEngine = container.pdfEngine
                            )
                        )
                        PdfReaderScreen(
                            viewModel = readerVm,
                            onNavigateBack = {
                                navController.popBackStack()
                            }
                        )
                    }
                }
            }

            if (isOpeningExternalPdf) {
                Surface(
                    color = ObsidianSurface.copy(alpha = 0.96f),
                    shape = RoundedCornerShape(20.dp),
                    border = BorderStroke(1.dp, ObsidianOutline),
                    shadowElevation = 8.dp,
                    modifier = Modifier
                        .align(Alignment.Center)
                        .padding(24.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 20.dp, vertical = 16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        CircularProgressIndicator(
                            color = EmeraldPrimary,
                            strokeWidth = 2.5.dp,
                            modifier = Modifier.size(22.dp)
                        )
                        Text(
                            text = strings.openingExternalPdfMsg,
                            style = MaterialTheme.typography.bodyMedium,
                            color = TextPrimary
                        )
                    }
                }
            }
        }
    }
}
