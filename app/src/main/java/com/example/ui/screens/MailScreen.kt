package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.automirrored.rounded.Reply
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Drafts
import androidx.compose.material.icons.outlined.Inbox
import androidx.compose.material.icons.outlined.MarkEmailUnread
import androidx.compose.material.icons.outlined.StarOutline
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteForever
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Mail
import androidx.compose.material.icons.rounded.PersonAdd
import androidx.compose.material.icons.rounded.RestoreFromTrash
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material3.Button
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.R
import com.example.data.local.EmailAccountEntity
import com.example.data.local.EmailMessageEntity
import com.example.data.mail.MailAuthHelper
import com.example.data.model.MailFolder
import com.example.ui.theme.BrandBlue
import com.example.ui.theme.BrandRed
import com.example.ui.theme.BrandYellow
import com.example.ui.theme.SeeklyThemeExtras
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun MailScreen(
  accounts: List<EmailAccountEntity>,
  activeAccount: EmailAccountEntity?,
  emails: List<EmailMessageEntity>,
  mailError: String?,
  onClearError: () -> Unit,
  onCreateAccount: (username: String, displayName: String, password: String) -> Unit,
  onSignIn: (email: String, password: String) -> Unit,
  onSwitchAccount: (String) -> Unit,
  onSignOut: () -> Unit,
  onSendEmail: (to: String, subject: String, body: String, draftId: Long?) -> Unit,
  onSaveDraft: (to: String, subject: String, body: String, draftId: Long) -> Unit,
  onSetRead: (Long, Boolean) -> Unit,
  onToggleStar: (Long, Boolean) -> Unit,
  onMoveToTrash: (Long) -> Unit,
  onRestoreToInbox: (Long) -> Unit,
  onDeletePermanently: (Long) -> Unit,
  onBack: () -> Unit,
  modifier: Modifier = Modifier,
) {
  var selectedEmailId by remember { mutableStateOf<Long?>(null) }

  BackHandler {
    if (selectedEmailId != null) {
      selectedEmailId = null
    } else {
      onBack()
    }
  }

  if (activeAccount == null) {
    MailAuthScreen(
      accounts = accounts,
      error = mailError,
      onClearError = onClearError,
      onCreateAccount = onCreateAccount,
      onSignIn = onSignIn,
      onBack = onBack,
      modifier = modifier,
    )
    return
  }

  val extended = SeeklyThemeExtras.colors
  var activeFolder by remember { mutableStateOf(MailFolder.INBOX) }
  var searchQuery by remember { mutableStateOf("") }
  var showCompose by remember { mutableStateOf(false) }
  var composeTo by remember { mutableStateOf("") }
  var composeSubject by remember { mutableStateOf("") }
  var composeBody by remember { mutableStateOf("") }
  var composeDraftId by remember { mutableStateOf<Long?>(null) }
  var showAccountMenu by remember { mutableStateOf(false) }

  val filteredEmails =
    remember(emails, activeFolder, searchQuery) {
      val byFolder =
        when (activeFolder) {
          MailFolder.INBOX -> emails.filter { it.folder == "INBOX" }
          MailFolder.SENT -> emails.filter { it.folder == "SENT" }
          MailFolder.DRAFTS -> emails.filter { it.folder == "DRAFTS" }
          MailFolder.TRASH -> emails.filter { it.folder == "TRASH" }
          MailFolder.STARRED -> emails.filter { it.isStarred && it.folder != "TRASH" }
        }
      if (searchQuery.isBlank()) byFolder
      else {
        val q = searchQuery.trim().lowercase()
        byFolder.filter {
          it.subject.lowercase().contains(q) ||
            it.fromEmail.lowercase().contains(q) ||
            it.fromName.lowercase().contains(q) ||
            it.toEmail.lowercase().contains(q) ||
            it.body.lowercase().contains(q)
        }
      }
    }

  val unreadInboxCount = remember(emails) { emails.count { it.folder == "INBOX" && !it.isRead } }
  val selectedEmail = remember(emails, selectedEmailId) { emails.find { it.id == selectedEmailId } }

  fun openCompose(to: String = "", subject: String = "", body: String = "", draftId: Long? = null) {
    composeTo = to
    composeSubject = subject
    composeBody = body
    composeDraftId = draftId
    onClearError()
    showCompose = true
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
        // ---- Top Mail Bar ----
        Row(
          modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 8.dp),
          verticalAlignment = Alignment.CenterVertically,
        ) {
          IconButton(onClick = onBack, modifier = Modifier.testTag("mail_back_button")) {
            Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = stringResource(R.string.cd_back))
          }
          Icon(
            imageVector = Icons.Rounded.Mail,
            contentDescription = null,
            tint = BrandRed,
            modifier = Modifier.size(22.dp),
          )
          Spacer(Modifier.width(8.dp))
          Text(
            text = stringResource(R.string.mail_title),
            style = MaterialTheme.typography.titleLarge,
            color = MaterialTheme.colorScheme.onSurface,
          )
          Spacer(Modifier.width(12.dp))
          OutlinedTextField(
            value = searchQuery,
            onValueChange = { searchQuery = it },
            placeholder = { Text("Search mail…", maxLines = 1) },
            leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null, modifier = Modifier.size(18.dp)) },
            singleLine = true,
            shape = RoundedCornerShape(24.dp),
            modifier = Modifier.weight(1f).widthIn(max = 420.dp),
          )
          Spacer(Modifier.width(6.dp))
          Box {
            Surface(
              onClick = { showAccountMenu = true },
              shape = CircleShape,
              color = BrandBlue,
              modifier = Modifier.size(38.dp).testTag("mail_account_chip"),
            ) {
              Box(contentAlignment = Alignment.Center) {
                Text(
                  text = activeAccount.displayName.firstOrNull()?.uppercaseChar()?.toString() ?: "M",
                  style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                  color = Color.White,
                )
              }
            }
            DropdownMenu(expanded = showAccountMenu, onDismissRequest = { showAccountMenu = false }) {
              Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)) {
                Text(activeAccount.displayName, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold))
                Text(activeAccount.email, style = MaterialTheme.typography.bodySmall, color = extended.mutedText)
              }
              HorizontalDivider()
              accounts.filter { it.email != activeAccount.email }.forEach { other ->
                DropdownMenuItem(
                  text = { Text(other.email) },
                  leadingIcon = { Icon(Icons.Rounded.PersonAdd, contentDescription = null) },
                  onClick = {
                    showAccountMenu = false
                    selectedEmailId = null
                    onSwitchAccount(other.email)
                  },
                )
              }
              DropdownMenuItem(
                text = { Text("Sign out / Add account") },
                leadingIcon = { Icon(Icons.AutoMirrored.Rounded.Logout, contentDescription = null) },
                onClick = {
                  showAccountMenu = false
                  selectedEmailId = null
                  onSignOut()
                },
              )
            }
          }
        }

        HorizontalDivider(color = extended.outlineSubtle)

        if (isWide) {
          // ---- Laptop / Desktop 3-Pane Gmail Layout ----
          Row(modifier = Modifier.weight(1f).fillMaxWidth()) {
            // Left Folder Sidebar
            Column(
              modifier =
                Modifier.width(210.dp)
                  .fillMaxHeight()
                  .background(MaterialTheme.colorScheme.surfaceVariant)
                  .padding(12.dp),
              verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
              Button(
                onClick = { openCompose() },
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth().height(48.dp).testTag("mail_compose_desktop_button"),
              ) {
                Icon(Icons.Rounded.Edit, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text(stringResource(R.string.mail_compose))
              }
              Spacer(Modifier.height(10.dp))
              MailFolder.entries.forEach { folder ->
                val count = if (folder == MailFolder.INBOX) unreadInboxCount else 0
                FolderNavRow(
                  folder = folder,
                  selected = activeFolder == folder,
                  badgeCount = count,
                  onClick = {
                    activeFolder = folder
                    selectedEmailId = null
                  },
                )
              }
            }

            // Middle Thread List
            LazyColumn(
              modifier = Modifier.width(320.dp).fillMaxHeight(),
              contentPadding = PaddingValues(vertical = 8.dp),
            ) {
              if (filteredEmails.isEmpty()) {
                item {
                  EmptyMailNotice(activeFolder)
                }
              } else {
                items(filteredEmails, key = { it.id }) { mail ->
                  EmailRow(
                    mail = mail,
                    selected = mail.id == selectedEmailId,
                    onClick = {
                      if (mail.folder == "DRAFTS") {
                        openCompose(mail.toEmail, mail.subject, mail.body, mail.id)
                      } else {
                        selectedEmailId = mail.id
                        if (!mail.isRead) onSetRead(mail.id, true)
                      }
                    },
                    onToggleStar = { onToggleStar(mail.id, mail.isStarred) },
                  )
                  HorizontalDivider(color = extended.outlineSubtle)
                }
              }
            }

            Box(modifier = Modifier.width(1.dp).fillMaxHeight().background(extended.outlineSubtle))

            // Right Reader Pane
            Box(modifier = Modifier.weight(1f).fillMaxHeight()) {
              if (selectedEmail != null) {
                EmailReaderPane(
                  mail = selectedEmail,
                  onBack = null,
                  onReply = {
                    openCompose(
                      to = selectedEmail.fromEmail,
                      subject = if (selectedEmail.subject.startsWith("Re:", true)) selectedEmail.subject else "Re: ${selectedEmail.subject}",
                      body = "\n\n--- On ${formatMailTime(selectedEmail.timestamp)}, ${selectedEmail.fromEmail} wrote: ---\n${selectedEmail.body}",
                    )
                  },
                  onToggleStar = { onToggleStar(selectedEmail.id, selectedEmail.isStarred) },
                  onMarkUnread = { onSetRead(selectedEmail.id, false) },
                  onMoveToTrash = {
                    onMoveToTrash(selectedEmail.id)
                    selectedEmailId = null
                  },
                  onRestore = {
                    onRestoreToInbox(selectedEmail.id)
                    selectedEmailId = null
                  },
                  onDeleteForever = {
                    onDeletePermanently(selectedEmail.id)
                    selectedEmailId = null
                  },
                )
              } else {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                  Text(
                    text = "Select a message to read",
                    style = MaterialTheme.typography.bodyLarge,
                    color = extended.mutedText,
                  )
                }
              }
            }
          }
        } else {
          // ---- Mobile Stacked Gmail Layout ----
          if (selectedEmail != null) {
            EmailReaderPane(
              mail = selectedEmail,
              onBack = { selectedEmailId = null },
              onReply = {
                openCompose(
                  to = selectedEmail.fromEmail,
                  subject = if (selectedEmail.subject.startsWith("Re:", true)) selectedEmail.subject else "Re: ${selectedEmail.subject}",
                  body = "\n\n--- ${selectedEmail.fromEmail} wrote: ---\n${selectedEmail.body}",
                )
              },
              onToggleStar = { onToggleStar(selectedEmail.id, selectedEmail.isStarred) },
              onMarkUnread = {
                onSetRead(selectedEmail.id, false)
                selectedEmailId = null
              },
              onMoveToTrash = {
                onMoveToTrash(selectedEmail.id)
                selectedEmailId = null
              },
              onRestore = {
                onRestoreToInbox(selectedEmail.id)
                selectedEmailId = null
              },
              onDeleteForever = {
                onDeletePermanently(selectedEmail.id)
                selectedEmailId = null
              },
            )
          } else {
            Row(
              modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(horizontal = 12.dp, vertical = 10.dp),
              horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
              MailFolder.entries.forEach { folder ->
                val selected = activeFolder == folder
                val badge = if (folder == MailFolder.INBOX && unreadInboxCount > 0) " ($unreadInboxCount)" else ""
                Surface(
                  onClick = { activeFolder = folder },
                  shape = RoundedCornerShape(20.dp),
                  color = if (selected) extended.blueBg else MaterialTheme.colorScheme.surfaceVariant,
                  border = BorderStroke(1.dp, if (selected) MaterialTheme.colorScheme.primary else extended.outlineSubtle),
                ) {
                  Text(
                    text = "${folder.label}$badge",
                    style = MaterialTheme.typography.labelLarge,
                    color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                  )
                }
              }
            }

            LazyColumn(
              modifier = Modifier.weight(1f).fillMaxWidth(),
              contentPadding = PaddingValues(bottom = 88.dp),
            ) {
              if (filteredEmails.isEmpty()) {
                item { EmptyMailNotice(activeFolder) }
              } else {
                items(filteredEmails, key = { it.id }) { mail ->
                  EmailRow(
                    mail = mail,
                    selected = false,
                    onClick = {
                      if (mail.folder == "DRAFTS") {
                        openCompose(mail.toEmail, mail.subject, mail.body, mail.id)
                      } else {
                        selectedEmailId = mail.id
                        if (!mail.isRead) onSetRead(mail.id, true)
                      }
                    },
                    onToggleStar = { onToggleStar(mail.id, mail.isStarred) },
                  )
                  HorizontalDivider(color = extended.outlineSubtle)
                }
              }
            }
          }
        }
      }

      if (!isWide && selectedEmail == null) {
        ExtendedFloatingActionButton(
          onClick = { openCompose() },
          icon = { Icon(Icons.Rounded.Edit, contentDescription = null) },
          text = { Text(stringResource(R.string.mail_compose)) },
          modifier = Modifier.align(Alignment.BottomEnd).padding(18.dp).testTag("mail_compose_fab"),
        )
      }
    }
  }

  if (showCompose) {
    ComposeEmailDialog(
      fromEmail = activeAccount.email,
      to = composeTo,
      subject = composeSubject,
      body = composeBody,
      error = mailError,
      onToChange = { composeTo = it },
      onSubjectChange = { composeSubject = it },
      onBodyChange = { composeBody = it },
      onSaveDraft = {
        onSaveDraft(composeTo, composeSubject, composeBody, composeDraftId ?: 0L)
        showCompose = false
      },
      onSend = {
        if (composeTo.trim().isNotEmpty()) {
          onSendEmail(composeTo, composeSubject, composeBody, composeDraftId)
          showCompose = false
        }
      },
      onDismiss = { showCompose = false },
    )
  }
}

