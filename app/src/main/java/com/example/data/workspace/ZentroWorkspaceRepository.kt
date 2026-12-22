package com.example.data.workspace

import android.content.Context
import android.util.Log
import androidx.annotation.Keep
import com.example.R
import com.google.firebase.Firebase
import com.google.firebase.Timestamp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import org.json.JSONArray
import org.json.JSONObject

enum class OperationType(val value: String) {
  CREATE("create"),
  UPDATE("update"),
  DELETE("delete"),
  LIST("list"),
  GET("get"),
  WRITE("write"),
}

fun handleFirestoreError(exception: Throwable, operationType: OperationType, path: String?): String {
  val causes = generateSequence(exception) { it.cause }
  val rootError =
    causes.firstOrNull { it is FirebaseFirestoreException }
      ?: causes.firstOrNull { it !is CancellationException }
      ?: exception

  val auth = FirebaseAuth.getInstance()
  val currentUser = auth.currentUser
  val providerInfoList =
    currentUser?.providerData?.map { provider ->
      JSONObject().apply {
        put("providerId", provider.providerId)
        put("email", provider.email)
      }
    } ?: emptyList()

  val authInfoJson =
    JSONObject().apply {
      put("userId", currentUser?.uid)
      put("email", currentUser?.email)
      put("emailVerified", currentUser?.isEmailVerified)
      put("tenantId", currentUser?.tenantId)
      put("providerInfo", JSONArray(providerInfoList))
    }

  val errorInfoJson =
    JSONObject().apply {
      put("error", rootError.message ?: rootError.toString())
      put("operationType", operationType.value)
      put("path", path)
      put("authInfo", authInfoJson)
    }

  val jsonString = errorInfoJson.toString()
  Log.e("FirestoreError", "Firestore Error: $jsonString")
  return jsonString
}

