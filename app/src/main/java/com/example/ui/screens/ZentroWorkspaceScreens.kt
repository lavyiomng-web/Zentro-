package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.PushPin
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.Lightbulb
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.PushPin
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.TableChart
import androidx.compose.material3.Button
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import com.example.R
import com.example.data.local.BookmarkEntity
import com.example.data.local.CrawledPageEntity
import com.example.data.workspace.ZentroDoc
import com.example.data.workspace.ZentroEvent
import com.example.data.workspace.ZentroNote
import com.example.ui.theme.BrandBlue
import com.example.ui.theme.BrandGreen
import com.example.ui.theme.BrandRed
import com.example.ui.theme.BrandYellow
import com.example.ui.theme.SeeklyThemeExtras
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

// ---- Shared Minimal White Workspace Top Bar ----
@Composable
fun WorkspaceTopBar(
  title: String,
  subtitle: String,
  icon: ImageVector,
  iconTint: Color,
  iconBg: Color,
  onBack: () -> Unit,
  actions: @Composable () -> Unit = {},
) {
  val extended = SeeklyThemeExtras.colors
  Column(modifier = Modifier.fillMaxWidth().background(MaterialTheme.colorScheme.background)) {
    Row(
      modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 8.dp),
      verticalAlignment = Alignment.CenterVertically,
    ) {
      IconButton(onClick = onBack, modifier = Modifier.testTag("workspace_back_button")) {
        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = stringResource(R.string.cd_back))
      }
      Box(
        modifier = Modifier.size(34.dp).clip(RoundedCornerShape(10.dp)).background(iconBg),
        contentAlignment = Alignment.Center,
      ) {
        Icon(icon, contentDescription = null, tint = iconTint, modifier = Modifier.size(19.dp))
      }
      Spacer(Modifier.width(10.dp))
      Column(modifier = Modifier.weight(1f)) {
        Text(
          text = title,
          style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.SemiBold),
          color = MaterialTheme.colorScheme.onSurface,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
        Text(
          text = subtitle,
          style = MaterialTheme.typography.labelSmall,
          color = extended.mutedText,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
      }
      actions()
    }
    HorizontalDivider(color = extended.outlineSubtle)
  }
}

