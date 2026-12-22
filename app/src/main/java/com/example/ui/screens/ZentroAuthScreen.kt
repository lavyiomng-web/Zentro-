package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.CloudDone
import androidx.compose.material.icons.rounded.Mail
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Shop
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.credentials.CredentialManager
import com.example.data.auth.attemptAutoSignIn
import com.example.data.auth.onGoogleSignInClicked
import com.example.ui.components.ZentroWordmark
import com.example.ui.theme.BrandBlue
import com.example.ui.theme.BrandGreen
import com.example.ui.theme.BrandRed
import com.example.ui.theme.SeeklyThemeExtras

@Composable
fun ZentroAuthScreen(
  modifier: Modifier = Modifier,
) {
  val context = LocalContext.current
  val scope = rememberCoroutineScope()
  val credentialManager = remember(context) { CredentialManager.create(context) }
  val extended = SeeklyThemeExtras.colors

  var isLoading by remember { mutableStateOf(true) }
  var errorMessage by remember { mutableStateOf<String?>(null) }

  LaunchedEffect(Unit) {
    attemptAutoSignIn(
      context = context,
      credentialManager = credentialManager,
      onAuthSuccess = { isLoading = false },
      onUnauthenticated = { isLoading = false },
      scope = scope,
    )
  }

  Box(
    modifier =
      modifier
        .fillMaxSize()
        .background(MaterialTheme.colorScheme.background)
        .statusBarsPadding()
        .navigationBarsPadding(),
    contentAlignment = Alignment.Center,
  ) {
    Column(
      modifier =
        Modifier.fillMaxWidth()
          .widthIn(max = 460.dp)
          .verticalScroll(rememberScrollState())
          .padding(horizontal = 24.dp, vertical = 32.dp),
      horizontalAlignment = Alignment.CenterHorizontally,
    ) {
      Surface(
        shape = RoundedCornerShape(28.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, extended.outlineSubtle),
        shadowElevation = if (extended.isDark) 0.dp else 4.dp,
        modifier = Modifier.fillMaxWidth(),
      ) {
        Column(
          modifier = Modifier.padding(horizontal = 28.dp, vertical = 36.dp),
          horizontalAlignment = Alignment.CenterHorizontally,
        ) {
          ZentroWordmark(fontSize = 42.sp)
          Spacer(Modifier.height(10.dp))
          Text(
            text = "Search, Mail, Workspace & Play in one minimal white suite.",
            style = MaterialTheme.typography.bodyMedium,
            color = extended.mutedText,
            textAlign = TextAlign.Center,
          )

          Spacer(Modifier.height(26.dp))

          // Compact feature highlights
          Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(12.dp),
          ) {
            AuthFeatureRow(
              icon = Icons.Rounded.Search,
              tint = BrandBlue,
              bg = extended.blueBg,
              title = "Zentro Search & Crawler",
              subtitle = "Live web search with instant local Room indexing",
            )
            AuthFeatureRow(
              icon = Icons.Rounded.Mail,
              tint = BrandRed,
              bg = extended.redBg,
              title = "Zentro Mail",
              subtitle = "Create your private @zentro.mail address",
            )
            AuthFeatureRow(
              icon = Icons.Rounded.Apps,
              tint = BrandGreen,
              bg = extended.greenBg,
              title = "Zentro Workspace",
              subtitle = "Cloud-synced Drive, Docs, Sheets, Calendar & Keep",
            )
            AuthFeatureRow(
              icon = Icons.Rounded.Shop,
              tint = BrandBlue,
              bg = extended.blueBg,
              title = "Zentro Play",
              subtitle = "Discover Android apps & open in Google Play",
            )
          }

          Spacer(Modifier.height(28.dp))
          HorizontalDivider(color = extended.outlineSubtle)
          Spacer(Modifier.height(22.dp))

          if (!errorMessage.isNullOrBlank()) {
            Surface(
              shape = RoundedCornerShape(12.dp),
              color = extended.redBg,
              border = BorderStroke(1.dp, extended.redStatus.copy(alpha = 0.25f)),
              modifier = Modifier.fillMaxWidth().padding(bottom = 14.dp),
            ) {
              Text(
                text = errorMessage.orEmpty(),
                style = MaterialTheme.typography.bodySmall,
                color = extended.redStatus,
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
              )
            }
          }

          Button(
            onClick = {
              errorMessage = null
              isLoading = true
              onGoogleSignInClicked(
                context = context,
                credentialManager = credentialManager,
                onAuthSuccess = { isLoading = false },
                onAuthError = { msg ->
                  isLoading = false
                  errorMessage = msg
                },
                onAuthCancelled = { isLoading = false },
                scope = scope,
              )
            },
            enabled = !isLoading,
            shape = RoundedCornerShape(14.dp),
            colors =
              ButtonDefaults.buttonColors(
                containerColor = MaterialTheme.colorScheme.onBackground,
                contentColor = MaterialTheme.colorScheme.background,
              ),
            modifier = Modifier.fillMaxWidth().height(52.dp).testTag("google_sign_in_button"),
          ) {
            if (isLoading) {
              CircularProgressIndicator(
                modifier = Modifier.size(20.dp),
                strokeWidth = 2.2.dp,
                color = MaterialTheme.colorScheme.background,
              )
              Spacer(Modifier.width(10.dp))
              Text("Signing in…", style = MaterialTheme.typography.labelLarge)
            } else {
              Box(
                modifier = Modifier.size(22.dp).clip(CircleShape).background(Color.White),
                contentAlignment = Alignment.Center,
              ) {
                Text(
                  text = "G",
                  style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.ExtraBold),
                  color = BrandBlue,
                )
              }
              Spacer(Modifier.width(10.dp))
              Text(
                text = "Continue with Google",
                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
              )
            }
          }

          Spacer(Modifier.height(14.dp))
          Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
          ) {
            Icon(
              imageVector = Icons.Rounded.CloudDone,
              contentDescription = null,
              tint = extended.mutedText,
              modifier = Modifier.size(14.dp),
            )
            Text(
              text = "Your Docs, Keep & Calendar sync privately per account",
              style = MaterialTheme.typography.labelSmall,
              color = extended.mutedText,
            )
          }
        }
      }
    }
  }
}

@Composable
private fun AuthFeatureRow(
  icon: ImageVector,
  tint: Color,
  bg: Color,
  title: String,
  subtitle: String,
) {
  Row(
    modifier = Modifier.fillMaxWidth(),
    verticalAlignment = Alignment.CenterVertically,
  ) {
    Box(
      modifier = Modifier.size(40.dp).clip(RoundedCornerShape(12.dp)).background(bg),
      contentAlignment = Alignment.Center,
    ) {
      Icon(imageVector = icon, contentDescription = null, tint = tint, modifier = Modifier.size(20.dp))
    }
    Spacer(Modifier.width(12.dp))
    Column(modifier = Modifier.weight(1f)) {
      Text(
        text = title,
        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
        color = MaterialTheme.colorScheme.onSurface,
      )
      Text(
        text = subtitle,
        style = MaterialTheme.typography.bodySmall,
        color = SeeklyThemeExtras.colors.mutedText,
      )
    }
  }
}