@Composable
private fun MailAuthScreen(
  accounts: List<EmailAccountEntity>,
  error: String?,
  onClearError: () -> Unit,
  onCreateAccount: (String, String, String) -> Unit,
  onSignIn: (String, String) -> Unit,
  onBack: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val extended = SeeklyThemeExtras.colors
  var isCreateMode by remember { mutableStateOf(true) }
  var displayName by remember { mutableStateOf("") }
  var username by remember { mutableStateOf("") }
  var password by remember { mutableStateOf("") }

  Column(
    modifier =
      modifier
        .fillMaxSize()
        .background(MaterialTheme.colorScheme.background)
        .statusBarsPadding()
        .navigationBarsPadding(),
  ) {
    Row(
      modifier = Modifier.fillMaxWidth().padding(8.dp),
      verticalAlignment = Alignment.CenterVertically,
    ) {
      IconButton(onClick = onBack) {
        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = stringResource(R.string.cd_back))
      }
      Text(stringResource(R.string.mail_title), style = MaterialTheme.typography.titleLarge)
    }

    Column(
      modifier =
        Modifier.fillMaxSize()
          .verticalScroll(rememberScrollState())
          .padding(horizontal = 24.dp, vertical = 16.dp),
      horizontalAlignment = Alignment.CenterHorizontally,
    ) {
      Surface(
        shape = RoundedCornerShape(24.dp),
        color = MaterialTheme.colorScheme.surfaceVariant,
        border = BorderStroke(1.dp, extended.outlineSubtle),
        modifier = Modifier.fillMaxWidth().widthIn(max = 460.dp),
      ) {
        Column(modifier = Modifier.padding(24.dp), horizontalAlignment = Alignment.CenterHorizontally) {
          Box(
            modifier = Modifier.size(56.dp).clip(CircleShape).background(extended.redBg),
            contentAlignment = Alignment.Center,
          ) {
            Icon(Icons.Rounded.Mail, contentDescription = null, tint = BrandRed, modifier = Modifier.size(28.dp))
          }
          Spacer(Modifier.height(14.dp))
          Text(
            text = if (isCreateMode) "Create your Zentro Mail" else "Sign in to Zentro Mail",
            style = MaterialTheme.typography.headlineMedium,
            color = MaterialTheme.colorScheme.onSurface,
          )
          Spacer(Modifier.height(4.dp))
          Text(
            text = "Private on-device mailbox (@${MailAuthHelper.MAIL_DOMAIN})",
            style = MaterialTheme.typography.bodySmall,
            color = extended.mutedText,
          )

          Spacer(Modifier.height(18.dp))

          // Mode switch pills
          Row(
            modifier =
              Modifier.fillMaxWidth()
                .clip(RoundedCornerShape(12.dp))
                .background(MaterialTheme.colorScheme.surface)
                .padding(4.dp),
          ) {
            listOf("Create Email" to true, "Sign In" to false).forEach { (label, mode) ->
              val sel = isCreateMode == mode
              Surface(
                onClick = {
                  isCreateMode = mode
                  onClearError()
                },
                shape = RoundedCornerShape(10.dp),
                color = if (sel) extended.blueBg else Color.Transparent,
                modifier = Modifier.weight(1f),
              ) {
                Box(modifier = Modifier.padding(vertical = 10.dp), contentAlignment = Alignment.Center) {
                  Text(
                    text = label,
                    style = MaterialTheme.typography.labelLarge,
                    color = if (sel) MaterialTheme.colorScheme.primary else extended.mutedText,
                  )
                }
              }
            }
          }

          Spacer(Modifier.height(16.dp))

          if (isCreateMode) {
            OutlinedTextField(
              value = displayName,
              onValueChange = {
                displayName = it
                onClearError()
              },
              label = { Text("Your name") },
              singleLine = true,
              modifier = Modifier.fillMaxWidth().testTag("mail_name_input"),
            )
            Spacer(Modifier.height(10.dp))
          }

          OutlinedTextField(
            value = username,
            onValueChange = {
              username = it
              onClearError()
            },
            label = { Text(if (isCreateMode) "Choose username" else "Email or username") },
            suffix = {
              if (!username.contains('@')) {
                Text("@${MailAuthHelper.MAIL_DOMAIN}", style = MaterialTheme.typography.bodySmall, color = extended.mutedText)
              }
            },
            singleLine = true,
            modifier = Modifier.fillMaxWidth().testTag("mail_username_input"),
          )
          Spacer(Modifier.height(10.dp))

          OutlinedTextField(
            value = password,
            onValueChange = {
              password = it
              onClearError()
            },
            label = { Text("Password") },
            leadingIcon = { Icon(Icons.Rounded.Lock, contentDescription = null, modifier = Modifier.size(18.dp)) },
            visualTransformation = PasswordVisualTransformation(),
            singleLine = true,
            modifier = Modifier.fillMaxWidth().testTag("mail_password_input"),
          )

          if (!error.isNullOrBlank()) {
            Spacer(Modifier.height(10.dp))
            Text(
              text = error,
              style = MaterialTheme.typography.bodySmall,
              color = extended.redStatus,
              modifier = Modifier.fillMaxWidth(),
            )
          }

          Spacer(Modifier.height(18.dp))

          Button(
            onClick = {
              if (isCreateMode) {
                onCreateAccount(username, displayName, password)
              } else {
                onSignIn(username, password)
              }
            },
            modifier = Modifier.fillMaxWidth().height(48.dp).testTag("mail_submit_button"),
          ) {
            Icon(
              imageVector = if (isCreateMode) Icons.Rounded.Add else Icons.Rounded.Mail,
              contentDescription = null,
              modifier = Modifier.size(18.dp),
            )
            Spacer(Modifier.width(8.dp))
            Text(if (isCreateMode) "Create @zentro.mail" else "Open Inbox")
          }

          if (accounts.isNotEmpty() && !isCreateMode) {
            Spacer(Modifier.height(18.dp))
            Text(
              text = "Accounts on this device",
              style = MaterialTheme.typography.labelMedium,
              color = extended.mutedText,
              modifier = Modifier.fillMaxWidth(),
            )
            Spacer(Modifier.height(8.dp))
            accounts.forEach { acc ->
              Surface(
                onClick = {
                  username = acc.email
                  onClearError()
                },
                shape = RoundedCornerShape(10.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, extended.outlineSubtle),
                modifier = Modifier.fillMaxWidth().padding(vertical = 3.dp),
              ) {
                Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                  Text(acc.email, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.primary)
                }
              }
            }
          }
        }
      }
    }
  }
}

