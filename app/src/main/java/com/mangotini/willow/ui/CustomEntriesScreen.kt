package com.mangotini.willow.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.AlertDialog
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import com.mangotini.willow.R
import com.mangotini.willow.domain.CustomEntry
import com.mangotini.willow.domain.CustomKind
import com.mangotini.willow.domain.DayLog
import com.mangotini.willow.ui.components.WillowCard
import com.mangotini.willow.ui.theme.WillowColors

/** Turns a "#RRGGBB" custom colour into a Compose colour, with a safe fallback. */
internal fun colorFromHex(hex: String?, fallback: Color = WillowColors.Rose): Color {
    if (hex == null) return fallback
    return runCatching { Color(android.graphics.Color.parseColor(hex)) }.getOrDefault(fallback)
}

/**
 * Manage custom symptoms or custom moods: add, rename, restyle, reorder, hide and delete.
 * [kind] picks the list. Deletion asks first and says how many logged days will lose the entry.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CustomEntriesScreen(
    kind: CustomKind,
    entries: List<CustomEntry>,
    logs: Collection<DayLog>,
    onBack: () -> Unit,
    onAdd: (String, String, String) -> Boolean,
    onUpdate: (CustomEntry, String, String, String) -> Boolean,
    onSetHidden: (CustomEntry, Boolean) -> Unit,
    onMove: (CustomEntry, Boolean) -> Unit,
    onDelete: (CustomEntry) -> Unit
) {
    var showEditor by remember { mutableStateOf(false) }
    var editing by remember { mutableStateOf<CustomEntry?>(null) }
    var pendingDelete by remember { mutableStateOf<CustomEntry?>(null) }
    val visible = remember(entries, kind) {
        entries.filter { it.kind == kind }.sortedWith(compareBy<CustomEntry> { it.position }.thenBy { it.id })
    }
    val title = stringResource(if (kind == CustomKind.SYMPTOM) R.string.custom_symptoms_title else R.string.custom_moods_title)
    val addLabel = stringResource(if (kind == CustomKind.SYMPTOM) R.string.custom_add_symptom else R.string.custom_add_mood)

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        containerColor = WillowColors.Cream,
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleLarge,
                        color = WillowColors.Ink
                    )
                },
                navigationIcon = {
                    IconButton(onClick = onBack, modifier = Modifier.size(48.dp)) {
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
                    onClick = { editing = null; showEditor = true },
                    shape = CircleShape,
                    modifier = Modifier
                        .fillMaxWidth()
                        .navigationBarsPadding()
                        .padding(horizontal = 20.dp, vertical = 12.dp)
                        .height(54.dp)
                ) {
                    Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.size(8.dp))
                    Text(addLabel)
                }
            }
        }
    ) { padding ->
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(padding),
            contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 8.dp, bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            if (visible.isEmpty()) {
                item {
                    WillowCard {
                        Text(
                            text = stringResource(R.string.custom_empty),
                            style = MaterialTheme.typography.bodyMedium,
                            color = WillowColors.Ink
                        )
                    }
                }
            }
            items(visible, key = { it.id }) { entry ->
                val index = visible.indexOfFirst { it.id == entry.id }
                CustomEntryCard(
                    entry = entry,
                    canMoveUp = index > 0,
                    canMoveDown = index in 0 until visible.lastIndex,
                    onEdit = { editing = entry; showEditor = true },
                    onMoveUp = { onMove(entry, true) },
                    onMoveDown = { onMove(entry, false) },
                    onToggleHidden = { onSetHidden(entry, !entry.hidden) },
                    onDelete = { pendingDelete = entry }
                )
            }
        }
    }

    if (showEditor) {
        CustomEntryEditorDialog(
            kind = kind,
            entry = editing,
            onDismiss = { showEditor = false },
            onSave = { name, colorHex, icon ->
                val target = editing
                val ok = if (target == null) onAdd(name, colorHex, icon) else onUpdate(target, name, colorHex, icon)
                if (ok) showEditor = false
                ok
            }
        )
    }

    pendingDelete?.let { entry ->
        val useCount = logs.count { log ->
            if (entry.kind == CustomKind.SYMPTOM) entry.name in log.symptoms else entry.name in log.moods
        }
        AlertDialog(
            onDismissRequest = { pendingDelete = null },
            title = { Text(stringResource(R.string.custom_delete_title, entry.name)) },
            text = {
                Text(
                    if (useCount > 0) {
                        stringResource(R.string.custom_delete_with_data, useCount)
                    } else {
                        stringResource(R.string.custom_delete_no_data)
                    }
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    onDelete(entry)
                    pendingDelete = null
                }) {
                    Text(stringResource(R.string.custom_delete), color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingDelete = null }) {
                    Text(stringResource(R.string.action_cancel))
                }
            }
        )
    }
}

@Composable
private fun CustomEntryCard(
    entry: CustomEntry,
    canMoveUp: Boolean,
    canMoveDown: Boolean,
    onEdit: () -> Unit,
    onMoveUp: () -> Unit,
    onMoveDown: () -> Unit,
    onToggleHidden: () -> Unit,
    onDelete: () -> Unit
) {
    WillowCard(contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth().heightIn(min = 56.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(colorFromHex(entry.colorHex).copy(alpha = 0.18f)),
                contentAlignment = Alignment.Center
            ) {
                Text(text = entry.icon, style = MaterialTheme.typography.titleMedium)
            }
            Spacer(modifier = Modifier.size(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = entry.name,
                    style = MaterialTheme.typography.titleMedium,
                    color = WillowColors.Ink
                )
                if (entry.hidden) {
                    Text(
                        text = stringResource(R.string.custom_hidden_label),
                        style = MaterialTheme.typography.bodySmall,
                        color = WillowColors.AmberText
                    )
                }
            }
            IconButton(onClick = onEdit, modifier = Modifier.size(48.dp)) {
                Icon(
                    Icons.Rounded.Edit,
                    contentDescription = stringResource(R.string.custom_edit),
                    tint = WillowColors.Plum
                )
            }
            IconButton(onClick = onDelete, modifier = Modifier.size(48.dp)) {
                Icon(
                    Icons.Rounded.Delete,
                    contentDescription = stringResource(R.string.custom_delete),
                    tint = WillowColors.RoseText
                )
            }
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.End,
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onToggleHidden, modifier = Modifier.size(48.dp)) {
                Icon(
                    imageVector = if (entry.hidden) Icons.Rounded.Visibility else Icons.Rounded.VisibilityOff,
                    contentDescription = stringResource(if (entry.hidden) R.string.custom_show else R.string.custom_hide),
                    tint = WillowColors.Ink
                )
            }
            IconButton(onClick = onMoveUp, enabled = canMoveUp, modifier = Modifier.size(48.dp)) {
                Icon(
                    Icons.Rounded.KeyboardArrowUp,
                    contentDescription = stringResource(R.string.custom_move_up),
                    tint = if (canMoveUp) WillowColors.Ink else WillowColors.Line
                )
            }
            IconButton(onClick = onMoveDown, enabled = canMoveDown, modifier = Modifier.size(48.dp)) {
                Icon(
                    Icons.Rounded.KeyboardArrowDown,
                    contentDescription = stringResource(R.string.custom_move_down),
                    tint = if (canMoveDown) WillowColors.Ink else WillowColors.Line
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun CustomEntryEditorDialog(
    kind: CustomKind,
    entry: CustomEntry?,
    onDismiss: () -> Unit,
    onSave: (String, String, String) -> Boolean
) {
    var name by remember { mutableStateOf(entry?.name.orEmpty()) }
    var colorHex by remember { mutableStateOf(entry?.colorHex ?: CustomEntry.DEFAULT_COLOR) }
    var icon by remember { mutableStateOf(entry?.icon ?: CustomEntry.DEFAULT_ICON) }
    var errorRes by remember { mutableStateOf<Int?>(null) }
    val titleRes = when {
        entry != null -> R.string.custom_edit_title
        kind == CustomKind.SYMPTOM -> R.string.custom_add_symptom
        else -> R.string.custom_add_mood
    }
    Dialog(onDismissRequest = onDismiss) {
        Surface(shape = MaterialTheme.shapes.extraLarge, color = Color.White) {
            Column(
                modifier = Modifier
                    .verticalScroll(rememberScrollState())
                    .padding(20.dp)
            ) {
                Text(
                    text = stringResource(titleRes),
                    style = MaterialTheme.typography.titleLarge,
                    color = WillowColors.Ink
                )
                OutlinedTextField(
                    value = name,
                    onValueChange = { input ->
                        name = input.take(CustomEntry.MAX_NAME_LENGTH)
                        errorRes = null
                    },
                    label = { Text(stringResource(R.string.custom_name_label)) },
                    placeholder = { Text(stringResource(R.string.custom_name_hint)) },
                    singleLine = true,
                    isError = errorRes != null,
                    modifier = Modifier.fillMaxWidth().padding(top = 12.dp)
                )
                errorRes?.let { message ->
                    Text(
                        text = stringResource(message),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error,
                        modifier = Modifier.padding(top = 4.dp)
                    )
                }
                Text(
                    text = stringResource(R.string.custom_color_label),
                    style = MaterialTheme.typography.titleSmall,
                    color = WillowColors.Ink,
                    modifier = Modifier.padding(top = 14.dp)
                )
                FlowRow(
                    modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    CustomEntry.colors.forEach { hex ->
                        val chosen = hex.equals(colorHex, ignoreCase = true)
                        Surface(
                            selected = chosen,
                            onClick = { colorHex = hex },
                            shape = CircleShape,
                            color = colorFromHex(hex),
                            contentColor = Color.White,
                            border = BorderStroke(
                                width = if (chosen) 3.dp else 1.dp,
                                color = if (chosen) WillowColors.Ink else WillowColors.Line
                            ),
                            modifier = Modifier.size(48.dp).semantics { selected = chosen }
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                if (chosen) {
                                    Icon(Icons.Rounded.Check, contentDescription = null, tint = Color.White)
                                }
                            }
                        }
                    }
                }
                Text(
                    text = stringResource(R.string.custom_icon_label),
                    style = MaterialTheme.typography.titleSmall,
                    color = WillowColors.Ink,
                    modifier = Modifier.padding(top = 14.dp)
                )
                FlowRow(
                    modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    CustomEntry.icons.forEach { option ->
                        val chosen = option == icon
                        Surface(
                            selected = chosen,
                            onClick = { icon = option },
                            shape = CircleShape,
                            color = if (chosen) WillowColors.PlumSoft else WillowColors.Sand,
                            border = BorderStroke(
                                width = if (chosen) 2.dp else 1.dp,
                                color = if (chosen) WillowColors.Plum else WillowColors.Line
                            ),
                            modifier = Modifier.size(48.dp).semantics { selected = chosen }
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Text(text = option, style = MaterialTheme.typography.titleMedium, textAlign = TextAlign.Center)
                            }
                        }
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth().padding(top = 16.dp),
                    horizontalArrangement = Arrangement.End,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    TextButton(onClick = onDismiss, modifier = Modifier.heightIn(min = 48.dp)) {
                        Text(stringResource(R.string.action_cancel))
                    }
                    Spacer(modifier = Modifier.size(8.dp))
                    Button(
                        onClick = {
                            val clean = CustomEntry.cleanName(name)
                            if (clean.isEmpty()) {
                                errorRes = R.string.custom_name_blank
                            } else if (!onSave(clean, colorHex, icon)) {
                                errorRes = R.string.custom_name_taken
                            }
                        },
                        shape = CircleShape,
                        modifier = Modifier.heightIn(min = 48.dp)
                    ) {
                        Text(stringResource(R.string.custom_save))
                    }
                }
            }
        }
    }
}

/**
 * Chip for a custom symptom or mood. It keeps the 48dp target and the same shape as the
 * built-in chips, and shows the entry's own colour and icon so it is easy to tell apart.
 */
@Composable
internal fun CustomLogChip(
    label: String,
    icon: String?,
    colorHex: String?,
    selected: Boolean,
    onClick: () -> Unit
) {
    val accent = colorFromHex(colorHex)
    Surface(
        selected = selected,
        onClick = onClick,
        modifier = Modifier.heightIn(min = 48.dp),
        shape = CircleShape,
        color = if (selected) WillowColors.Plum else Color.White,
        contentColor = if (selected) Color.White else accent,
        border = BorderStroke(
            width = if (selected) 2.dp else 1.5.dp,
            color = if (selected) WillowColors.Plum else accent
        )
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            if (selected) {
                Icon(
                    Icons.Rounded.Check,
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size(16.dp)
                )
            }
            if (!icon.isNullOrBlank()) {
                Text(text = icon, style = MaterialTheme.typography.bodyMedium)
            }
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                color = if (selected) Color.White else accent
            )
        }
    }
}