@Keep
@IgnoreExtraProperties
data class ZentroUserProfile(
  @DocumentId val id: String = "",
  val uid: String = "",
  val displayName: String = "",
  val googleEmail: String = "",
  val zentroEmail: String = "",
  @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class ZentroDoc(
  @DocumentId val id: String = "",
  val userId: String = "",
  val title: String = "",
  val content: String = "",
  @ServerTimestamp val createdAt: Timestamp? = null,
  @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class ZentroNote(
  @DocumentId val id: String = "",
  val userId: String = "",
  val title: String = "",
  val body: String = "",
  val colorKey: String = "white",
  val pinned: Boolean = false,
  @ServerTimestamp val createdAt: Timestamp? = null,
  @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class ZentroEvent(
  @DocumentId val id: String = "",
  val userId: String = "",
  val title: String = "",
  val dateIso: String = "",
  val timeLabel: String = "",
  val location: String = "",
  @ServerTimestamp val createdAt: Timestamp? = null,
  @ServerTimestamp val updatedAt: Timestamp? = null,
)

/**
 * Cloud-backed repository for Zentro Workspace (Profile, Docs, Keep Notes, Calendar Events).
 * Uses the provisioned custom Firestore database ID from R.string.firestore_database_id.
 */
class ZentroWorkspaceRepository(private val db: FirebaseFirestore) {

  constructor(context: Context) : this(
    FirebaseFirestore.getInstance(
      context.applicationContext.getString(R.string.firestore_database_id)
    )
  )

  private val auth = Firebase.auth

  private fun requireUserId(): String =
    auth.currentUser?.uid
      ?: throw IllegalStateException("Please sign in with Google to use Zentro cloud workspace.")

  // ---- User Profile ----
  suspend fun syncUserProfile(zentroEmail: String? = null): Result<Unit> {
    var path = "users/unauthenticated"
    return try {
      val user = auth.currentUser ?: return Result.failure(IllegalStateException("Not signed in"))
      val docRef = db.collection("users").document(user.uid)
      path = docRef.path
      val payload =
        mutableMapOf<String, Any>(
          "uid" to user.uid,
          "displayName" to (user.displayName?.ifBlank { "Zentro User" } ?: "Zentro User"),
          "googleEmail" to user.email.orEmpty(),
          "updatedAt" to FieldValue.serverTimestamp(),
        )
      if (!zentroEmail.isNullOrBlank()) {
        payload["zentroEmail"] = zentroEmail.trim().lowercase().take(120)
      }
      docRef.set(payload, com.google.firebase.firestore.SetOptions.merge()).await()
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.WRITE, path)
      Result.failure(e)
    }
  }

  // ---- Zentro Docs ----
  fun observeDocs(userId: String): Flow<List<ZentroDoc>> = flow {
    if (userId.isBlank()) return@flow
    val path = "users/$userId/docs"
    emitAll(
      db.collection("users").document(userId).collection("docs")
        .snapshots()
        .map { snap ->
          snap.toObjects(ZentroDoc::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            .sortedByDescending { it.updatedAt ?: it.createdAt ?: Timestamp(0, 0) }
        }
        .catch { error ->
          val fsError =
            generateSequence(error) { it.cause }
              .filterIsInstance<FirebaseFirestoreException>()
              .firstOrNull()
          if (fsError == null && error is CancellationException) throw error
          val logErr = fsError ?: (error as? Exception)
          if (logErr != null && auth.currentUser?.uid == userId) {
            handleFirestoreError(logErr, OperationType.LIST, path)
          }
          throw error
        }
    )
  }

  suspend fun saveDoc(docId: String?, title: String, content: String): Result<Unit> {
    var path = "users/unauthenticated/docs"
    return try {
      val uid = requireUserId()
      val cleanTitle = title.trim().ifBlank { "Untitled Document" }.take(200)
      val cleanContent = content.take(100000)
      if (docId.isNullOrBlank()) {
        val docRef = db.collection("users").document(uid).collection("docs").document()
        path = docRef.path
        docRef.set(
          mapOf(
            "userId" to uid,
            "title" to cleanTitle,
            "content" to cleanContent,
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp(),
          )
        ).await()
      } else {
        val docRef = db.collection("users").document(uid).collection("docs").document(docId)
        path = docRef.path
        docRef.update(
          mapOf(
            "title" to cleanTitle,
            "content" to cleanContent,
            "updatedAt" to FieldValue.serverTimestamp(),
          )
        ).await()
      }
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.WRITE, path)
      Result.failure(e)
    }
  }

  suspend fun deleteDoc(docId: String): Result<Unit> {
    var path = "users/unauthenticated/docs/$docId"
    return try {
      val uid = requireUserId()
      val docRef = db.collection("users").document(uid).collection("docs").document(docId)
      path = docRef.path
      docRef.delete().await()
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.DELETE, path)
      Result.failure(e)
    }
  }

  // ---- Zentro Keep (Notes) ----
  fun observeNotes(userId: String): Flow<List<ZentroNote>> = flow {
    if (userId.isBlank()) return@flow
    val path = "users/$userId/notes"
    emitAll(
      db.collection("users").document(userId).collection("notes")
        .snapshots()
        .map { snap ->
          snap.toObjects(ZentroNote::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            .sortedWith(
              compareByDescending<ZentroNote> { it.pinned }
                .thenByDescending { it.updatedAt ?: it.createdAt ?: Timestamp(0, 0) }
            )
        }
        .catch { error ->
          val fsError =
            generateSequence(error) { it.cause }
              .filterIsInstance<FirebaseFirestoreException>()
              .firstOrNull()
          if (fsError == null && error is CancellationException) throw error
          val logErr = fsError ?: (error as? Exception)
          if (logErr != null && auth.currentUser?.uid == userId) {
            handleFirestoreError(logErr, OperationType.LIST, path)
          }
          throw error
        }
    )
  }

  suspend fun saveNote(
    noteId: String?,
    title: String,
    body: String,
    colorKey: String = "white",
    pinned: Boolean = false,
  ): Result<Unit> {
    var path = "users/unauthenticated/notes"
    return try {
      val uid = requireUserId()
      val cleanTitle = title.trim().take(200)
      val cleanBody = body.take(20000)
      val cleanColor = colorKey.take(24).ifBlank { "white" }
      if (noteId.isNullOrBlank()) {
        val ref = db.collection("users").document(uid).collection("notes").document()
        path = ref.path
        ref.set(
          mapOf(
            "userId" to uid,
            "title" to cleanTitle,
            "body" to cleanBody,
            "colorKey" to cleanColor,
            "pinned" to pinned,
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp(),
          )
        ).await()
      } else {
        val ref = db.collection("users").document(uid).collection("notes").document(noteId)
        path = ref.path
        ref.update(
          mapOf(
            "title" to cleanTitle,
            "body" to cleanBody,
            "colorKey" to cleanColor,
            "pinned" to pinned,
            "updatedAt" to FieldValue.serverTimestamp(),
          )
        ).await()
      }
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.WRITE, path)
      Result.failure(e)
    }
  }

  suspend fun toggleNotePin(noteId: String, currentlyPinned: Boolean): Result<Unit> {
    var path = "users/unauthenticated/notes/$noteId"
    return try {
      val uid = requireUserId()
      val ref = db.collection("users").document(uid).collection("notes").document(noteId)
      path = ref.path
      ref.update(
        mapOf(
          "pinned" to !currentlyPinned,
          "updatedAt" to FieldValue.serverTimestamp(),
        )
      ).await()
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.UPDATE, path)
      Result.failure(e)
    }
  }

  suspend fun deleteNote(noteId: String): Result<Unit> {
    var path = "users/unauthenticated/notes/$noteId"
    return try {
      val uid = requireUserId()
      val ref = db.collection("users").document(uid).collection("notes").document(noteId)
      path = ref.path
      ref.delete().await()
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.DELETE, path)
      Result.failure(e)
    }
  }

  // ---- Zentro Calendar (Events) ----
  fun observeEvents(userId: String): Flow<List<ZentroEvent>> = flow {
    if (userId.isBlank()) return@flow
    val path = "users/$userId/events"
    emitAll(
      db.collection("users").document(userId).collection("events")
        .snapshots()
        .map { snap ->
          snap.toObjects(ZentroEvent::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            .sortedBy { "${it.dateIso} ${it.timeLabel}" }
        }
        .catch { error ->
          val fsError =
            generateSequence(error) { it.cause }
              .filterIsInstance<FirebaseFirestoreException>()
              .firstOrNull()
          if (fsError == null && error is CancellationException) throw error
          val logErr = fsError ?: (error as? Exception)
          if (logErr != null && auth.currentUser?.uid == userId) {
            handleFirestoreError(logErr, OperationType.LIST, path)
          }
          throw error
        }
    )
  }

  suspend fun addEvent(
    title: String,
    dateIso: String,
    timeLabel: String,
    location: String,
  ): Result<Unit> {
    var path = "users/unauthenticated/events"
    return try {
      val uid = requireUserId()
      val cleanTitle = title.trim().take(200)
      require(cleanTitle.isNotEmpty()) { "Event title is required." }
      val cleanDate = dateIso.trim().take(16).ifBlank { "2026-12-22" }
      val ref = db.collection("users").document(uid).collection("events").document()
      path = ref.path
      ref.set(
        mapOf(
          "userId" to uid,
          "title" to cleanTitle,
          "dateIso" to cleanDate,
          "timeLabel" to timeLabel.trim().take(40).ifBlank { "All day" },
          "location" to location.trim().take(200),
          "createdAt" to FieldValue.serverTimestamp(),
          "updatedAt" to FieldValue.serverTimestamp(),
        )
      ).await()
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.CREATE, path)
      Result.failure(e)
    }
  }

  suspend fun deleteEvent(eventId: String): Result<Unit> {
    var path = "users/unauthenticated/events/$eventId"
    return try {
      val uid = requireUserId()
      val ref = db.collection("users").document(uid).collection("events").document(eventId)
      path = ref.path
      ref.delete().await()
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.DELETE, path)
      Result.failure(e)
    }
  }
}
