package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
  entities = [
    CrawledPageEntity::class,
    SearchHistoryEntity::class,
    BookmarkEntity::class,
    EmailAccountEntity::class,
    EmailMessageEntity::class,
  ],
  version = 2,
  exportSchema = false,
)
abstract class SearchDatabase : RoomDatabase() {
  abstract fun searchDao(): SearchDao

  companion object {
    @Volatile private var INSTANCE: SearchDatabase? = null

    fun getInstance(context: Context): SearchDatabase {
      return INSTANCE
        ?: synchronized(this) {
          INSTANCE
            ?: Room.databaseBuilder(
                context.applicationContext,
                SearchDatabase::class.java,
                "seekly_search.db",
              )
              .fallbackToDestructiveMigration(dropAllTables = true)
              .build()
              .also { INSTANCE = it }
        }
    }
  }
}
