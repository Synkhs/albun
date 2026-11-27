package com.example.ui.navigation

import kotlinx.serialization.Serializable

@Serializable
data object BookshelfRoute

@Serializable
data class AlbumEditorRoute(val albumId: String? = null)

@Serializable
data class BookViewerRoute(val albumId: String)

@Serializable
data class PhotoEditorRoute(
  val albumId: String,
  val pageId: String,
  val elementId: String,
)

@Serializable
data object SettingsRoute