@Composable
private fun FolderNavRow(
  folder: MailFolder,
  selected: Boolean,
  badgeCount: Int,
  onClick: () -> Unit,
) {
  val icon: ImageVector =
    when (folder) {
      MailFolder.INBOX -> Icons.Outlined.Inbox
      MailFolder.STARRED -> Icons.Outlined.StarOutline
      MailFolder.SENT -> Icons.AutoMirrored.Rounded.Send
      MailFolder.DRAFTS -> Icons.Outlined.Drafts
      MailFolder.TRASH -> Icons.Outlined.Delete
    }
  val extended = SeeklyThemeExtras.colors
  Row(
    modifier =
      Modifier.fillMaxWidth()
        .clip(RoundedCornerShape(24.dp))
        .background(if (selected) extended.blueBg else Color.Transparent)
        .clickable(onClick = onClick)
        .padding(horizontal = 14.dp, vertical = 10.dp),
    verticalAlignment = Alignment.CenterVertically,
  ) {
    Icon(
      imageVector = icon,
      contentDescription = null,
      tint = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
      modifier = Modifier.size(19.dp),
    )
    Spacer(Modifier.width(12.dp))
    Text(
      text = folder.label,
      style =
        MaterialTheme.typography.labelLarge.copy(
          fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
        ),
      color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
      modifier = Modifier.weight(1f),
    )
    if (badgeCount > 0) {
      Text(
        text = badgeCount.toString(),
        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
        color = MaterialTheme.colorScheme.primary,
      )
    }
  }
}

