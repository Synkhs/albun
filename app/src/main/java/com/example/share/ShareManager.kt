package com.example.share

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.core.content.FileProvider
import dagger.hilt.android.qualifiers.ApplicationContext
import java.io.File
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class ShareManager @Inject constructor(@ApplicationContext private val context: Context) {

  fun buildShareFileIntent(file: File, mimeType: String, chooserTitle: String, shareSubject: String): Intent {
    val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
    val sendIntent =
      Intent(Intent.ACTION_SEND).apply {
        type = mimeType
        putExtra(Intent.EXTRA_STREAM, uri)
        putExtra(Intent.EXTRA_SUBJECT, shareSubject)
        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
      }
    return Intent.createChooser(sendIntent, chooserTitle).apply {
      addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    }
  }

  fun buildShareMultipleFilesIntent(
    files: List<File>,
    mimeType: String,
    chooserTitle: String,
    shareSubject: String,
  ): Intent {
    if (files.size <= 1 && files.isNotEmpty()) {
      return buildShareFileIntent(files.first(), mimeType, chooserTitle, shareSubject)
    }
    val uris =
      ArrayList(
        files.map { file ->
          FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
        }
      )
    val sendIntent =
      Intent(Intent.ACTION_SEND_MULTIPLE).apply {
        type = mimeType
        putParcelableArrayListExtra(Intent.EXTRA_STREAM, uris)
        putExtra(Intent.EXTRA_SUBJECT, shareSubject)
        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
      }
    return Intent.createChooser(sendIntent, chooserTitle).apply {
      addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    }
  }

  fun buildShareLinkIntent(link: String, albumTitle: String): Intent {
    val sendIntent =
      Intent(Intent.ACTION_SEND).apply {
        type = "text/plain"
        putExtra(Intent.EXTRA_SUBJECT, "Álbum Libro: $albumTitle")
        putExtra(
          Intent.EXTRA_TEXT,
          "Te comparto el álbum \"$albumTitle\" para abrirlo en Álbum Libro:\n$link",
        )
      }
    return Intent.createChooser(sendIntent, "Compartir enlace del álbum").apply {
      addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    }
  }

  fun extractDriveFileIdFromUri(uri: Uri?): String? {
    if (uri == null) return null
    val scheme = uri.scheme?.lowercase() ?: return null
    if (scheme == "albumlibro" && uri.host == "import") {
      return uri.getQueryParameter("driveId")?.takeIf { it.isNotBlank() }
    }
    if ((scheme == "https" || scheme == "http") && uri.host?.contains("drive.google.com") == true) {
      val segments = uri.pathSegments
      val dIndex = segments.indexOf("d")
      if (dIndex >= 0 && dIndex + 1 < segments.size) {
        return segments[dIndex + 1].takeIf { it.isNotBlank() }
      }
      return uri.getQueryParameter("id")?.takeIf { it.isNotBlank() }
    }
    return null
  }
}
