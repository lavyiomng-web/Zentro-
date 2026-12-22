package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.TableChart
import androidx.compose.material3.Button
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.ui.theme.BrandGreen
import com.example.ui.theme.MonoFontFamily
import com.example.ui.theme.SeeklyThemeExtras

/**
 * Interactive Zentro Sheets 8x5 grid with live =SUM(A1:A3) and =AVG(A1:A3) formula support.
 */
@Composable
fun ZentroSheetsScreen(
  onBack: () -> Unit,
  modifier: Modifier = Modifier,
) {
  BackHandler { onBack() }
  val extended = SeeklyThemeExtras.colors
  val cols = remember { listOf("A", "B", "C", "D", "E") }
  val rows = remember { (1..8).toList() }

  val cells = remember {
    mutableStateMapOf(
      "A1" to "Item",
      "B1" to "Amount",
      "A2" to "Domain",
      "B2" to "12",
      "A3" to "Hosting",
      "B3" to "25",
      "A4" to "Storage",
      "B4" to "8",
      "A5" to "Total",
      "B5" to "=SUM(B2:B4)",
      "A6" to "Average",
      "B6" to "=AVG(B2:B4)",
    )
  }

  var selectedKey by remember { mutableStateOf("B5") }
  var formulaText by remember { mutableStateOf(cells["B5"].orEmpty()) }

  fun selectCell(key: String) {
    selectedKey = key
    formulaText = cells[key].orEmpty()
  }

  Column(
    modifier =
      modifier
        .fillMaxSize()
        .background(MaterialTheme.colorScheme.background)
        .statusBarsPadding()
        .navigationBarsPadding(),
  ) {
    WorkspaceTopBar(
      title = "Zentro Sheets",
      subtitle = "Interactive grid · supports =SUM & =AVG",
      icon = Icons.Rounded.TableChart,
      iconTint = BrandGreen,
      iconBg = extended.greenBg,
      onBack = onBack,
    )

    // Formula Bar
    Row(
      modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 10.dp),
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Surface(
        shape = RoundedCornerShape(10.dp),
        color = extended.greenBg,
        modifier = Modifier.width(52.dp).height(50.dp),
      ) {
        Box(contentAlignment = Alignment.Center) {
          Text(
            text = selectedKey,
            style = MaterialTheme.typography.labelLarge.copy(fontFamily = MonoFontFamily, fontWeight = FontWeight.Bold),
            color = BrandGreen,
          )
        }
      }
      Spacer(Modifier.width(8.dp))
      OutlinedTextField(
        value = formulaText,
        onValueChange = {
          formulaText = it
          cells[selectedKey] = it
        },
        placeholder = { Text("Value or =SUM(B2:B4)") },
        singleLine = true,
        textStyle = MaterialTheme.typography.bodyMedium.copy(fontFamily = MonoFontFamily),
        modifier = Modifier.weight(1f).testTag("sheets_formula_input"),
      )
      Spacer(Modifier.width(8.dp))
      Button(
        onClick = { cells[selectedKey] = "" ; formulaText = "" },
        modifier = Modifier.height(50.dp),
      ) {
        Text("Clear")
      }
    }

    HorizontalDivider(color = extended.outlineSubtle)

    // Scrollable Spreadsheet Grid
    Box(
      modifier =
        Modifier.weight(1f)
          .fillMaxWidth()
          .verticalScroll(rememberScrollState())
          .horizontalScroll(rememberScrollState())
          .padding(14.dp),
    ) {
      Column {
        // Header Row
        Row {
          Box(
            modifier =
              Modifier.width(42.dp)
                .height(40.dp)
                .background(MaterialTheme.colorScheme.surfaceVariant)
                .border(0.5.dp, extended.outlineSubtle),
          )
          cols.forEach { col ->
            Box(
              modifier =
                Modifier.width(106.dp)
                  .height(40.dp)
                  .background(MaterialTheme.colorScheme.surfaceVariant)
                  .border(0.5.dp, extended.outlineSubtle),
              contentAlignment = Alignment.Center,
            ) {
              Text(
                text = col,
                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
            }
          }
        }

        // Data Rows
        rows.forEach { row ->
          Row {
            Box(
              modifier =
                Modifier.width(42.dp)
                  .height(44.dp)
                  .background(MaterialTheme.colorScheme.surfaceVariant)
                  .border(0.5.dp, extended.outlineSubtle),
              contentAlignment = Alignment.Center,
            ) {
              Text(
                text = row.toString(),
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
            }

            cols.forEach { col ->
              val key = "$col$row"
              val isSelected = key == selectedKey
              val raw = cells[key].orEmpty()
              val display = remember(raw, cells.toMap()) { evaluateCell(raw, cells) }
              Box(
                modifier =
                  Modifier.width(106.dp)
                    .height(44.dp)
                    .background(
                      if (isSelected) extended.blueBg
                      else MaterialTheme.colorScheme.surface
                    )
                    .border(
                      width = if (isSelected) 1.5.dp else 0.5.dp,
                      color = if (isSelected) MaterialTheme.colorScheme.primary else extended.outlineSubtle,
                    )
                    .clickable { selectCell(key) }
                    .padding(horizontal = 8.dp),
                contentAlignment = Alignment.CenterStart,
              ) {
                Text(
                  text = display,
                  style = MaterialTheme.typography.bodySmall,
                  color = MaterialTheme.colorScheme.onSurface,
                  maxLines = 1,
                  overflow = TextOverflow.Ellipsis,
                )
              }
            }
          }
        }
      }
    }
  }
}

private fun evaluateCell(raw: String, cells: Map<String, String>): String {
  val trimmed = raw.trim()
  if (!trimmed.startsWith("=")) return raw
  val sumMatch = Regex("^=SUM\\(([A-E][1-8]):([A-E][1-8])\\)$", RegexOption.IGNORE_CASE).matchEntire(trimmed)
  val avgMatch = Regex("^=AVG\\(([A-E][1-8]):([A-E][1-8])\\)$", RegexOption.IGNORE_CASE).matchEntire(trimmed)
  val match = sumMatch ?: avgMatch ?: return raw
  val start = match.groupValues[1].uppercase()
  val end = match.groupValues[2].uppercase()
  val values = expandRange(start, end).mapNotNull { key ->
    cells[key]?.trim()?.toDoubleOrNull()
  }
  if (values.isEmpty()) return "0"
  val result = if (sumMatch != null) values.sum() else values.average()
  return if (result % 1.0 == 0.0) result.toLong().toString() else String.format("%.2f", result)
}

private fun expandRange(start: String, end: String): List<String> {
  val c1 = start[0]
  val r1 = start.drop(1).toIntOrNull() ?: return emptyList()
  val c2 = end[0]
  val r2 = end.drop(1).toIntOrNull() ?: return emptyList()
  val out = mutableListOf<String>()
  for (c in minOf(c1, c2)..maxOf(c1, c2)) {
    for (r in minOf(r1, r2)..maxOf(r1, r2)) {
      out.add("$c$r")
    }
  }
  return out
}