@Composable
private fun EmailRow(
  mail: EmailMessageEntity,
  selected: Boolean,
  onClick: () -> Unit,
  onToggleStar: () -> Unit,
) {
  val extended = SeeklyThemeExtras.colors
  val weight = if (mail.isRead) FontWeight.Normal else FontWeight.Bold
  Row(
    modifier =
      Modifier.fillMaxWidth()
        .background(
          when {
            selected -> extended.blueBg.copy(alpha = 0.7f)
            !mail.isRead -> MaterialTheme.colorScheme.surface
            else -> MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)
          }
        )
        .clickable(onClick = onClick)
        .padding(start = 14.dp, end = 4.dp, top = 10.dp, bottom = 10.dp),
    verticalAlignment = Alignment.Top,
  ) {
    Box(
      modifier = Modifier.size(38.dp).clip(CircleShape).background(if (mail.isRead) extended.outlineSubtle else extended.blueBg),
      contentAlignment = Alignment.Center,
    ) {
      Text(
        text = (if (mail.folder == "SENT") mail.toEmail else mail.fromName).firstOrNull()?.uppercaseChar()?.toString() ?: "M",
        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
        color = MaterialTheme.colorScheme.primary,
      )
    }
    Spacer(Modifier.width(12.dp))
    Column(modifier = Modifier.weight(1f)) {
      Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        Text(
          text = if (mail.folder == "SENT") "To: ${mail.toEmail}" else mail.fromName,
          style = MaterialTheme.typography.bodyMedium.copy(fontWeight = weight),
          color = MaterialTheme.colorScheme.onSurface,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
          modifier = Modifier.weight(1f),
        )
        Text(
          text = formatMailTime(mail.timestamp),
          style = MaterialTheme.typography.labelSmall,
          color = if (!mail.isRead) MaterialTheme.colorScheme.primary else extended.mutedText,
        )
      }
      Text(
        text = mail.subject,
        style = MaterialTheme.typography.bodyMedium.copy(fontWeight = weight),
        color = MaterialTheme.colorScheme.onSurface,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
      )
      Text(
        text = mail.body.replace("\n", " "),
        style = MaterialTheme.typography.bodySmall,
        color = extended.mutedText,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
      )
    }
    IconButton(onClick = onToggleStar) {
      Icon(
        imageVector = if (mail.isStarred) Icons.Rounded.Star else Icons.Outlined.StarOutline,
        contentDescription = "Star",
        tint = if (mail.isStarred) BrandYellow else extended.mutedText,
        modifier = Modifier.size(20.dp),
      )
    }
  }
}

