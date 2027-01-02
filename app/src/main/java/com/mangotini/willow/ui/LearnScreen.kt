package com.mangotini.willow.ui

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.OpenInNew
import androidx.compose.material3.Button
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.withStyle
import com.mangotini.willow.domain.LearnSearch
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
import com.mangotini.willow.domain.GuideFlow
import com.mangotini.willow.domain.GuideFlows
import com.mangotini.willow.domain.HealthArticle
import com.mangotini.willow.domain.HealthLibrary
import com.mangotini.willow.domain.HealthSource
import com.mangotini.willow.domain.Phase
import com.mangotini.willow.domain.Tips
import java.time.LocalDate
import com.mangotini.willow.ui.components.ChoiceChip
import com.mangotini.willow.ui.components.SectionLabel
import com.mangotini.willow.ui.components.WillowCard
import com.mangotini.willow.ui.theme.WillowColors

/**
 * The offline Learn section: short bundled articles and a small rule-based guide. Nothing on
 * this screen uses the network. Source links open in the phone's browser only when tapped.
 */
@Composable
fun LearnScreen(
    onBack: () -> Unit,
    phase: Phase? = null,
    savedIds: List<String> = emptyList(),
    onToggleSaved: (String) -> Unit = {}
) {
    var articleId by remember { mutableStateOf<String?>(null) }
    var flowId by remember { mutableStateOf<String?>(null) }

    val article = articleId?.let { HealthLibrary.articleById(it) }
    val flow = flowId?.let { GuideFlows.flowById(it) }

    when {
        article != null -> ArticleView(
            article = article,
            saved = article.id in savedIds,
            onToggleSaved = { onToggleSaved(article.id) },
            onBack = { articleId = null }
        )
        flow != null -> GuideFlowView(flow = flow, onBack = { flowId = null })
        else -> LearnHome(
            onBack = onBack,
            phase = phase,
            savedIds = savedIds,
            onToggleSaved = onToggleSaved,
            onOpenArticle = { articleId = it.id },
            onOpenFlow = { flowId = it.id }
        )
    }
}

