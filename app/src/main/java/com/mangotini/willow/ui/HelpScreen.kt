package com.mangotini.willow.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.mangotini.willow.R
import com.mangotini.willow.domain.HelpContent
import com.mangotini.willow.ui.components.SectionLabel
import com.mangotini.willow.ui.components.WillowCard
import com.mangotini.willow.ui.theme.WillowColors

/** Offline Help: searchable answers to common questions, plus the plain storage statement. */
@Composable
fun HelpScreen(onBack: () -> Unit) {
    var query by remember { mutableStateOf("") }
    var openId by remember { mutableStateOf<String?>(null) }
    val results = remember(query) { HelpContent.search(query) }

    LazyColumn(
        modifier = Modifier.fillMaxSize().background(WillowColors.Cream),
        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth().statusBarsPadding().padding(top = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = onBack, modifier = Modifier.width(48.dp).height(48.dp)) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = stringResource(R.string.action_back), tint = WillowColors.Ink)
                }
                Spacer(modifier = Modifier.width(4.dp))
                Column {
                    Text(
                        text = stringResource(R.string.help_title),
                        style = MaterialTheme.typography.headlineMedium,
                        color = WillowColors.Ink,
                        modifier = Modifier.semantics { heading() }
                    )
                    Text(
                        text = stringResource(R.string.help_subtitle),
                        style = MaterialTheme.typography.bodySmall,
                        color = WillowColors.Muted
                    )
                }
            }
        }
        item {
            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                label = { Text(stringResource(R.string.help_search_label)) },
                leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                singleLine = true,
                shape = MaterialTheme.shapes.medium,
                modifier = Modifier.fillMaxWidth()
            )
        }
        item {
            Text(
                text = if (query.isBlank()) {
                    stringResource(R.string.help_count_all, results.size)
                } else {
                    stringResource(R.string.help_count_results, results.size)
                },
                style = MaterialTheme.typography.bodySmall,
                color = WillowColors.Muted
            )
        }
        if (results.isEmpty()) {
            item {
                WillowCard {
                    Text(
                        text = stringResource(R.string.help_no_results),
                        style = MaterialTheme.typography.titleMedium,
                        color = WillowColors.Ink
                    )
                    Text(
                        text = stringResource(R.string.help_no_results_hint),
                        style = MaterialTheme.typography.bodyMedium,
                        color = WillowColors.Muted,
                        modifier = Modifier.padding(top = 6.dp)
                    )
                }
            }
        }
        items(results, key = { it.id }) { entry ->
            val open = openId == entry.id
            WillowCard(
                modifier = Modifier.clickable(role = Role.Button, onClickLabel = if (open) stringResource(R.string.helpscreen_hide_answer) else stringResource(R.string.helpscreen_show_answer)) {
                    openId = if (open) null else entry.id
                }
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = entry.question,
                        style = MaterialTheme.typography.titleMedium,
                        color = WillowColors.Ink,
                        modifier = Modifier.weight(1f).semantics { heading() }
                    )
                    Icon(
                        imageVector = if (open) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                        contentDescription = if (open) stringResource(R.string.helpscreen_hide_answer) else stringResource(R.string.helpscreen_show_answer),
                        tint = WillowColors.Plum
                    )
                }
                if (open) {
                    Text(
                        text = entry.answer,
                        style = MaterialTheme.typography.bodyMedium,
                        color = WillowColors.Ink,
                        modifier = Modifier.padding(top = 8.dp)
                    )
                }
            }
        }
        item {
            WillowCard(containerColor = WillowColors.SageSoft) {
                SectionLabel(text = stringResource(R.string.help_storage_label), color = WillowColors.SageText)
                Text(
                    text = HelpContent.STORAGE_STATEMENT,
                    style = MaterialTheme.typography.bodyMedium,
                    color = WillowColors.Ink,
                    modifier = Modifier.padding(top = 6.dp)
                )
                Text(
                    text = stringResource(R.string.help_storage_short),
                    style = MaterialTheme.typography.titleSmall,
                    color = WillowColors.Ink,
                    modifier = Modifier.padding(top = 8.dp)
                )
            }
        }
        item { Spacer(modifier = Modifier.height(4.dp)) }
    }
}
