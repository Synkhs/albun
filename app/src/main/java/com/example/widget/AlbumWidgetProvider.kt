package com.example.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.widget.RemoteViews
import com.example.MainActivity
import com.example.R
import com.example.data.local.MediaStorageManager
import com.example.data.repository.AlbumRepository
import com.example.domain.model.ElementType
import dagger.hilt.EntryPoint
import dagger.hilt.InstallIn
import dagger.hilt.android.EntryPointAccessors
import dagger.hilt.components.SingletonComponent
import java.io.File
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

class AlbumWidgetProvider : AppWidgetProvider() {

  @EntryPoint
  @InstallIn(SingletonComponent::class)
  interface WidgetEntryPoint {
    fun albumRepository(): AlbumRepository
    fun mediaStorageManager(): MediaStorageManager
  }

  override fun onUpdate(
    context: Context,
    appWidgetManager: AppWidgetManager,
    appWidgetIds: IntArray,
  ) {
    val pendingResult = goAsync()
    val appContext = context.applicationContext
    CoroutineScope(Dispatchers.IO).launch {
      try {
        val entryPoint =
          EntryPointAccessors.fromApplication(appContext, WidgetEntryPoint::class.java)
        val albums = entryPoint.albumRepository().observeAllAlbums().first().filter { !it.isLocked }
        val storage = entryPoint.mediaStorageManager()

        appWidgetIds.forEach { widgetId ->
          val views = RemoteViews(appContext.packageName, R.layout.widget_album_libro)
          val candidateAlbums =
            albums.filter { album ->
              album.pages.any { page -> page.elements.any { it.type == ElementType.PHOTO } } ||
                album.coverDecor.coverPhotoName != null
            }.ifEmpty { albums }

          val picked = if (candidateAlbums.isNotEmpty()) candidateAlbums.random() else null
          if (picked != null) {
            views.setTextViewText(R.id.widget_album_title, picked.title)
            val subtitle =
              picked.subtitle.ifBlank { "${picked.pages.size} página(s)" }
            views.setTextViewText(R.id.widget_album_subtitle, subtitle)

            val photoEl =
              picked.pages.flatMap { it.elements }.firstOrNull { it.type == ElementType.PHOTO }
            val imageFile =
              photoEl?.let { storage.getBestDisplayFile(picked.id, it.originalImageName, it.editedImageName) }
                ?: picked.coverDecor.coverPhotoName?.let { storage.getOriginalFile(picked.id, it) }

            val thumb = imageFile?.let { decodeScaledBitmap(it, 420) }
            if (thumb != null) {
              views.setImageViewBitmap(R.id.widget_cover_image, thumb)
            } else {
              views.setImageViewResource(R.id.widget_cover_image, R.drawable.img_empty_shelf_book_1795773911153)
            }

            val launchIntent =
              Intent(appContext, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
                putExtra(MainActivity.EXTRA_WIDGET_ALBUM_ID, picked.id)
              }
            val pi =
              PendingIntent.getActivity(
                appContext,
                widgetId,
                launchIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
              )
            views.setOnClickPendingIntent(R.id.widget_root, pi)
          } else {
            views.setTextViewText(R.id.widget_album_title, "Álbum Libro")
            views.setTextViewText(R.id.widget_album_subtitle, "Crea tu primer álbum")
            views.setImageViewResource(R.id.widget_cover_image, R.drawable.img_empty_shelf_book_1795773911153)
            val launchIntent = Intent(appContext, MainActivity::class.java)
            val pi =
              PendingIntent.getActivity(
                appContext,
                widgetId,
                launchIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
              )
            views.setOnClickPendingIntent(R.id.widget_root, pi)
          }
          appWidgetManager.updateAppWidget(widgetId, views)
        }
      } finally {
        pendingResult.finish()
      }
    }
  }

  private fun decodeScaledBitmap(file: File, maxDim: Int): Bitmap? {
    if (!file.exists()) return null
    val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
    BitmapFactory.decodeFile(file.absolutePath, bounds)
    if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null
    var sample = 1
    while (bounds.outWidth / sample > maxDim || bounds.outHeight / sample > maxDim) sample *= 2
    return runCatching {
      BitmapFactory.decodeFile(file.absolutePath, BitmapFactory.Options().apply { inSampleSize = sample })
    }.getOrNull()
  }
}
