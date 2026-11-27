package com.example.di

import android.content.Context
import androidx.room.Room
import com.example.data.local.AlbumDatabase
import com.example.data.local.entity.AlbumDao
import com.example.data.repository.AlbumRepository
import com.example.data.repository.AlbumRepositoryImpl
import dagger.Binds
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import java.util.concurrent.TimeUnit
import javax.inject.Singleton
import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor

@Module
@InstallIn(SingletonComponent::class)
object AppModule {

  @Provides
  @Singleton
  fun provideAlbumDatabase(@ApplicationContext context: Context): AlbumDatabase =
    Room.databaseBuilder(context, AlbumDatabase::class.java, "album_libro.db")
      .addMigrations(AlbumDatabase.MIGRATION_1_2)
      .build()

  @Provides
  fun provideAlbumDao(database: AlbumDatabase): AlbumDao = database.albumDao()

  @Provides
  @Singleton
  fun provideOkHttpClient(): OkHttpClient =
    OkHttpClient.Builder()
      .connectTimeout(30, TimeUnit.SECONDS)
      .readTimeout(60, TimeUnit.SECONDS)
      .writeTimeout(90, TimeUnit.SECONDS)
      .addInterceptor(
        HttpLoggingInterceptor().apply { level = HttpLoggingInterceptor.Level.BASIC }
      )
      .build()
}

@Module
@InstallIn(SingletonComponent::class)
abstract class RepositoryModule {
  @Binds
  @Singleton
  abstract fun bindAlbumRepository(impl: AlbumRepositoryImpl): AlbumRepository
}