@Composable
private fun EmailReaderPane(
  mail: EmailMessageEntity,
  onBack: (() -> Unit)?,
  onReply: () -> Unit,
  onToggleStar: () -> Unit,
  onMarkUnread: () -> Unit,
  onMoveToTrash: () -> Unit,
  onRestore: () -> Unit,
  onDeleteForever: () -> Unit,
) {
  val extended = SeeklyThemeExtras.colors
  Column(modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp)) {
    Row(verticalAlignment = Alignment.CenterVertically) {
      if (onBack != null) {
        IconButton(onClick = onBack) {
          Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = stringResource(R.string.cd_back))
        }
      }
      Spacer(Modifier.weight(1f))
      IconButton(onClick = onToggleStar) {
        Icon(
          imageVector = if (mail.isStarred) Icons.Rounded.Star else Icons.Outlined.StarOutline,
          contentDescription = "Star",
          tint = if (mail.isStarred) BrandYellow else extended.mutedText,
        )
      }
      IconButton(onClick = onMarkUnread) {
        Icon(Icons.Outlined.MarkEmailUnread, contentDescription = "Mark unread", tint = extended.mutedText)
      }
      if (mail.folder == "TRASH") {
        IconButton(onClick = onRestore) {
          Icon(Icons.Rounded.RestoreFromTrash, contentDescription = "Restore", tint = MaterialTheme.colorScheme.primary)
        }
        IconButton(onClick = onDeleteForever) {
          Icon(Icons.Rounded.DeleteForever, contentDescription = "Delete permanently", tint = extended.redStatus)
        }
      } else {
        IconButton(onClick = onMoveToTrash) {
          Icon(Icons.Outlined.Delete, contentDescription = "Move to Trash", tint = extended.mutedText)
        }
      }
    }
    Text(
      text = mail.subject,
      style = MaterialTheme.typography.headlineMedium.copy(fontSize = 22.sp),
      color = MaterialTheme.colorScheme.onSurface,
    )
    Spacer(Modifier.height(12.dp))
    Row(verticalAlignment = Alignment.CenterVertically) {
      Box(
        modifier = Modifier.size(40.dp).clip(CircleShape).background(extended.blueBg),
        contentAlignment = Alignment.Center,
      ) {
        Text(
          text = mail.fromName.firstOrNull()?.uppercaseChar()?.toString() ?: "M",
          style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
          color = MaterialTheme.colorScheme.primary,
        )
      }
      Spacer(Modifier.width(12.dp))
      Column(modifier = Modifier.weight(1f)) {
        Text(mail.fromName, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold))
        Text(
          text = "${mail.fromEmail} → ${mail.toEmail}",
          style = MaterialTheme.typography.bodySmall,
          color = extended.mutedText,
        )
      }
      Text(
        text = formatMailTime(mail.timestamp),
        style = MaterialTheme.typography.labelSmall,
        color = extended.mutedText,
      )
    }
    Spacer(Modifier.height(20.dp))
    HorizontalDivider(color = extended.outlineSubtle)
    Spacer(Modifier.height(18.dp))
    Text(
      text = mail.body,
      style = MaterialTheme.typography.bodyLarge,
      color = MaterialTheme.colorScheme.onSurface,
    )
    Spacer(Modifier.height(28.dp))
    OutlinedButton(onClick = onReply) {
      Icon(Icons.AutoMirrored.Rounded.Reply, contentDescription = null, modifier = Modifier.size(18.dp))
      Spacer(Modifier.width(6.dp))
      Text("Reply")
    }
  }
}