@Composable
private fun LearnHome(
    onBack: () -> Unit,
    phase: Phase?,
    savedIds: List<String>,
    onToggleSaved: (String) -> Unit,
    onOpenArticle: (HealthArticle) -> Unit,
    onOpenFlow: (GuideFlow) -> Unit
) {
    var query by remember { mutableStateOf("") }
    var showSaved by remember { mutableStateOf(false) }
    val results = remember(query) { LearnSearch.search(HealthLibrary.articles, query) }
    val savedArticles = HealthLibrary.articles.filter { it.id in savedIds }
    val heading = MaterialTheme.typography.titleMedium
    LazyColumn(
        modifier = Modifier.fillMaxSize().background(WillowColors.Cream),
        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth().statusBarsPadding().padding(top = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = onBack) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = stringResource(R.string.action_back), tint = WillowColors.Ink)
                }
                Spacer(modifier = Modifier.width(4.dp))
                Column {
                    Text(stringResource(R.string.learn_title), style = MaterialTheme.typography.headlineMedium, color = WillowColors.Ink)
                    Text(
                        stringResource(R.string.learn_subtitle),
                        style = MaterialTheme.typography.bodySmall,
                        color = WillowColors.Muted
                    )
                }
            }
        }

        if (phase != null) {
            val tip = Tips.forPhase(phase, LocalDate.now())
            item {
                WillowCard {
                    SectionLabel(text = stringResource(R.string.today_daily_tip, phase.label), color = WillowColors.Plum)
                    Text(text = tip.title, style = MaterialTheme.typography.titleMedium, color = WillowColors.Ink, modifier = Modifier.padding(top = 4.dp))
                    Text(text = tip.body, style = MaterialTheme.typography.bodyMedium, color = WillowColors.Muted, modifier = Modifier.padding(top = 6.dp))
                }
            }
        }

        item {
            Surface(color = WillowColors.AmberSoft, shape = MaterialTheme.shapes.large, modifier = Modifier.fillMaxWidth()) {
                Text(
                    text = HealthLibrary.DISCLAIMER,
                    style = MaterialTheme.typography.bodyMedium,
                    color = WillowColors.Ink,
                    modifier = Modifier.padding(14.dp)
                )
            }
        }

        item {
            Column {
                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    label = { Text(stringResource(R.string.learn_search_hint)) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(
                    modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    ChoiceChip(label = stringResource(R.string.learn_all_articles), selected = !showSaved && query.isBlank(), onClick = { showSaved = false; query = "" })
                    ChoiceChip(label = stringResource(R.string.learn_saved_list, savedIds.size), selected = showSaved && query.isBlank(), onClick = { showSaved = true; query = "" })
                }
            }
        }

        if (query.isNotBlank()) {
            item {
                WillowCard {
                    SectionLabel(text = stringResource(R.string.learn_search_results), color = WillowColors.Plum)
                    if (results.isEmpty()) {
                        Text(
                            text = stringResource(R.string.learn_search_none),
                            style = MaterialTheme.typography.bodyMedium,
                            color = WillowColors.Muted,
                            modifier = Modifier.padding(top = 6.dp)
                        )
                    }
                    results.forEach { match ->
                        Column(modifier = Modifier.fillMaxWidth().padding(top = 12.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    text = highlighted(match.article.title, query),
                                    style = MaterialTheme.typography.titleMedium,
                                    color = WillowColors.Ink,
                                    modifier = Modifier.weight(1f).clickable { onOpenArticle(match.article) }
                                )
                                Text(
                                    text = stringResource(R.string.learn_match_count, match.count),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = WillowColors.Plum
                                )
                            }
                            Text(
                                text = highlighted(match.article.summary, query),
                                style = MaterialTheme.typography.bodySmall,
                                color = WillowColors.Muted,
                                modifier = Modifier.padding(top = 2.dp).clickable { onOpenArticle(match.article) }
                            )
                        }
                    }
                }
            }
        }

        if (query.isBlank() && showSaved) {
            item {
                WillowCard {
                    SectionLabel(text = stringResource(R.string.learn_saved_list, savedIds.size), color = WillowColors.Plum)
                    if (savedArticles.isEmpty()) {
                        Text(
                            text = stringResource(R.string.learn_saved_none),
                            style = MaterialTheme.typography.bodyMedium,
                            color = WillowColors.Muted,
                            modifier = Modifier.padding(top = 6.dp)
                        )
                    }
                    savedArticles.forEach { article ->
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(top = 12.dp).heightIn(min = 48.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f).clickable { onOpenArticle(article) }) {
                                Text(article.title, style = MaterialTheme.typography.titleMedium, color = WillowColors.Ink)
                                Text(article.summary, style = MaterialTheme.typography.bodySmall, color = WillowColors.Muted)
                            }
                            TextButton(onClick = { onToggleSaved(article.id) }) {
                                Text(stringResource(R.string.learn_saved_remove), color = WillowColors.Plum)
                            }
                        }
                    }
                }
            }
        }

        item {
            WillowCard {
                SectionLabel(text = stringResource(R.string.learn_ask_guide), color = WillowColors.Plum)
                Text(
                    text = stringResource(R.string.learn_ask_guide_subtitle),
                    style = MaterialTheme.typography.bodySmall,
                    color = WillowColors.Muted,
                    modifier = Modifier.padding(top = 4.dp)
                )
                GuideFlows.flows.forEach { flow ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 10.dp)
                            .heightIn(min = 48.dp)
                            .clickable { onOpenFlow(flow) },
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(flow.title, style = MaterialTheme.typography.titleMedium, color = WillowColors.Ink)
                            Text(flow.summary, style = MaterialTheme.typography.bodySmall, color = WillowColors.Muted)
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        Icon(
                            Icons.AutoMirrored.Rounded.ArrowForward,
                            contentDescription = stringResource(R.string.learn_cd_open),
                            tint = WillowColors.Plum
                        )
                    }
                }
            }
        }

        if (query.isBlank() && !showSaved) item {
            WillowCard {
                SectionLabel(text = stringResource(R.string.learn_health_library), color = WillowColors.Plum)
                Text(
                    text = pluralStringResource(R.plurals.learn_article_count, HealthLibrary.articles.size, HealthLibrary.articles.size),
                    style = MaterialTheme.typography.bodySmall,
                    color = WillowColors.Muted,
                    modifier = Modifier.padding(top = 4.dp)
                )
                HealthLibrary.articles.forEach { article ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 12.dp)
                            .heightIn(min = 48.dp)
                            .clickable { onOpenArticle(article) },
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f).clickable { onOpenArticle(article) }) {
                            Text(article.title, style = MaterialTheme.typography.titleMedium, color = WillowColors.Ink)
                            Text(article.summary, style = MaterialTheme.typography.bodySmall, color = WillowColors.Muted)
                        }
                        TextButton(onClick = { onToggleSaved(article.id) }) {
                            Text(stringResource(if (article.id in savedIds) R.string.learn_saved_done else R.string.learn_save), color = WillowColors.Plum)
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        Icon(
                            Icons.AutoMirrored.Rounded.ArrowForward,
                            contentDescription = stringResource(R.string.learn_cd_read),
                            tint = WillowColors.Plum,
                            modifier = Modifier.clickable { onOpenArticle(article) }
                        )
                    }
                }
            }
        }

        item {
            Text(
                text = stringResource(R.string.learn_sources_line, HealthLibrary.allSources.joinToString(", ") { it.title.substringBefore(" –") }),
                style = MaterialTheme.typography.bodySmall,
                color = WillowColors.Muted,
                modifier = Modifier.padding(horizontal = 6.dp)
            )
        }
    }
}

