package com.example.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.play.ZentroPlayApp
import com.example.data.play.ZentroPlayClient
import com.example.data.workspace.ZentroDoc
import com.example.data.workspace.ZentroEvent
import com.example.data.workspace.ZentroNote
import com.example.data.workspace.ZentroWorkspaceRepository
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/**
 * Per-user ViewModel keyed by Firebase Auth UID for Zentro Workspace (Firestore) and Zentro Play.
 */
class WorkspaceViewModel(
  private val currentUserId: String,
  private val workspaceRepo: ZentroWorkspaceRepository,
  private val playClient: ZentroPlayClient = ZentroPlayClient(),
) : ViewModel() {

  private val _workspaceMessage = MutableStateFlow<String?>(null)
  val workspaceMessage: StateFlow<String?> = _workspaceMessage.asStateFlow()

  private val _playQuery = MutableStateFlow("browser")
  val playQuery: StateFlow<String> = _playQuery.asStateFlow()

  private val _playApps = MutableStateFlow<List<ZentroPlayApp>>(emptyList())
  val playApps: StateFlow<List<ZentroPlayApp>> = _playApps.asStateFlow()

  private val _isLoadingPlay = MutableStateFlow(false)
  val isLoadingPlay: StateFlow<Boolean> = _isLoadingPlay.asStateFlow()

  val docs: StateFlow<List<ZentroDoc>> =
    workspaceRepo
      .observeDocs(currentUserId)
      .catch { e ->
        _workspaceMessage.value = e.localizedMessage ?: "Unable to load Zentro Docs."
        emit(emptyList())
      }
      .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

  val notes: StateFlow<List<ZentroNote>> =
    workspaceRepo
      .observeNotes(currentUserId)
      .catch { e ->
        _workspaceMessage.value = e.localizedMessage ?: "Unable to load Zentro Keep notes."
        emit(emptyList())
      }
      .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

  val events: StateFlow<List<ZentroEvent>> =
    workspaceRepo
      .observeEvents(currentUserId)
      .catch { e ->
        _workspaceMessage.value = e.localizedMessage ?: "Unable to load Zentro Calendar events."
        emit(emptyList())
      }
      .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

  private var playSearchJob: Job? = null

  init {
    viewModelScope.launch { workspaceRepo.syncUserProfile() }
    searchPlayApps("browser")
  }

  fun syncZentroEmail(zentroEmail: String) {
    if (zentroEmail.isBlank()) return
    viewModelScope.launch { workspaceRepo.syncUserProfile(zentroEmail = zentroEmail) }
  }

  fun clearMessage() {
    _workspaceMessage.value = null
  }

  // ---- Zentro Docs ----
  fun saveDoc(docId: String?, title: String, content: String, onSaved: () -> Unit = {}) {
    viewModelScope.launch {
      workspaceRepo
        .saveDoc(docId, title, content)
        .onSuccess {
          _workspaceMessage.value = "Document saved to Zentro Cloud"
          onSaved()
        }
        .onFailure { _workspaceMessage.value = it.localizedMessage ?: "Failed to save document." }
    }
  }

  fun deleteDoc(docId: String) {
    viewModelScope.launch {
      workspaceRepo
        .deleteDoc(docId)
        .onSuccess { _workspaceMessage.value = "Document deleted" }
        .onFailure { _workspaceMessage.value = it.localizedMessage ?: "Failed to delete document." }
    }
  }

  // ---- Zentro Keep ----
  fun saveNote(
    noteId: String?,
    title: String,
    body: String,
    colorKey: String = "white",
    pinned: Boolean = false,
  ) {
    if (title.isBlank() && body.isBlank()) return
    viewModelScope.launch {
      workspaceRepo
        .saveNote(noteId, title, body, colorKey, pinned)
        .onSuccess { _workspaceMessage.value = "Note saved" }
        .onFailure { _workspaceMessage.value = it.localizedMessage ?: "Failed to save note." }
    }
  }

  fun toggleNotePin(noteId: String, currentlyPinned: Boolean) {
    viewModelScope.launch {
      workspaceRepo
        .toggleNotePin(noteId, currentlyPinned)
        .onFailure { _workspaceMessage.value = it.localizedMessage ?: "Failed to update pin." }
    }
  }

  fun deleteNote(noteId: String) {
    viewModelScope.launch {
      workspaceRepo
        .deleteNote(noteId)
        .onSuccess { _workspaceMessage.value = "Note deleted" }
        .onFailure { _workspaceMessage.value = it.localizedMessage ?: "Failed to delete note." }
    }
  }

  // ---- Zentro Calendar ----
  fun addEvent(title: String, dateIso: String, timeLabel: String, location: String) {
    if (title.isBlank()) {
      _workspaceMessage.value = "Enter an event title."
      return
    }
    viewModelScope.launch {
      workspaceRepo
        .addEvent(title, dateIso, timeLabel, location)
        .onSuccess { _workspaceMessage.value = "Event added to Zentro Calendar" }
        .onFailure { _workspaceMessage.value = it.localizedMessage ?: "Failed to add event." }
    }
  }

  fun deleteEvent(eventId: String) {
    viewModelScope.launch {
      workspaceRepo
        .deleteEvent(eventId)
        .onSuccess { _workspaceMessage.value = "Event removed" }
        .onFailure { _workspaceMessage.value = it.localizedMessage ?: "Failed to delete event." }
    }
  }

  // ---- Zentro Play ----
  fun updatePlayQuery(q: String) {
    _playQuery.value = q
  }

  fun searchPlayApps(query: String = _playQuery.value) {
    val clean = query.trim().ifBlank { "browser" }
    _playQuery.value = clean
    playSearchJob?.cancel()
    _isLoadingPlay.value = true
    playSearchJob =
      viewModelScope.launch {
        val apps = playClient.searchApps(clean)
        _playApps.value = apps
        _isLoadingPlay.value = false
      }
  }
}
