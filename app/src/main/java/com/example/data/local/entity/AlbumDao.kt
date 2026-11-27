package com.example.data.local.entity

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import kotlinx.coroutines.flow.Flow

@Dao
interface AlbumDao {
  @Transaction
  @Query("SELECT * FROM albums ORDER BY sortOrder ASC, lastModifiedAt DESC")
  fun observeAllAlbumsWithPages(): Flow<List<AlbumWithPages>>

  @Transaction
  @Query("SELECT * FROM albums WHERE id = :albumId")
  fun observeAlbumWithPages(albumId: String): Flow<AlbumWithPages?>

  @Transaction
  @Query("SELECT * FROM albums WHERE id = :albumId")
  suspend fun getAlbumWithPages(albumId: String): AlbumWithPages?

  @Transaction
  @Query("SELECT * FROM albums WHERE needsBackup = 1")
  suspend fun getAlbumsNeedingBackup(): List<AlbumWithPages>

  @Transaction
  @Query("SELECT * FROM albums")
  suspend fun getAllAlbumsOnce(): List<AlbumWithPages>

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun upsertAlbum(album: AlbumEntity)

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun upsertPages(pages: List<BookPageEntity>)

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun upsertPage(page: BookPageEntity)

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun upsertElements(elements: List<PageElementEntity>)

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun upsertElement(element: PageElementEntity)

  @Query("DELETE FROM albums WHERE id = :albumId")
  suspend fun deleteAlbumById(albumId: String)

  @Query("DELETE FROM book_pages WHERE id = :pageId")
  suspend fun deletePageById(pageId: String)

  @Query("DELETE FROM page_elements WHERE id = :elementId")
  suspend fun deleteElementById(elementId: String)

  @Query("DELETE FROM page_elements WHERE pageId = :pageId")
  suspend fun deleteElementsByPageId(pageId: String)

  @Query(
    "UPDATE albums SET bookmarkedPageIndex = :pageIndex, lastModifiedAt = :timestamp, needsBackup = 1 WHERE id = :albumId"
  )
  suspend fun updateBookmark(albumId: String, pageIndex: Int?, timestamp: Long)

  @Query(
    "UPDATE albums SET isFavorite = :isFavorite, lastModifiedAt = :timestamp, needsBackup = 1 WHERE id = :albumId"
  )
  suspend fun updateFavorite(albumId: String, isFavorite: Boolean, timestamp: Long)

  @Query(
    "UPDATE albums SET tagsJson = :tagsJson, lastModifiedAt = :timestamp, needsBackup = 1 WHERE id = :albumId"
  )
  suspend fun updateTags(albumId: String, tagsJson: String, timestamp: Long)

  @Query(
    "UPDATE albums SET isLocked = :isLocked, lastModifiedAt = :timestamp, needsBackup = 1 WHERE id = :albumId"
  )
  suspend fun updateLocked(albumId: String, isLocked: Boolean, timestamp: Long)

  @Query(
    "UPDATE albums SET collaboratorsJson = :collaboratorsJson, lastModifiedAt = :timestamp, needsBackup = 1 WHERE id = :albumId"
  )
  suspend fun updateCollaborators(albumId: String, collaboratorsJson: String, timestamp: Long)

  @Query("UPDATE albums SET sortOrder = :sortOrder WHERE id = :albumId")
  suspend fun updateSortOrder(albumId: String, sortOrder: Int)

  @Transaction
  suspend fun updateSortOrders(orderedIds: List<String>) {
    orderedIds.forEachIndexed { index, id ->
      updateSortOrder(id, index)
    }
  }

  @Query("UPDATE book_pages SET drawStrokesJson = :drawStrokesJson WHERE id = :pageId")
  suspend fun updateDrawStrokes(pageId: String, drawStrokesJson: String)

  @Query(
    "UPDATE albums SET driveFileId = :driveFileId, lastBackedUpAt = :backedUpAt, needsBackup = 0 WHERE id = :albumId"
  )
  suspend fun markBackedUp(albumId: String, driveFileId: String, backedUpAt: Long)

  @Query("UPDATE albums SET lastModifiedAt = :timestamp, needsBackup = 1 WHERE id = :albumId")
  suspend fun markDirty(albumId: String, timestamp: Long)

  @Transaction
  suspend fun saveCompleteAlbum(
    album: AlbumEntity,
    pages: List<BookPageEntity>,
    elements: List<PageElementEntity>,
  ) {
    deleteAlbumById(album.id)
    upsertAlbum(album)
    if (pages.isNotEmpty()) upsertPages(pages)
    if (elements.isNotEmpty()) upsertElements(elements)
  }
}
