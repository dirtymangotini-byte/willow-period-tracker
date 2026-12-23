package com.mangotini.willow.ui

import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.mangotini.willow.domain.DateMath
import com.mangotini.willow.domain.DayLog
import com.mangotini.willow.domain.ImportSource
import com.mangotini.willow.domain.TrackerImport
import com.mangotini.willow.ui.components.ChoiceChip
import com.mangotini.willow.ui.components.SectionLabel
import com.mangotini.willow.ui.components.WillowCard
import com.mangotini.willow.ui.theme.WillowColors
import java.time.LocalDate

/**
 * Paste-and-map import from another tracker. The user pastes an exported CSV, checks the
 * column mapping (date, flow, note), previews the days, and confirms. Everything is read on
 * the phone; nothing is uploaded.
 */
@OptIn(ExperimentalLayoutApi::class, ExperimentalMaterial3Api::class)
@Composable
fun ImportScreen(
    today: LocalDate,
    onBack: () -> Unit,
    onImport: (List<DayLog>) -> Unit
) {
    val context = LocalContext.current
    var text by remember { mutableStateOf("") }
    val table = remember(text) { TrackerImport.parse(text) }

    var dateColumn by remember(table) { mutableStateOf(table?.let { TrackerImport.guessDateColumn(it) } ?: 0) }
    var flowColumn by remember(table) { mutableStateOf(table?.let { TrackerImport.guessFlowColumn(it) }) }
    var noteColumn by remember(table) { mutableStateOf(table?.let { TrackerImport.guessNoteColumn(it) }) }

    val preview = remember(table, dateColumn, flowColumn, noteColumn) {
        if (table == null || table.headers.isEmpty()) null
        else TrackerImport.buildLogs(table, dateColumn, flowColumn, noteColumn, today)
    }
    val source = remember(table) { table?.let { TrackerImport.detectSource(it) } ?: ImportSource.GENERIC }

    Scaffold(
        modifier = Modifier.fillMaxSize().imePadding(),
        containerColor = WillowColors.Cream,
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(
                            text = "Import from another tracker",
                            style = MaterialTheme.typography.titleLarge,
                            color = WillowColors.Ink
                        )
                        Text(
                            text = "Pasted on this phone. Nothing is uploaded.",
                            style = MaterialTheme.typography.bodySmall,
                            color = WillowColors.Muted
                        )
                    }
                },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(
                            Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = "Back",
                            tint = WillowColors.Ink
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = WillowColors.Cream)
            )
        },
        bottomBar = {
            Surface(color = WillowColors.Cream) {
                Button(
                    onClick = {
                        val logs = preview?.logs.orEmpty()
                        if (logs.isNotEmpty()) {
                            onImport(logs)
                            Toast.makeText(
                                context,
                                "Imported ${logs.size} ${if (logs.size == 1) "day" else "days"}",
                                Toast.LENGTH_SHORT
                            ).show()
                            onBack()
                        }
                    },
                    enabled = preview != null && preview.logs.isNotEmpty(),
                    shape = CircleShape,
                    modifier = Modifier
                        .fillMaxWidth()
                        .navigationBarsPadding()
                        .padding(horizontal = 20.dp, vertical = 12.dp)
                        .height(54.dp)
                ) {
                    Text(
                        if (preview == null || preview.logs.isEmpty()) "Import days"
                        else "Import ${preview.logs.size} ${if (preview.logs.size == 1) "day" else "days"}"
                    )
                }
            }
        }
    ) { padding ->
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(padding),
            contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 8.dp, bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                WillowCard {
                    SectionLabel(text = "Step 1 · Paste the CSV", color = WillowColors.Plum)
                    Text(
                        text = "Export your history from Flo, Clue, Apple Health or Google Health History, open the file, copy all of it, and paste it here. A file with a date column and a flow column works too.",
                        style = MaterialTheme.typography.bodySmall,
                        color = WillowColors.Muted,
                        modifier = Modifier.padding(top = 4.dp)
                    )
                    OutlinedTextField(
                        value = text,
                        onValueChange = { if (it.length <= 200_000) text = it },
                        placeholder = { Text("Date,Flow\n2026-11-28,Medium\n…") },
                        minLines = 5,
                        maxLines = 9,
                        modifier = Modifier.fillMaxWidth().padding(top = 10.dp)
                    )
                    if (text.isNotBlank()) {
                        TextButton(onClick = { text = "" }) {
                            Text("Clear", color = WillowColors.Plum)
                        }
                    }
                }
            }

            if (table == null) {
                item {
                    Text(
                        text = "Rows you paste stay on this phone. Willow reads them and shows a preview before anything is saved.",
                        style = MaterialTheme.typography.bodySmall,
                        color = WillowColors.Muted,
                        modifier = Modifier.padding(horizontal = 6.dp)
                    )
                }
            } else {
                item {
                    WillowCard {
                        SectionLabel(text = "Step 2 · Check the columns", color = WillowColors.Plum)
                        Text(
                            text = "Looks like ${source.label} · ${table.rows.size} ${if (table.rows.size == 1) "row" else "rows"} · separator " +
                                when (table.delimiter) {
                                    '\t' -> "tab"
                                    ';' -> "semicolon"
                                    else -> "comma"
                                },
                            style = MaterialTheme.typography.titleSmall,
                            color = WillowColors.Ink,
                            modifier = Modifier.padding(top = 4.dp)
                        )
                        if (source == ImportSource.GENERIC) {
                            Text(
                                text = "The app name was not in the header. That is fine: pick the columns below yourself.",
                                style = MaterialTheme.typography.bodySmall,
                                color = WillowColors.Muted,
                                modifier = Modifier.padding(top = 2.dp)
                            )
                        }

                        Text(
                            text = "Date column",
                            style = MaterialTheme.typography.titleMedium,
                            color = WillowColors.Ink,
                            modifier = Modifier.padding(top = 12.dp)
                        )
                        FlowRow(
                            modifier = Modifier.fillMaxWidth().padding(top = 6.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            table.headers.forEachIndexed { index, header ->
                                ChoiceChip(
                                    label = header,
                                    selected = dateColumn == index,
                                    onClick = { dateColumn = index }
                                )
                            }
                        }

                        Text(
                            text = "Flow column",
                            style = MaterialTheme.typography.titleMedium,
                            color = WillowColors.Ink,
                            modifier = Modifier.padding(top = 12.dp)
                        )
                        FlowRow(
                            modifier = Modifier.fillMaxWidth().padding(top = 6.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            ChoiceChip(
                                label = "None",
                                selected = flowColumn == null,
                                onClick = { flowColumn = null }
                            )
                            table.headers.forEachIndexed { index, header ->
                                ChoiceChip(
                                    label = header,
                                    selected = flowColumn == index,
                                    onClick = { flowColumn = index }
                                )
                            }
                        }

                        Text(
                            text = "Note column (optional)",
                            style = MaterialTheme.typography.titleMedium,
                            color = WillowColors.Ink,
                            modifier = Modifier.padding(top = 12.dp)
                        )
                        FlowRow(
                            modifier = Modifier.fillMaxWidth().padding(top = 6.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            ChoiceChip(
                                label = "None",
                                selected = noteColumn == null,
                                onClick = { noteColumn = null }
                            )
                            table.headers.forEachIndexed { index, header ->
                                ChoiceChip(
                                    label = header,
                                    selected = noteColumn == index,
                                    onClick = { noteColumn = index }
                                )
                            }
                        }
                    }
                }

                item {
                    val current = preview
                    WillowCard {
                        SectionLabel(text = "Step 3 · Preview", color = WillowColors.Plum)
                        if (current == null) {
                            Text(
                                text = "Pick a date column to see the preview.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = WillowColors.Muted,
                                modifier = Modifier.padding(top = 6.dp)
                            )
                        } else {
                            Text(
                                text = "${current.logs.size} ${if (current.logs.size == 1) "day" else "days"} will be imported" +
                                    if (current.skipped > 0) " · ${current.skipped} ${if (current.skipped == 1) "row" else "rows"} skipped" else "",
                                style = MaterialTheme.typography.titleMedium,
                                color = WillowColors.Ink,
                                modifier = Modifier.padding(top = 4.dp)
                            )
                            Text(
                                text = "Skipped rows have no readable date, are in the future, or have no flow or note. Days you already logged keep their details; an imported flow only fills a day that has no flow yet.",
                                style = MaterialTheme.typography.bodySmall,
                                color = WillowColors.Muted,
                                modifier = Modifier.padding(top = 2.dp)
                            )
                            if (current.logs.isNotEmpty()) {
                                current.logs.take(14).forEach { log ->
                                    Row(
                                        modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = DateMath.formatFull(log.date),
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = WillowColors.Ink,
                                            modifier = Modifier.width(130.dp)
                                        )
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Text(
                                            text = buildList {
                                                log.flow?.let { add("${it.label} flow") }
                                                if (log.note.isNotBlank()) add("note")
                                            }.joinToString(" · ").ifEmpty { "–" },
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = WillowColors.Ink
                                        )
                                    }
                                }
                                if (current.logs.size > 14) {
                                    Text(
                                        text = "… and ${current.logs.size - 14} more",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = WillowColors.Muted,
                                        modifier = Modifier.padding(top = 8.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