// ==================== Zentro Drive ====================
@Composable
fun ZentroDriveScreen(
  docs: List<ZentroDoc>,
  notes: List<ZentroNote>,
  events: List<ZentroEvent>,
  bookmarks: List<BookmarkEntity>,
  crawledPages: List<CrawledPageEntity>,
  onOpenDocs: () -> Unit,
  onOpenKeep: () -> Unit,
  onOpenCalendar: () -> Unit,
  onOpenSheets: () -> Unit,
  onOpenUrl: (String, String) -> Unit,
  onBack: () -> Unit,
  modifier: Modifier = Modifier,
) {
  BackHandler { onBack() }
  val extended = SeeklyThemeExtras.colors

  Column(
    modifier =
      modifier
        .fillMaxSize()
        .background(MaterialTheme.colorScheme.background)
        .statusBarsPadding()
        .navigationBarsPadding(),
  ) {
    WorkspaceTopBar(
      title = "Zentro Drive",
      subtitle = "Unified workspace & saved web files",
      icon = Icons.Rounded.FolderOpen,
      iconTint = BrandBlue,
      iconBg = extended.blueBg,
      onBack = onBack,
    )

    LazyColumn(
      modifier = Modifier.fillMaxSize(),
      contentPadding = PaddingValues(16.dp),
      verticalArrangement = Arrangement.spacedBy(12.dp),
      horizontalAlignment = Alignment.CenterHorizontally,
    ) {
      item {
        Column(modifier = Modifier.fillMaxWidth().widthIn(max = 820.dp)) {
          Text(
            text = "Quick Access",
            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
          Spacer(Modifier.height(10.dp))
          Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            DriveStatTile("Zentro Docs", "${docs.size} files", Icons.Rounded.Description, BrandBlue, extended.blueBg, onOpenDocs, Modifier.weight(1f))
            DriveStatTile("Zentro Keep", "${notes.size} notes", Icons.Rounded.Lightbulb, BrandYellow, extended.amberBg, onOpenKeep, Modifier.weight(1f))
          }
          Spacer(Modifier.height(10.dp))
          Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            DriveStatTile("Zentro Sheets", "8×5 grid", Icons.Rounded.TableChart, BrandGreen, extended.greenBg, onOpenSheets, Modifier.weight(1f))
            DriveStatTile("Zentro Calendar", "${events.size} events", Icons.Rounded.CalendarMonth, BrandRed, extended.redBg, onOpenCalendar, Modifier.weight(1f))
          }
        }
      }

      if (docs.isNotEmpty()) {
        item {
          Text(
            text = "Recent Cloud Docs",
            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.fillMaxWidth().widthIn(max = 820.dp).padding(top = 8.dp),
          )
        }
        items(docs.take(5), key = { "doc_${it.id}" }) { doc ->
          DriveListCard(
            title = doc.title.ifBlank { "Untitled Document" },
            subtitle = doc.content.take(90).replace("\n", " ").ifBlank { "Empty document" },
            icon = Icons.Rounded.Description,
            tint = BrandBlue,
            onClick = onOpenDocs,
          )
        }
      }

      if (bookmarks.isNotEmpty()) {
        item {
          Text(
            text = "Saved Bookmarks",
            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.fillMaxWidth().widthIn(max = 820.dp).padding(top = 8.dp),
          )
        }
        items(bookmarks.take(6), key = { "bm_${it.url}" }) { bm ->
          DriveListCard(
            title = bm.title,
            subtitle = bm.domain,
            icon = Icons.Rounded.Bookmark,
            tint = BrandGreen,
            onClick = { onOpenUrl(bm.url, bm.title) },
          )
        }
      }

      if (crawledPages.isNotEmpty()) {
        item {
          Text(
            text = "Indexed Web Snapshots",
            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.fillMaxWidth().widthIn(max = 820.dp).padding(top = 8.dp),
          )
        }
        items(crawledPages.take(5), key = { "page_${it.url}" }) { page ->
          DriveListCard(
            title = page.title,
            subtitle = "${page.domain} · ${page.wordCount} words",
            icon = Icons.Rounded.Public,
            tint = BrandBlue,
            onClick = { onOpenUrl(page.url, page.title) },
          )
        }
      }
    }
  }
}

@Composable
private fun DriveStatTile(
  title: String,
  count: String,
  icon: ImageVector,
  tint: Color,
  bg: Color,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
) {
  Surface(
    onClick = onClick,
    shape = RoundedCornerShape(18.dp),
    color = MaterialTheme.colorScheme.surface,
    border = BorderStroke(1.dp, SeeklyThemeExtras.colors.outlineSubtle),
    modifier = modifier,
  ) {
    Row(
      modifier = Modifier.padding(14.dp),
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Box(
        modifier = Modifier.size(40.dp).clip(RoundedCornerShape(12.dp)).background(bg),
        contentAlignment = Alignment.Center,
      ) {
        Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(20.dp))
      }
      Spacer(Modifier.width(10.dp))
      Column {
        Text(
          text = title,
          style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
          color = MaterialTheme.colorScheme.onSurface,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
        Text(
          text = count,
          style = MaterialTheme.typography.labelSmall,
          color = SeeklyThemeExtras.colors.mutedText,
        )
      }
    }
  }
}

