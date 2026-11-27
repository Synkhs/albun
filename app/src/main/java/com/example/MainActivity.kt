package com.example

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.fragment.app.FragmentActivity
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.example.data.local.SettingsDataStore
import com.example.data.repository.AlbumRepository
import com.example.domain.model.AppSettings
import com.example.editor.PhotoEditorScreen
import com.example.share.ShareManager
import com.example.ui.albumcreate.AlbumEditorScreen
import com.example.ui.bookshelf.BookshelfScreen
import com.example.ui.bookviewer.BookViewerScreen
import com.example.ui.navigation.AlbumEditorRoute
import com.example.ui.navigation.BookViewerRoute
import com.example.ui.navigation.BookshelfRoute
import com.example.ui.navigation.PhotoEditorRoute
import com.example.ui.navigation.SettingsRoute
import com.example.ui.onboarding.AnimatedEditorialSplash
import com.example.ui.onboarding.OnboardingScreen
import com.example.ui.settings.SettingsScreen
import com.example.ui.theme.AlbumLibroTheme
import dagger.hilt.android.AndroidEntryPoint
import javax.inject.Inject
import kotlinx.coroutines.launch

@AndroidEntryPoint
class MainActivity : FragmentActivity() {

  companion object {
    const val EXTRA_WIDGET_ALBUM_ID = "extra_widget_album_id"
  }

  @Inject lateinit var settingsDataStore: SettingsDataStore
  @Inject lateinit var shareManager: ShareManager
  @Inject lateinit var albumRepository: AlbumRepository

  private var incomingFileUri by mutableStateOf<Uri?>(null)
  private var incomingDriveFileId by mutableStateOf<String?>(null)
  private var incomingWidgetAlbumId by mutableStateOf<String?>(null)

  override fun onCreate(savedInstanceState: Bundle?) {
    super.onCreate(savedInstanceState)
    enableEdgeToEdge()
    processIncomingIntent(intent)

    setContent {
      val settingsOrNull by
        settingsDataStore.settingsFlow.collectAsStateWithLifecycle(initialValue = null)
      val settings = settingsOrNull ?: AppSettings()
      val scope = rememberCoroutineScope()

      var showSplash by remember {
        mutableStateOf(
          incomingFileUri == null && incomingDriveFileId == null && incomingWidgetAlbumId == null
        )
      }

      AlbumLibroTheme(themeMode = settings.themeMode) {
        when {
          showSplash -> {
            AnimatedEditorialSplash(
              onSplashFinished = { showSplash = false }
            )
          }

          settingsOrNull == null -> {
            Box(modifier = Modifier.fillMaxSize())
          }

          !settings.hasCompletedOnboarding &&
            incomingFileUri == null &&
            incomingDriveFileId == null &&
            incomingWidgetAlbumId == null -> {
            OnboardingScreen(
              onFinishOnboarding = {
                scope.launch { settingsDataStore.setCompletedOnboarding(true) }
              }
            )
          }

          else -> {
            val navController = rememberNavController()
            val pendingWidgetId = incomingWidgetAlbumId
            LaunchedEffect(pendingWidgetId) {
              if (!pendingWidgetId.isNullOrBlank()) {
                val targetAlbum = albumRepository.getAlbumOnce(pendingWidgetId)
                incomingWidgetAlbumId = null
                if (targetAlbum != null && !targetAlbum.isLocked) {
                  navController.navigate(BookViewerRoute(pendingWidgetId)) {
                    launchSingleTop = true
                  }
                }
              }
            }

            AnimatedContent(targetState = Unit, label = "mainNav") { _ ->
              NavHost(
                navController = navController,
                startDestination = BookshelfRoute,
                enterTransition = { fadeIn() },
                exitTransition = { fadeOut() },
              ) {
                composable<BookshelfRoute> {
                  BookshelfScreen(
                    incomingFileUri = incomingFileUri,
                    incomingDriveFileId = incomingDriveFileId,
                    onConsumedIncomingIntent = {
                      incomingFileUri = null
                      incomingDriveFileId = null
                    },
                    onOpenAlbum = { albumId -> navController.navigate(BookViewerRoute(albumId)) },
                    onCreateAlbum = { navController.navigate(AlbumEditorRoute(albumId = null)) },
                    onEditAlbumCover = { albumId -> navController.navigate(AlbumEditorRoute(albumId = albumId)) },
                    onOpenSettings = { navController.navigate(SettingsRoute) },
                  )
                }

                composable<AlbumEditorRoute> {
                  AlbumEditorScreen(
                    onNavigateBack = { navController.popBackStack() },
                    onAlbumSaved = { savedId ->
                      navController.popBackStack()
                      navController.navigate(BookViewerRoute(savedId)) {
                        launchSingleTop = true
                      }
                    },
                  )
                }

                composable<BookViewerRoute>(
                  enterTransition = { fadeIn() + scaleIn(initialScale = 0.92f) },
                  exitTransition = { fadeOut() + scaleOut(targetScale = 0.94f) },
                  popExitTransition = { fadeOut() + scaleOut(targetScale = 0.90f) },
                ) {
                  BookViewerScreen(
                    onNavigateBack = { navController.popBackStack() },
                    onOpenPhotoEditor = { albumId, pageId, elementId ->
                      navController.navigate(PhotoEditorRoute(albumId, pageId, elementId))
                    },
                    onOpenAlbumCoverEditor = { albumId ->
                      navController.navigate(AlbumEditorRoute(albumId = albumId))
                    },
                  )
                }

                composable<PhotoEditorRoute> {
                  PhotoEditorScreen(onNavigateBack = { navController.popBackStack() })
                }

                composable<SettingsRoute> {
                  SettingsScreen(onNavigateBack = { navController.popBackStack() })
                }
              }
            }
          }
        }
      }
    }
  }

  override fun onNewIntent(intent: Intent) {
    super.onNewIntent(intent)
    setIntent(intent)
    processIncomingIntent(intent)
  }

  private fun processIncomingIntent(intent: Intent?) {
    val widgetId = intent?.getStringExtra(EXTRA_WIDGET_ALBUM_ID)
    if (!widgetId.isNullOrBlank()) {
      incomingWidgetAlbumId = widgetId
    }
    if (intent?.action != Intent.ACTION_VIEW) return
    val uri = intent.data ?: return
    val driveId = shareManager.extractDriveFileIdFromUri(uri)
    if (driveId != null) {
      incomingDriveFileId = driveId
    } else {
      incomingFileUri = uri
    }
  }
}
