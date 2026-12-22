package com.example.data.local

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
  tableName = "crawled_pages",
  indices = [Index(value = ["domain"]), Index(value = ["crawledAt"])],
)
data class CrawledPageEntity(
  @PrimaryKey val url: String,
  val domain: String,
  val title: String,
  val snippet: String,
  val bodyText: String,
  val canonicalUrl: String = "",
  val faviconUrl: String = "",
  val imageUrl: String = "",
  val statusCode: Int = 200,
  val contentType: String = "text/html",
  val contentBytes: Int = 0,
  val fetchTimeMs: Long = 0L,
  val wordCount: Int = 0,
  val outlinkCount: Int = 0,
  val depth: Int = 0,
  val crawledAt: Long = System.currentTimeMillis(),
)

@Entity(
  tableName = "search_history",
  indices = [Index(value = ["query"], unique = true)],
)
data class SearchHistoryEntity(
  @PrimaryKey(autoGenerate = true) val id: Long = 0L,
  val query: String,
  val resultCount: Int = 0,
  val timestamp: Long = System.currentTimeMillis(),
)

@Entity(tableName = "bookmarks")
data class BookmarkEntity(
  @PrimaryKey val url: String,
  val title: String,
  val domain: String,
  val snippet: String,
  val savedAt: Long = System.currentTimeMillis(),
)

@Entity(tableName = "email_accounts")
data class EmailAccountEntity(
  @PrimaryKey val email: String,
  val displayName: String,
  val passwordSalt: String,
  val passwordHash: String,
  val isActive: Boolean = false,
  val createdAt: Long = System.currentTimeMillis(),
)

@Entity(
  tableName = "email_messages",
  indices = [Index(value = ["ownerEmail"]), Index(value = ["folder"]), Index(value = ["timestamp"])],
)
data class EmailMessageEntity(
  @PrimaryKey(autoGenerate = true) val id: Long = 0L,
  val ownerEmail: String,
  val fromEmail: String,
  val fromName: String,
  val toEmail: String,
  val subject: String,
  val body: String,
  val folder: String = "INBOX", // INBOX, SENT, DRAFTS, TRASH
  val isRead: Boolean = false,
  val isStarred: Boolean = false,
  val timestamp: Long = System.currentTimeMillis(),
)