@Composable
private fun DriveListCard(
  title: String,
  subtitle: String,
  icon: ImageVector,
  tint: Color,
  onClick: () -> Unit,
) {
  Surface(
    onClick = onClick,
    shape = RoundedCornerShape(14.dp),
    color = MaterialTheme.colorScheme.surface,
    border = BorderStroke(1.dp, SeeklyThemeExtras.colors.outlineSubtle),
    modifier = Modifier.fillMaxWidth().widthIn(max = 820.dp),
  ) {
    Row(
      modifier = Modifier.padding(14.dp),
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(20.dp))
      Spacer(Modifier.width(12.dp))
      Column(modifier = Modifier.weight(1f)) {
        Text(
          text = title,
          style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
          color = MaterialTheme.colorScheme.onSurface,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
        Text(
          text = subtitle,
          style = MaterialTheme.typography.bodySmall,
          color = SeeklyThemeExtras.colors.mutedText,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
      }
    }
  }
}

// ==================== Zentro Docs ====================
@Composable
fun ZentroDocsScreen(
  docs: List<ZentroDoc>,
  onSaveDoc: (docId: String?, title: String, content: String, onSaved: () -> Unit) -> Unit,
  onDeleteDoc: (String) -> Unit,
  onBack: () -> Unit,
  modifier: Modifier = Modifier,
) {
  var editingDocId by remember { mutableStateOf<String?>(null) }
  var isEditorOpen by remember { mutableStateOf(false) }
  var titleText by remember { mutableStateOf("") }
  var contentText by remember { mutableStateOf("") }

  BackHandler {
    if (isEditorOpen) {
      isEditorOpen = false
    } else {
      onBack()
    }
  }

  val extended = SeeklyThemeExtras.colors

  fun openNewDoc() {
    editingDocId = null
    titleText = ""
    contentText = ""
    isEditorOpen = true
  }

  fun openExistingDoc(doc: ZentroDoc) {
    editingDocId = doc.id
    titleText = doc.title
    contentText = doc.content
    isEditorOpen = true
  }

  BoxWithConstraints(
    modifier =
      modifier
        .fillMaxSize()
        .background(MaterialTheme.colorScheme.background)
        .statusBarsPadding()
        .navigationBarsPadding(),
  ) {
    val isWide = maxWidth >= 760.dp

    Box(modifier = Modifier.fillMaxSize()) {
      Column(modifier = Modifier.fillMaxSize()) {
        WorkspaceTopBar(
          title = "Zentro Docs",
          subtitle = "Cloud-synced documents",
          icon = Icons.Rounded.Description,
          iconTint = BrandBlue,
          iconBg = extended.blueBg,
          onBack = { if (isEditorOpen && !isWide) isEditorOpen = false else onBack() },
          actions = {
            if (isEditorOpen || isWide) {
              TextButton(
                onClick = {
                  onSaveDoc(editingDocId, titleText, contentText) {
                    if (!isWide) isEditorOpen = false
                  }
                },
                modifier = Modifier.testTag("docs_save_button"),
              ) {
                Icon(Icons.Rounded.Save, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text("Save")
              }
            }
          },
        )

        if (isWide) {
          Row(modifier = Modifier.weight(1f).fillMaxWidth()) {
            LazyColumn(
              modifier = Modifier.width(300.dp).fillMaxHeight().background(MaterialTheme.colorScheme.surfaceVariant),
              contentPadding = PaddingValues(12.dp),
              verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
              item {
                Button(
                  onClick = ::openNewDoc,
                  modifier = Modifier.fillMaxWidth().height(46.dp),
                ) {
                  Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                  Spacer(Modifier.width(6.dp))
                  Text("New Document")
                }
              }
              items(docs, key = { it.id }) { doc ->
                Surface(
                  onClick = { openExistingDoc(doc) },
                  shape = RoundedCornerShape(14.dp),
                  color =
                    if (doc.id == editingDocId) extended.blueBg
                    else MaterialTheme.colorScheme.surface,
                  border = BorderStroke(1.dp, extended.outlineSubtle),
                  modifier = Modifier.fillMaxWidth(),
                ) {
                  Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                    Column(modifier = Modifier.weight(1f)) {
                      Text(
                        doc.title.ifBlank { "Untitled Document" },
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                      )
                      Text(
                        doc.content.take(50).replace("\n", " "),
                        style = MaterialTheme.typography.bodySmall,
                        color = extended.mutedText,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                      )
                    }
                    IconButton(onClick = { onDeleteDoc(doc.id); if (editingDocId == doc.id) openNewDoc() }) {
                      Icon(Icons.Outlined.Delete, contentDescription = "Delete", tint = extended.mutedText, modifier = Modifier.size(18.dp))
                    }
                  }
                }
              }
            }
            Box(Modifier.width(1.dp).fillMaxHeight().background(extended.outlineSubtle))
            Column(
              modifier = Modifier.weight(1f).fillMaxHeight().padding(24.dp).verticalScroll(rememberScrollState()),
            ) {
              OutlinedTextField(
                value = titleText,
                onValueChange = { titleText = it },
                label = { Text("Document title") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth().testTag("docs_title_input"),
              )
              Spacer(Modifier.height(14.dp))
              OutlinedTextField(
                value = contentText,
                onValueChange = { contentText = it },
                label = { Text("Start writing…") },
                minLines = 14,
                modifier = Modifier.fillMaxWidth().testTag("docs_body_input"),
              )
            }
          }
        } else if (isEditorOpen) {
          Column(
            modifier = Modifier.weight(1f).fillMaxWidth().padding(16.dp).verticalScroll(rememberScrollState()),
          ) {
            OutlinedTextField(
              value = titleText,
              onValueChange = { titleText = it },
              label = { Text("Document title") },
              singleLine = true,
              modifier = Modifier.fillMaxWidth().testTag("docs_title_input"),
            )
            Spacer(Modifier.height(12.dp))
            OutlinedTextField(
              value = contentText,
              onValueChange = { contentText = it },
              label = { Text("Write your document…") },
              minLines = 14,
              modifier = Modifier.fillMaxWidth().testTag("docs_body_input"),
            )
            Spacer(Modifier.height(14.dp))
            Button(
              onClick = { onSaveDoc(editingDocId, titleText, contentText) { isEditorOpen = false } },
              modifier = Modifier.fillMaxWidth().height(48.dp),
            ) {
              Text("Save to Zentro Cloud")
            }
          }
        } else {
          if (docs.isEmpty()) {
            WorkspaceEmptyState(
              icon = Icons.Rounded.Description,
              title = "No documents yet",
              subtitle = "Tap + to write and sync your first Zentro Doc.",
            )
          } else {
            LazyColumn(
              contentPadding = PaddingValues(16.dp, 16.dp, 16.dp, 88.dp),
              verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
              items(docs, key = { it.id }) { doc ->
                Surface(
                  onClick = { openExistingDoc(doc) },
                  shape = RoundedCornerShape(16.dp),
                  color = MaterialTheme.colorScheme.surface,
                  border = BorderStroke(1.dp, extended.outlineSubtle),
                  modifier = Modifier.fillMaxWidth(),
                ) {
                  Row(modifier = Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Rounded.Description, contentDescription = null, tint = BrandBlue, modifier = Modifier.size(22.dp))
                    Spacer(Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                      Text(
                        doc.title.ifBlank { "Untitled Document" },
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                      )
                      Text(
                        doc.content.take(90).replace("\n", " ").ifBlank { "Tap to edit" },
                        style = MaterialTheme.typography.bodySmall,
                        color = extended.mutedText,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                      )
                    }
                    IconButton(onClick = { onDeleteDoc(doc.id) }) {
                      Icon(Icons.Outlined.Delete, contentDescription = "Delete", tint = extended.mutedText)
                    }
                  }
                }
              }
            }
          }
        }
      }

      if (!isWide && !isEditorOpen) {
        FloatingActionButton(
          onClick = ::openNewDoc,
          modifier = Modifier.align(Alignment.BottomEnd).padding(20.dp).testTag("docs_add_fab"),
        ) {
          Icon(Icons.Rounded.Add, contentDescription = "New Document")
        }
      }
    }
  }
}

// ==================== Zentro Keep (Notes) ====================
@Composable
fun ZentroKeepScreen(
  notes: List<ZentroNote>,
  onSaveNote: (noteId: String?, title: String, body: String, colorKey: String, pinned: Boolean) -> Unit,
  onTogglePin: (String, Boolean) -> Unit,
  onDeleteNote: (String) -> Unit,
  onBack: () -> Unit,
  modifier: Modifier = Modifier,
) {
  BackHandler { onBack() }
  val extended = SeeklyThemeExtras.colors
  var showDialog by remember { mutableStateOf(false) }
  var editingNote by remember { mutableStateOf<ZentroNote?>(null) }

  Box(
    modifier =
      modifier
        .fillMaxSize()
        .background(MaterialTheme.colorScheme.background)
        .statusBarsPadding()
        .navigationBarsPadding(),
  ) {
    Column(modifier = Modifier.fillMaxSize()) {
      WorkspaceTopBar(
        title = "Zentro Keep",
        subtitle = "Cloud-synced quick notes",
        icon = Icons.Rounded.Lightbulb,
        iconTint = BrandYellow,
        iconBg = extended.amberBg,
        onBack = onBack,
      )

      if (notes.isEmpty()) {
        WorkspaceEmptyState(
          icon = Icons.Rounded.Lightbulb,
          title = "No notes saved",
          subtitle = "Tap + to capture ideas, checklists, or reminders.",
        )
      } else {
        LazyVerticalGrid(
          columns = GridCells.Adaptive(minSize = 165.dp),
          contentPadding = PaddingValues(16.dp, 16.dp, 16.dp, 88.dp),
          horizontalArrangement = Arrangement.spacedBy(10.dp),
          verticalArrangement = Arrangement.spacedBy(10.dp),
          modifier = Modifier.fillMaxSize(),
        ) {
          items(notes, key = { it.id }) { note ->
            val cardBg =
              if (extended.isDark) {
                MaterialTheme.colorScheme.surfaceVariant
              } else {
                when (note.colorKey) {
                  "blue" -> extended.blueBg
                  "green" -> extended.greenBg
                  "amber" -> extended.amberBg
                  "rose" -> extended.redBg
                  else -> Color.White
                }
              }
            Surface(
              onClick = {
                editingNote = note
                showDialog = true
              },
              shape = RoundedCornerShape(16.dp),
              color = cardBg,
              border = BorderStroke(1.dp, extended.outlineSubtle),
              modifier = Modifier.fillMaxWidth(),
            ) {
              Column(modifier = Modifier.padding(14.dp)) {
                Row(verticalAlignment = Alignment.Top) {
                  Text(
                    text = note.title.ifBlank { "Note" },
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                  )
                  IconButton(
                    onClick = { onTogglePin(note.id, note.pinned) },
                  ) {
                    Icon(
                      imageVector = if (note.pinned) Icons.Rounded.PushPin else Icons.Outlined.PushPin,
                      contentDescription = "Pin",
                      tint = if (note.pinned) MaterialTheme.colorScheme.primary else extended.mutedText,
                      modifier = Modifier.size(18.dp),
                    )
                  }
                }
                Spacer(Modifier.height(4.dp))
                Text(
                  text = note.body,
                  style = MaterialTheme.typography.bodySmall,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                  maxLines = 6,
                  overflow = TextOverflow.Ellipsis,
                )
              }
            }
          }
        }
      }
    }

    FloatingActionButton(
      onClick = {
        editingNote = null
        showDialog = true
      },
      modifier = Modifier.align(Alignment.BottomEnd).padding(20.dp).testTag("keep_add_fab"),
    ) {
      Icon(Icons.Rounded.Add, contentDescription = "Add Note")
    }
  }

  if (showDialog) {
    NoteEditorDialog(
      initial = editingNote,
      onSave = { title, body, colorKey ->
        onSaveNote(editingNote?.id, title, body, colorKey, editingNote?.pinned ?: false)
        showDialog = false
      },
      onDelete = {
        editingNote?.id?.let(onDeleteNote)
        showDialog = false
      },
      onDismiss = { showDialog = false },
    )
  }
}

@Composable
private fun NoteEditorDialog(
  initial: ZentroNote?,
  onSave: (String, String, String) -> Unit,
  onDelete: () -> Unit,
  onDismiss: () -> Unit,
) {
  var title by remember(initial) { mutableStateOf(initial?.title.orEmpty()) }
  var body by remember(initial) { mutableStateOf(initial?.body.orEmpty()) }
  var colorKey by remember(initial) { mutableStateOf(initial?.colorKey ?: "white") }

  Dialog(onDismissRequest = onDismiss) {
    Surface(
      shape = RoundedCornerShape(22.dp),
      color = MaterialTheme.colorScheme.surface,
      border = BorderStroke(1.dp, SeeklyThemeExtras.colors.outlineSubtle),
    ) {
      Column(modifier = Modifier.padding(18.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
          Text(
            text = if (initial == null) "New Note" else "Edit Note",
            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
            modifier = Modifier.weight(1f),
          )
          if (initial != null) {
            IconButton(onClick = onDelete) {
              Icon(Icons.Outlined.Delete, contentDescription = "Delete", tint = SeeklyThemeExtras.colors.redStatus)
            }
          }
          IconButton(onClick = onDismiss) {
            Icon(Icons.Rounded.Close, contentDescription = stringResource(R.string.cd_close))
          }
        }
        OutlinedTextField(
          value = title,
          onValueChange = { title = it },
          label = { Text("Title") },
          singleLine = true,
          modifier = Modifier.fillMaxWidth().testTag("keep_title_input"),
        )
        Spacer(Modifier.height(10.dp))
        OutlinedTextField(
          value = body,
          onValueChange = { body = it },
          label = { Text("Note") },
          minLines = 4,
          maxLines = 8,
          modifier = Modifier.fillMaxWidth().testTag("keep_body_input"),
        )
        Spacer(Modifier.height(12.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
          val swatches =
            listOf(
              "white" to Color(0xFFFFFFFF),
              "blue" to Color(0xFFDBEAFE),
              "green" to Color(0xFFD1FAE5),
              "amber" to Color(0xFFFEF3C7),
              "rose" to Color(0xFFFFE4E6),
            )
          swatches.forEach { (key, col) ->
            Box(
              modifier =
                Modifier.size(30.dp)
                  .clip(CircleShape)
                  .background(col)
                  .clickable { colorKey = key },
              contentAlignment = Alignment.Center,
            ) {
              if (colorKey == key) {
                Box(Modifier.size(10.dp).clip(CircleShape).background(Color(0xFF0F172A)))
              }
            }
          }
        }
        Spacer(Modifier.height(16.dp))
        Button(
          onClick = { onSave(title, body, colorKey) },
          modifier = Modifier.fillMaxWidth().height(46.dp).testTag("keep_save_button"),
        ) {
          Text("Save Note")
        }
      }
    }
  }
}

// ==================== Zentro Calendar ====================
@Composable
fun ZentroCalendarScreen(
  events: List<ZentroEvent>,
  onAddEvent: (title: String, dateIso: String, timeLabel: String, location: String) -> Unit,
  onDeleteEvent: (String) -> Unit,
  onBack: () -> Unit,
  modifier: Modifier = Modifier,
) {
  BackHandler { onBack() }
  val extended = SeeklyThemeExtras.colors
  var showAddDialog by remember { mutableStateOf(false) }

  Box(
    modifier =
      modifier
        .fillMaxSize()
        .background(MaterialTheme.colorScheme.background)
        .statusBarsPadding()
        .navigationBarsPadding(),
  ) {
    Column(modifier = Modifier.fillMaxSize()) {
      WorkspaceTopBar(
        title = "Zentro Calendar",
        subtitle = "Cloud-synced schedule & events",
        icon = Icons.Rounded.CalendarMonth,
        iconTint = BrandRed,
        iconBg = extended.redBg,
        onBack = onBack,
      )

      if (events.isEmpty()) {
        WorkspaceEmptyState(
          icon = Icons.Rounded.CalendarMonth,
          title = "No upcoming events",
          subtitle = "Tap + to schedule meetings, deadlines, or reminders.",
        )
      } else {
        LazyColumn(
          contentPadding = PaddingValues(16.dp, 16.dp, 16.dp, 88.dp),
          verticalArrangement = Arrangement.spacedBy(10.dp),
          horizontalAlignment = Alignment.CenterHorizontally,
        ) {
          items(events, key = { it.id }) { event ->
            Surface(
              shape = RoundedCornerShape(16.dp),
              color = MaterialTheme.colorScheme.surface,
              border = BorderStroke(1.dp, extended.outlineSubtle),
              modifier = Modifier.fillMaxWidth().widthIn(max = 720.dp),
            ) {
              Row(
                modifier = Modifier.padding(14.dp),
                verticalAlignment = Alignment.CenterVertically,
              ) {
                Surface(
                  shape = RoundedCornerShape(12.dp),
                  color = extended.redBg,
                  modifier = Modifier.width(66.dp),
                ) {
                  Column(
                    modifier = Modifier.padding(vertical = 8.dp, horizontal = 4.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                  ) {
                    Text(
                      text = event.dateIso.takeLast(2),
                      style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                      color = BrandRed,
                    )
                    Text(
                      text = event.dateIso.take(7),
                      style = MaterialTheme.typography.labelSmall,
                      color = BrandRed,
                      maxLines = 1,
                    )
                  }
                }
                Spacer(Modifier.width(14.dp))
                Column(modifier = Modifier.weight(1f)) {
                  Text(
                    text = event.title,
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                    color = MaterialTheme.colorScheme.onSurface,
                  )
                  Spacer(Modifier.height(3.dp))
                  Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Rounded.Schedule, contentDescription = null, tint = extended.mutedText, modifier = Modifier.size(14.dp))
                    Spacer(Modifier.width(4.dp))
                    Text(event.timeLabel, style = MaterialTheme.typography.bodySmall, color = extended.mutedText)
                    if (event.location.isNotBlank()) {
                      Spacer(Modifier.width(10.dp))
                      Icon(Icons.Rounded.LocationOn, contentDescription = null, tint = extended.mutedText, modifier = Modifier.size(14.dp))
                      Spacer(Modifier.width(2.dp))
                      Text(event.location, style = MaterialTheme.typography.bodySmall, color = extended.mutedText, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                  }
                }
                IconButton(onClick = { onDeleteEvent(event.id) }) {
                  Icon(Icons.Outlined.Delete, contentDescription = "Delete", tint = extended.mutedText)
                }
              }
            }
          }
        }
      }
    }

    FloatingActionButton(
      onClick = { showAddDialog = true },
      modifier = Modifier.align(Alignment.BottomEnd).padding(20.dp).testTag("calendar_add_fab"),
    ) {
      Icon(Icons.Rounded.Add, contentDescription = "Add Event")
    }
  }

  if (showAddDialog) {
    val today = remember { SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date()) }
    var title by remember { mutableStateOf("") }
    var dateIso by remember { mutableStateOf(today) }
    var timeLabel by remember { mutableStateOf("10:00 AM") }
    var location by remember { mutableStateOf("") }

    Dialog(onDismissRequest = { showAddDialog = false }) {
      Surface(
        shape = RoundedCornerShape(22.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, extended.outlineSubtle),
      ) {
        Column(modifier = Modifier.padding(18.dp)) {
          Text("New Event", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold))
          Spacer(Modifier.height(12.dp))
          OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Event title") }, singleLine = true, modifier = Modifier.fillMaxWidth().testTag("calendar_title_input"))
          Spacer(Modifier.height(8.dp))
          OutlinedTextField(value = dateIso, onValueChange = { dateIso = it }, label = { Text("Date (YYYY-MM-DD)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
          Spacer(Modifier.height(8.dp))
          OutlinedTextField(value = timeLabel, onValueChange = { timeLabel = it }, label = { Text("Time (e.g. 10:00 AM)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
          Spacer(Modifier.height(8.dp))
          OutlinedTextField(value = location, onValueChange = { location = it }, label = { Text("Location (optional)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
          Spacer(Modifier.height(16.dp))
          Button(
            onClick = {
              onAddEvent(title, dateIso, timeLabel, location)
              showAddDialog = false
            },
            modifier = Modifier.fillMaxWidth().height(46.dp).testTag("calendar_save_button"),
          ) {
            Text("Add Event")
          }
        }
      }
    }
  }
}

@Composable
private fun WorkspaceEmptyState(
  icon: ImageVector,
  title: String,
  subtitle: String,
) {
  Column(
    modifier = Modifier.fillMaxSize().padding(32.dp),
    horizontalAlignment = Alignment.CenterHorizontally,
    verticalArrangement = Arrangement.Center,
  ) {
    Box(
      modifier = Modifier.size(60.dp).clip(CircleShape).background(MaterialTheme.colorScheme.surfaceVariant),
      contentAlignment = Alignment.Center,
    ) {
      Icon(icon, contentDescription = null, tint = SeeklyThemeExtras.colors.mutedText, modifier = Modifier.size(28.dp))
    }
    Spacer(Modifier.height(14.dp))
    Text(title, style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold), color = MaterialTheme.colorScheme.onSurface)
    Spacer(Modifier.height(4.dp))
    Text(subtitle, style = MaterialTheme.typography.bodySmall, color = SeeklyThemeExtras.colors.mutedText)
  }
}