private fun highlighted(text: String, query: String): AnnotatedString {
    val spans = LearnSearch.highlight(text, query)
    if (spans.isEmpty()) return AnnotatedString(text)
    return buildAnnotatedString {
        var at = 0
        for (span in spans) {
            if (span.start > at) append(text.substring(at, span.start))
            withStyle(SpanStyle(background = WillowColors.AmberSoft, color = WillowColors.Ink)) {
                append(text.substring(span.start.coerceAtLeast(at), span.end.coerceAtMost(text.length)))
            }
            at = maxOf(at, span.end.coerceAtMost(text.length))
        }
        if (at < text.length) append(text.substring(at))
    }
}

@Composable
private fun ArticleView(article: HealthArticle, saved: Boolean, onToggleSaved: () -> Unit, onBack: () -> Unit) {
    LazyColumn(
        modifier = Modifier.fillMaxSize().background(WillowColors.Cream),
        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth().statusBarsPadding().padding(top = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = onBack) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = stringResource(R.string.action_back), tint = WillowColors.Ink)
                }
                Spacer(modifier = Modifier.width(4.dp))
                Text(stringResource(R.string.learn_health_library), style = MaterialTheme.typography.titleLarge, color = WillowColors.Ink)
            }
        }
        item {
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                Text(article.title, style = MaterialTheme.typography.headlineMedium, color = WillowColors.Ink, modifier = Modifier.weight(1f))
                TextButton(onClick = onToggleSaved) {
                    Text(stringResource(if (saved) R.string.learn_saved_done else R.string.learn_save), color = WillowColors.Plum)
                }
            }
        }
        item {
            Surface(color = WillowColors.AmberSoft, shape = MaterialTheme.shapes.large, modifier = Modifier.fillMaxWidth()) {
                Text(
                    text = HealthLibrary.DISCLAIMER,
                    style = MaterialTheme.typography.bodyMedium,
                    color = WillowColors.Ink,
                    modifier = Modifier.padding(14.dp)
                )
            }
        }
        item {
            WillowCard {
                article.paragraphs.forEachIndexed { index, paragraph ->
                    Text(
                        text = paragraph,
                        style = MaterialTheme.typography.bodyMedium,
                        color = WillowColors.Ink,
                        modifier = Modifier.padding(top = if (index == 0) 0.dp else 10.dp)
                    )
                }
            }
        }
        item {
            SourceLinks(title = stringResource(R.string.learn_sources_for_page), sources = article.sources)
        }
        item {
            TextButton(onClick = onBack, modifier = Modifier.fillMaxWidth()) {
                Text(stringResource(R.string.learn_back_to_learn), color = WillowColors.Plum)
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun GuideFlowView(flow: GuideFlow, onBack: () -> Unit) {
    val context = LocalContext.current
    var answers by remember(flow.id) { mutableStateOf(mapOf<String, Int>()) }
    var submitted by remember(flow.id) { mutableStateOf(false) }
    val complete = GuideFlows.isComplete(flow, answers)
    val outcome = if (submitted && complete) flow.outcome(answers) else null

    LazyColumn(
        modifier = Modifier.fillMaxSize().background(WillowColors.Cream),
        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth().statusBarsPadding().padding(top = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = onBack) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = stringResource(R.string.action_back), tint = WillowColors.Ink)
                }
                Spacer(modifier = Modifier.width(4.dp))
                Text(stringResource(R.string.learn_guide_title), style = MaterialTheme.typography.titleLarge, color = WillowColors.Ink)
            }
        }
        item {
            Text(flow.title, style = MaterialTheme.typography.headlineMedium, color = WillowColors.Ink)
        }
        item {
            Surface(color = WillowColors.AmberSoft, shape = MaterialTheme.shapes.large, modifier = Modifier.fillMaxWidth()) {
                Text(
                    text = HealthLibrary.DISCLAIMER,
                    style = MaterialTheme.typography.bodyMedium,
                    color = WillowColors.Ink,
                    modifier = Modifier.padding(14.dp)
                )
            }
        }

        if (outcome == null) {
            items(flow.questions.size) { index ->
                val question = flow.questions[index]
                WillowCard {
                    SectionLabel(text = stringResource(R.string.learn_question_progress, index + 1, flow.questions.size), color = WillowColors.Plum)
                    Text(
                        text = question.text,
                        style = MaterialTheme.typography.titleMedium,
                        color = WillowColors.Ink,
                        modifier = Modifier.padding(top = 4.dp)
                    )
                    FlowRow(
                        modifier = Modifier.fillMaxWidth().padding(top = 10.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        question.options.forEachIndexed { optionIndex, option ->
                            ChoiceChip(
                                label = option,
                                selected = answers[question.id] == optionIndex,
                                onClick = { answers = answers + (question.id to optionIndex) }
                            )
                        }
                    }
                }
            }
            item {
                Button(
                    onClick = { submitted = true },
                    enabled = complete,
                    shape = CircleShape,
                    modifier = Modifier.fillMaxWidth().height(50.dp)
                ) {
                    Text(if (complete) stringResource(R.string.learn_see_answer) else stringResource(R.string.learn_answer_first))
                }
            }
        } else {
            item {
                WillowCard {
                    SectionLabel(text = stringResource(R.string.learn_what_this_can_mean), color = WillowColors.Plum)
                    Text(
                        text = outcome.title,
                        style = MaterialTheme.typography.titleLarge,
                        color = WillowColors.Ink,
                        modifier = Modifier.padding(top = 4.dp)
                    )
                    outcome.meaning.forEach { line ->
                        Text(
                            text = line,
                            style = MaterialTheme.typography.bodyMedium,
                            color = WillowColors.Ink,
                            modifier = Modifier.padding(top = 8.dp)
                        )
                    }
                }
            }
            item {
                WillowCard {
                    SectionLabel(text = stringResource(R.string.learn_what_to_watch), color = WillowColors.Plum)
                    outcome.watch.forEach { line ->
                        Text(
                            text = stringResource(R.string.learn_bullet, line),
                            style = MaterialTheme.typography.bodyMedium,
                            color = WillowColors.Ink,
                            modifier = Modifier.padding(top = 8.dp)
                        )
                    }
                }
            }
            item {
                Surface(
                    color = if (outcome.urgent) WillowColors.RoseSoft else WillowColors.AmberSoft,
                    shape = MaterialTheme.shapes.large,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        SectionLabel(text = stringResource(R.string.learn_when_see_gp), color = WillowColors.Plum)
                        outcome.seeGp.forEach { line ->
                            Text(
                                text = stringResource(R.string.learn_bullet, line),
                                style = MaterialTheme.typography.bodyMedium,
                                color = WillowColors.Ink,
                                modifier = Modifier.padding(top = 8.dp)
                            )
                        }
                    }
                }
            }
            item {
                Button(
                    onClick = { openSource(context, outcome.source) },
                    shape = CircleShape,
                    modifier = Modifier.fillMaxWidth().height(48.dp)
                ) {
                    Icon(Icons.Rounded.OpenInNew, contentDescription = null, modifier = Modifier.padding(end = 6.dp).height(18.dp))
                    Text(stringResource(R.string.learn_read_on_web, outcome.source.title.substringBefore(" –")))
                }
            }
            item {
                FilledTonalButton(
                    onClick = {
                        answers = emptyMap()
                        submitted = false
                    },
                    shape = CircleShape,
                    modifier = Modifier.fillMaxWidth().height(48.dp)
                ) {
                    Text(stringResource(R.string.learn_start_again))
                }
            }
        }

        item {
            Text(
                text = stringResource(R.string.learn_rules_note),
                style = MaterialTheme.typography.bodySmall,
                color = WillowColors.Muted,
                modifier = Modifier.padding(horizontal = 6.dp)
            )
        }
    }
}