@Composable
private fun ComposeEmailDialog(
  fromEmail: String,
  to: String,
  subject: String,
  body: String,
  error: String?,
  onToChange: (String) -> Unit,
  onSubjectChange: (String) -> Unit,
  onBodyChange: (String) -> Unit,
  onSaveDraft: () -> Unit,
  onSend: () -> Unit,
  onDismiss: () -> Unit,
) {
  val extended = SeeklyThemeExtras.colors
  Dialog(
    onDismissRequest = onDismiss,
    properties = DialogProperties(usePlatformDefaultWidth = false),
  ) {
    Surface(
      shape = RoundedCornerShape(20.dp),
      color = MaterialTheme.colorScheme.surface,
      border = BorderStroke(1.dp, extended.outlineSubtle),
      modifier = Modifier.fillMaxWidth().padding(16.dp).widthIn(max = 560.dp),
    ) {
      Column(modifier = Modifier.padding(18.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
          Text("New Message", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold), modifier = Modifier.weight(1f))
          TextButton(onClick = onSaveDraft) { Text("Save draft") }
          IconButton(onClick = onDismiss) {
            Icon(Icons.Rounded.Close, contentDescription = stringResource(R.string.cd_close))
          }
        }
        Text("From: $fromEmail", style = MaterialTheme.typography.bodySmall, color = extended.mutedText)
        Spacer(Modifier.height(8.dp))
        OutlinedTextField(
          value = to,
          onValueChange = onToChange,
          label = { Text("To (e.g. alex@zentro.mail)") },
          singleLine = true,
          modifier = Modifier.fillMaxWidth().testTag("compose_to_input"),
        )
        Spacer(Modifier.height(8.dp))
        OutlinedTextField(
          value = subject,
          onValueChange = onSubjectChange,
          label = { Text("Subject") },
          singleLine = true,
          modifier = Modifier.fillMaxWidth().testTag("compose_subject_input"),
        )
        Spacer(Modifier.height(8.dp))
        OutlinedTextField(
          value = body,
          onValueChange = onBodyChange,
          label = { Text("Message") },
          minLines = 5,
          maxLines = 9,
          modifier = Modifier.fillMaxWidth().testTag("compose_body_input"),
        )
        if (!error.isNullOrBlank()) {
          Spacer(Modifier.height(6.dp))
          Text(error, style = MaterialTheme.typography.bodySmall, color = extended.redStatus)
        }
        Spacer(Modifier.height(14.dp))
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
          Button(onClick = onSend, modifier = Modifier.testTag("compose_send_button")) {
            Icon(Icons.AutoMirrored.Rounded.Send, contentDescription = null, modifier = Modifier.size(16.dp))
            Spacer(Modifier.width(8.dp))
            Text("Send")
          }
        }
      }
    }
  }
}

@Composable
private fun EmptyMailNotice(folder: MailFolder) {
  Column(
    modifier = Modifier.fillMaxWidth().padding(vertical = 48.dp, horizontal = 20.dp),
    horizontalAlignment = Alignment.CenterHorizontally,
  ) {
    Icon(
      imageVector = Icons.Rounded.Mail,
      contentDescription = null,
      tint = SeeklyThemeExtras.colors.mutedText,
      modifier = Modifier.size(32.dp),
    )
    Spacer(Modifier.height(8.dp))
    Text(
      text = "No messages in ${folder.label}",
      style = MaterialTheme.typography.bodyMedium,
      color = SeeklyThemeExtras.colors.mutedText,
    )
  }
}

private fun formatMailTime(timestampMs: Long): String {
  val fmt = SimpleDateFormat("MMM d, HH:mm", Locale.getDefault())
  return fmt.format(Date(timestampMs))
}
