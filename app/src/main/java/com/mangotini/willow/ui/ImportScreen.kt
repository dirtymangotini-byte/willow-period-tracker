package com.mangotini.willow.ui

import android.net.Uri
import android.provider.OpenableColumns
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.mangotini.willow.R
import com.mangotini.willow.domain.DateMath
import com.mangotini.willow.domain.DayLog
import com.mangotini.willow.domain.ImportFileData
import com.mangotini.willow.domain.ImportFileError
import com.mangotini.willow.domain.ImportFileResult
import com.mangotini.willow.domain.ImportSource
import com.mangotini.willow.domain.TrackerImport
import com.mangotini.willow.ui.components.ChoiceChip
import com.mangotini.willow.ui.components.SectionLabel
import com.mangotini.willow.ui.components.WillowCard
import com.mangotini.willow.ui.theme.WillowColors
import java.io.File
import java.time.LocalDate

/**
 * Import from another tracker. Pick the export file from Flo (JSON) or Clue (ZIP, opened on
 * the phone), or paste CSV text as a fallback. The user checks the column mapping (date,
 * flow, note), previews the days, and confirms. Everything is read on the phone; nothing is
 * uploaded.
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
    var fileData by remember { mutableStateOf<ImportFileData?>(null) }
    var fileError by remember { mutableStateOf<ImportFileError?>(null) }
    var pickedFile by remember { mutableStateOf<File?>(null) }
    var pickedName by remember { mutableStateOf<String?>(null) }
    var zipPassword by remember { mutableStateOf("") }

    val pasteTable = remember(text) { TrackerImport.parse(text) }
    val table = fileData?.table ?: pasteTable

    var dateColumn by remember(table) { mutableStateOf(table?.let { TrackerImport.guessDateColumn(it) } ?: 0) }
    var flowColumn by remember(table) { mutableStateOf(table?.let { TrackerImport.guessFlowColumn(it) }) }
    var noteColumn by remember(table) { mutableStateOf(table?.let { TrackerImport.guessNoteColumn(it) }) }

    val preview = remember(table, dateColumn, flowColumn, noteColumn) {
        if (table == null || table.headers.isEmpty()) null
        else TrackerImport.buildLogs(table, dateColumn, flowColumn, noteColumn, today)
    }
    val source = fileData?.source ?: pasteTable?.let { TrackerImport.detectSource(it) } ?: ImportSource.GENERIC

    fun handleFile(file: File, password: String?) {
        when (val result = TrackerImport.readExportFile(file, password)) {
            is ImportFileResult.Ok -> {
                fileData = result.data
                fileError = null
            }
            is ImportFileResult.Error -> {
                fileData = null
                fileError = result.reason
            }
        }
    }

    fun pickUri(uri: Uri) {
        val name = runCatching {
            context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { cursor ->
                if (cursor.moveToFirst()) cursor.getString(0) else null
            }
        }.getOrNull() ?: uri.lastPathSegment?.substringAfterLast('/') ?: "file"
        val copied = runCatching {
            val target = File(context.cacheDir, "willow-import.tmp")
            val input = context.contentResolver.openInputStream(uri) ?: error("No stream")
            input.use { source -> target.outputStream().use { out -> source.copyTo(out) } }
            target
        }.getOrNull()
        if (copied == null) {
            pickedFile = null
            pickedName = name
            fileData = null
            fileError = ImportFileError.UNREADABLE
            return
        }
        pickedFile = copied
        pickedName = name
        zipPassword = ""
        handleFile(copied, null)
    }

    val filePicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) pickUri(uri)
    }

    Scaffold(
        modifier = Modifier.fillMaxSize().imePadding(),
        containerColor = WillowColors.Cream,
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(
                            text = stringResource(R.string.importui_title),
                            style = MaterialTheme.typography.titleLarge,
                            color = WillowColors.Ink
                        )
                        Text(
                            text = stringResource(R.string.importui_subtitle),
                            style = MaterialTheme.typography.bodySmall,
                            color = WillowColors.Muted
                        )
                    }
                },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(
                            Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = stringResource(R.string.action_back),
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
                                context.resources.getQuantityString(R.plurals.importui_imported_toast, logs.size, logs.size),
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
                        if (preview == null || preview.logs.isEmpty()) stringResource(R.string.importui_import_days)
                        else pluralStringResource(R.plurals.importui_import_n_days, preview.logs.size, preview.logs.size)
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
                    SectionLabel(text = stringResource(R.string.importui_pick_label), color = WillowColors.Plum)
                    Text(
                        text = stringResource(R.string.importui_pick_help),
                        style = MaterialTheme.typography.bodySmall,
                        color = WillowColors.Muted,
                        modifier = Modifier.padding(top = 4.dp)
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(top = 10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        OutlinedButton(
                            onClick = { filePicker.launch(arrayOf("*/*")) },
                            shape = CircleShape
                        ) {
                            Text(stringResource(R.string.importui_pick_button))
                        }
                        if (pickedName != null && pickedFile != null) {
                            Spacer(modifier = Modifier.width(8.dp))
                            TextButton(onClick = {
                                pickedFile = null
                                pickedName = null
                                fileData = null
                                fileError = null
                                zipPassword = ""
                            }) {
                                Text(stringResource(R.string.importui_file_clear), color = WillowColors.Plum)
                            }
                        }
                    }
                    if (fileData != null && pickedName != null) {
                        Text(
                            text = stringResource(R.string.importui_file_loaded, pickedName.orEmpty()),
                            style = MaterialTheme.typography.bodySmall,
                            color = WillowColors.Ink,
                            modifier = Modifier.padding(top = 6.dp)
                        )
                    }
                    val currentError = fileError
                    if (currentError != null) {
                        Text(
                            text = stringResource(R.string.importui_file_error_title),
                            style = MaterialTheme.typography.titleSmall,
                            color = WillowColors.Ink,
                            modifier = Modifier.padding(top = 8.dp)
                        )
                        Text(
                            text = stringResource(
                                when (currentError) {
                                    ImportFileError.NEEDS_PASSWORD -> R.string.importui_file_error_needs_password
                                    ImportFileError.WRONG_PASSWORD -> R.string.importui_file_error_wrong_password
                                    ImportFileError.UNREADABLE -> R.string.importui_file_failed
                                    ImportFileError.NOT_RECOGNISED -> R.string.importui_file_error_generic
                                }
                            ),
                            style = MaterialTheme.typography.bodySmall,
                            color = WillowColors.Muted,
                            modifier = Modifier.padding(top = 2.dp)
                        )
                        if (currentError == ImportFileError.NEEDS_PASSWORD || currentError == ImportFileError.WRONG_PASSWORD) {
                            Text(
                                text = stringResource(R.string.importui_zip_password_help),
                                style = MaterialTheme.typography.bodySmall,
                                color = WillowColors.Muted,
                                modifier = Modifier.padding(top = 6.dp)
                            )
                            OutlinedTextField(
                                value = zipPassword,
                                onValueChange = { zipPassword = it },
                                label = { Text(stringResource(R.string.importui_zip_password_label)) },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth().padding(top = 6.dp)
                            )
                            TextButton(
                                onClick = {
                                    val file = pickedFile
                                    if (file != null) handleFile(file, zipPassword)
                                },
                                enabled = zipPassword.isNotEmpty() && pickedFile != null
                            ) {
                                Text(stringResource(R.string.importui_open_zip), color = WillowColors.Plum)
                            }
                        }
                    }
                }
            }

            item {
                WillowCard {
                    SectionLabel(text = stringResource(R.string.importui_paste_label), color = WillowColors.Plum)
                    Text(
                        text = stringResource(R.string.importui_paste_help),
                        style = MaterialTheme.typography.bodySmall,
                        color = WillowColors.Muted,
                        modifier = Modifier.padding(top = 4.dp)
                    )
                    OutlinedTextField(
                        value = text,
                        onValueChange = {
                            if (it.length <= 200_000) {
                                text = it
                                if (it.isNotEmpty()) {
                                    fileData = null
                                    fileError = null
                                }
                            }
                        },
                        placeholder = { Text(stringResource(R.string.importui_placeholder)) },
                        minLines = 5,
                        maxLines = 9,
                        modifier = Modifier.fillMaxWidth().padding(top = 10.dp)
                    )
                    if (text.isNotBlank()) {
                        TextButton(onClick = { text = "" }) {
                            Text(stringResource(R.string.importui_clear), color = WillowColors.Plum)
                        }
                    }
                }
            }

            if (table == null) {
                item {
                    Text(
                        text = stringResource(R.string.importui_privacy_note),
                        style = MaterialTheme.typography.bodySmall,
                        color = WillowColors.Muted,
                        modifier = Modifier.padding(horizontal = 6.dp)
                    )
                }
            } else {
                item {
                    WillowCard {
                        SectionLabel(text = stringResource(R.string.importui_step2_label), color = WillowColors.Plum)
                        val separator = stringResource(
                            when (table.delimiter) {
                                '\t' -> R.string.importui_separator_tab
                                ';' -> R.string.importui_separator_semicolon
                                else -> R.string.importui_separator_comma
                            }
                        )
                        Text(
                            text = pluralStringResource(R.plurals.importui_looks_like, table.rows.size, source.label, table.rows.size, separator),
                            style = MaterialTheme.typography.titleSmall,
                            color = WillowColors.Ink,
                            modifier = Modifier.padding(top = 4.dp)
                        )
                        if (source == ImportSource.GENERIC) {
                            Text(
                                text = stringResource(R.string.importui_no_app_name),
                                style = MaterialTheme.typography.bodySmall,
                                color = WillowColors.Muted,
                                modifier = Modifier.padding(top = 2.dp)
                            )
                        }

                        Text(
                            text = stringResource(R.string.importui_date_column),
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
                            text = stringResource(R.string.importui_flow_column),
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
                                label = stringResource(R.string.importui_none),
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
                            text = stringResource(R.string.importui_note_column),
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
                                label = stringResource(R.string.importui_none),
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
                        SectionLabel(text = stringResource(R.string.importui_step3_label), color = WillowColors.Plum)
                        if (current == null) {
                            Text(
                                text = stringResource(R.string.importui_pick_date),
                                style = MaterialTheme.typography.bodyMedium,
                                color = WillowColors.Muted,
                                modifier = Modifier.padding(top = 6.dp)
                            )
                        } else {
                            Text(
                                text = pluralStringResource(R.plurals.importui_preview_count, current.logs.size, current.logs.size) +
                                    if (current.skipped > 0) pluralStringResource(R.plurals.importui_preview_skipped, current.skipped, current.skipped) else "",
                                style = MaterialTheme.typography.titleMedium,
                                color = WillowColors.Ink,
                                modifier = Modifier.padding(top = 4.dp)
                            )
                            Text(
                                text = stringResource(R.string.importui_skipped_note),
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
                                                log.flow?.let { add(stringResource(R.string.importui_flow_entry, it.label)) }
                                                if (log.note.isNotBlank()) add(stringResource(R.string.importui_note_entry))
                                            }.joinToString(" · ").ifEmpty { "–" },
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = WillowColors.Ink
                                        )
                                    }
                                }
                                if (current.logs.size > 14) {
                                    Text(
                                        text = stringResource(R.string.importui_more, current.logs.size - 14),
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