@Composable
private fun SourceLinks(title: String, sources: List<HealthSource>) {
    val context = LocalContext.current
    WillowCard {
        SectionLabel(text = title, color = WillowColors.Plum)
        sources.forEach { source ->
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 10.dp)
                    .clickable { openSource(context, source) }
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        Icons.Rounded.OpenInNew,
                        contentDescription = null,
                        tint = WillowColors.Plum,
                        modifier = Modifier.padding(end = 6.dp).height(16.dp)
                    )
                    Text(source.title, style = MaterialTheme.typography.titleSmall, color = WillowColors.Plum)
                }
                Text(source.url, style = MaterialTheme.typography.bodySmall, color = WillowColors.Muted)
            }
        }
        Text(
            text = stringResource(R.string.learn_source_links_note),
            style = MaterialTheme.typography.bodySmall,
            color = WillowColors.Muted,
            modifier = Modifier.padding(top = 10.dp)
        )
    }
}

/** Opens a public health source in the phone's browser. Only called from a user tap. */
private fun openSource(context: Context, source: HealthSource) {
    val intent = Intent(Intent.ACTION_VIEW, Uri.parse(source.url)).apply {
        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    }
    runCatching { context.startActivity(intent) }.onFailure {
        Toast.makeText(context, context.getString(R.string.learn_no_browser, source.url), Toast.LENGTH_LONG).show()
    }
}
