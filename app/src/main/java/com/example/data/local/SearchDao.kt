package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface SearchDao {

  // ---- Crawled Pages ----
  @Query("SELECT * FROM crawled_pages ORDER BY crawledAt DESC")
  fun observeAllPages(): Flow<List<CrawledPageEntity>>

  @Query("SELECT COUNT(*) FROM crawled_pages")
  fun observePageCount(): Flow<Int>

  @Query("SELECT AVG(fetchTimeMs) FROM crawled_pages WHERE fetchTimeMs > 0")
  fun observeAvgFetchTime(): Flow<Double?>

  @Query("SELECT * FROM crawled_pages ORDER BY crawledAt DESC LIMIT :limit")
  suspend fun getRecentPages(limit: Int = 20): List<CrawledPageEntity>

  @Query("SELECT * FROM crawled_pages")
  suspend fun getAllPagesOnce(): List<CrawledPageEntity>

  @Query(
    """
    SELECT * FROM crawled_pages
    WHERE title LIKE '%' || :term || '%'
       OR snippet LIKE '%' || :term || '%'
       OR bodyText LIKE '%' || :term || '%'
       OR domain LIKE '%' || :term || '%'
       OR url LIKE '%' || :term || '%'
    ORDER BY crawledAt DESC
    LIMIT :limit
    """
  )
  suspend fun searchPagesByTerm(term: String, limit: Int = 80): List<CrawledPageEntity>

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun upsertPage(page: CrawledPageEntity)

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun upsertPages(pages: List<CrawledPageEntity>)

  @Query("DELETE FROM crawled_pages WHERE url = :url")
  suspend fun deletePage(url: String)

  @Query("DELETE FROM crawled_pages")
  suspend fun clearAllPages()

  // ---- Search History ----
  @Query("SELECT * FROM search_history ORDER BY timestamp DESC LIMIT :limit")
  fun observeSearchHistory(limit: Int = 40): Flow<List<SearchHistoryEntity>>

  @Query(
    "SELECT * FROM search_history WHERE query LIKE '%' || :prefix || '%' ORDER BY timestamp DESC LIMIT :limit"
  )
  suspend fun searchHistory(prefix: String, limit: Int = 8): List<SearchHistoryEntity>

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun upsertHistory(entry: SearchHistoryEntity)

  @Query("DELETE FROM search_history WHERE query = :query")
  suspend fun deleteHistoryItem(query: String)

  @Query("DELETE FROM search_history")
  suspend fun clearHistory()

  // ---- Bookmarks ----
  @Query("SELECT * FROM bookmarks ORDER BY savedAt DESC")
  fun observeBookmarks(): Flow<List<BookmarkEntity>>

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun upsertBookmark(bookmark: BookmarkEntity)

  @Query("DELETE FROM bookmarks WHERE url = :url")
  suspend fun deleteBookmark(url: String)

  // ---- Mr Mail Accounts ----
  @Query("SELECT * FROM email_accounts ORDER BY createdAt DESC")
  fun observeEmailAccounts(): Flow<List<EmailAccountEntity>>

  @Query("SELECT * FROM email_accounts WHERE isActive = 1 LIMIT 1")
  fun observeActiveAccount(): Flow<EmailAccountEntity?>

  @Query("SELECT * FROM email_accounts WHERE email = :email LIMIT 1")
  suspend fun getEmailAccount(email: String): EmailAccountEntity?

  @Insert(onConflict = OnConflictStrategy.ABORT)
  suspend fun insertEmailAccount(account: EmailAccountEntity)

  @Query("UPDATE email_accounts SET isActive = 0")
  suspend fun deactivateAllAccounts()

  @Query("UPDATE email_accounts SET isActive = 1 WHERE email = :email")
  suspend fun activateAccount(email: String)

  @Query("DELETE FROM email_accounts WHERE email = :email")
  suspend fun deleteEmailAccount(email: String)

  // ---- Mr Mail Messages ----
  @Query("SELECT * FROM email_messages WHERE ownerEmail = :ownerEmail ORDER BY timestamp DESC")
  fun observeEmailsForOwner(ownerEmail: String): Flow<List<EmailMessageEntity>>

  @Query("SELECT COUNT(*) FROM email_messages WHERE ownerEmail = :ownerEmail AND folder = 'INBOX' AND isRead = 0")
  fun observeUnreadCount(ownerEmail: String): Flow<Int>

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun upsertEmail(message: EmailMessageEntity): Long

  @Query("UPDATE email_messages SET isRead = :isRead WHERE id = :id")
  suspend fun setEmailRead(id: Long, isRead: Boolean)

  @Query("UPDATE email_messages SET isStarred = :isStarred WHERE id = :id")
  suspend fun setEmailStarred(id: Long, isStarred: Boolean)

  @Query("UPDATE email_messages SET folder = :folder WHERE id = :id")
  suspend fun moveEmailToFolder(id: Long, folder: String)

  @Query("DELETE FROM email_messages WHERE id = :id")
  suspend fun deleteEmailPermanently(id: Long)
}
