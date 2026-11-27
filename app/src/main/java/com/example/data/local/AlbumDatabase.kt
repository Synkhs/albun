package com.example.data.local

import androidx.room.Database
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import com.example.data.local.entity.AlbumDao
import com.example.data.local.entity.AlbumEntity
import com.example.data.local.entity.BookPageEntity
import com.example.data.local.entity.PageElementEntity

@Database(
  entities = [AlbumEntity::class, BookPageEntity::class, PageElementEntity::class],
  version = 2,
  exportSchema = false,
)
abstract class AlbumDatabase : RoomDatabase() {
  abstract fun albumDao(): AlbumDao

  companion object {
    val MIGRATION_1_2 =
      object : Migration(1, 2) {
        override fun migrate(db: SupportSQLiteDatabase) {
          db.execSQL("ALTER TABLE albums ADD COLUMN isFavorite INTEGER NOT NULL DEFAULT 0")
          db.execSQL("ALTER TABLE albums ADD COLUMN tagsJson TEXT NOT NULL DEFAULT '[]'")
          db.execSQL("ALTER TABLE albums ADD COLUMN sortOrder INTEGER NOT NULL DEFAULT 0")
          db.execSQL("ALTER TABLE albums ADD COLUMN isLocked INTEGER NOT NULL DEFAULT 0")
          db.execSQL("ALTER TABLE albums ADD COLUMN collaboratorsJson TEXT NOT NULL DEFAULT '[]'")
          db.execSQL("ALTER TABLE albums ADD COLUMN coverDecorJson TEXT NOT NULL DEFAULT '{}'")

          db.execSQL("ALTER TABLE book_pages ADD COLUMN drawStrokesJson TEXT NOT NULL DEFAULT '[]'")
          db.execSQL("ALTER TABLE book_pages ADD COLUMN isMapPage INTEGER NOT NULL DEFAULT 0")

          db.execSQL("ALTER TABLE page_elements ADD COLUMN isLocked INTEGER NOT NULL DEFAULT 0")
          db.execSQL("ALTER TABLE page_elements ADD COLUMN photoCornerStyle TEXT NOT NULL DEFAULT 'NONE'")
          db.execSQL("ALTER TABLE page_elements ADD COLUMN exifLat REAL")
          db.execSQL("ALTER TABLE page_elements ADD COLUMN exifLon REAL")
          db.execSQL("ALTER TABLE page_elements ADD COLUMN dateTakenMillis INTEGER")
          db.execSQL("ALTER TABLE page_elements ADD COLUMN textLineHeightMultiplier REAL NOT NULL DEFAULT 1.28")
          db.execSQL("ALTER TABLE page_elements ADD COLUMN textHasShadow INTEGER NOT NULL DEFAULT 0")
          db.execSQL("ALTER TABLE page_elements ADD COLUMN textHasOutline INTEGER NOT NULL DEFAULT 0")
          db.execSQL("ALTER TABLE page_elements ADD COLUMN textCurveAmount REAL NOT NULL DEFAULT 0.0")
          db.execSQL("ALTER TABLE page_elements ADD COLUMN stickerId TEXT")
          db.execSQL("ALTER TABLE page_elements ADD COLUMN washiPattern TEXT")
        }
      }
  }
}
