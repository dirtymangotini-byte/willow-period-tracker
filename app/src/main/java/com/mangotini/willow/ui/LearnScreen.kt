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
import androidx.compose.foundation.layout.padding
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.mangotini.willow.domain.GuideFlow
import com.mangotini.willow.domain.GuideFlows
import com.mangotini.willow.domain.HealthArticle
import com.mangotini.willow.domain.HealthLibrary
import com.mangotini.willow.domain.HealthSource
import com.mangotini.willow.ui.components.ChoiceChip
import com.mangotini.willow.ui.components.SectionLabel
import com.mangotini.willow.ui.components.WillowCard
import com.mangotini.willow.ui.theme.WillowColors

/**
 * The offline Learn section: short bundled articles and a small rule-based guide. Nothing on
 * this screen uses the network. Source links open in the phone's browser only when tapped.
 */
@Composable
fun LearnScreen(onBack: () -> Unit) {
    var articleId by remember { mutableStateOf<String?>(null) }
    var flowId by remember { mutableStateOf<String?>(null) }

    val article = articleId?.let { HealthLibrary.articleById(it) }
    val flow = flowId?.let { GuideFlows.flowById(it) }

    when {
        article != null -> ArticleView(article = article, onBack = { articleId = null })
        flow != null -> GuideFlowView(flow = flow, onBack = { flowId = null })
        else -> LearnHome(
            onBack = onBack,
            onOpenArticle = { articleId = it.id },
            onOpenFlow = { flowId = it.id }
        )
    }
}

@Composable
private fun LearnHome(
    onBack: () -> Unit,
    onOpenArticle: (HealthArticle) -> Unit,
    onOpenFlow: (GuideFlow) -> Unit
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize().background(WillowColors.Cream),
        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth().padding(top = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = onBack) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back", tint = WillowColors.Ink)
                }
                Spacer(modifier = Modifier.width(4.dp))
                Column {
                    Text("Learn", style = MaterialTheme.typography.headlineMedium, color = WillowColors.Ink)
                    Text(
                        "Short health articles and a simple guide. Works offline.",
                        style = MaterialTheme.typography.bodySmall,
                        color = WillowColors.Muted
                    )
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
                SectionLabel(text = "Ask the guide", color = WillowColors.Plum)
                Text(
                    text = "Pick a question. The guide asks 3 short questions and gives one answer. No AI, no internet.",
                    style = MaterialTheme.typography.bodySmall,
                    color = WillowColors.Muted,
                    modifier = Modifier.padding(top = 4.dp)
                )
                GuideFlows.flows.forEach { flow ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 10.dp)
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
                            contentDescription = "Open",
                            tint = WillowColors.Plum
                        )
                    }
                }
            }
        }

        item {
            WillowCard {
                SectionLabel(text = "Health library", color = WillowColors.Plum)
                Text(
                    text = "${HealthLibrary.articles.size} short articles, written in plain English.",
                    style = MaterialTheme.typography.bodySmall,
                    color = WillowColors.Muted,
                    modifier = Modifier.padding(top = 4.dp)
                )
                HealthLibrary.articles.forEach { article ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 12.dp)
                            .clickable { onOpenArticle(article) },
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(article.title, style = MaterialTheme.typography.titleMedium, color = WillowColors.Ink)
                            Text(article.summary, style = MaterialTheme.typography.bodySmall, color = WillowColors.Muted)
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        Icon(
                            Icons.AutoMirrored.Rounded.ArrowForward,
                            contentDescription = "Read",
                            tint = WillowColors.Plum
                        )
                    }
                }
            }
        }

        item {
            Text(
                text = "Sources: " + HealthLibrary.allSources.joinToString(", ") { it.title.substringBefore(" –") } + ". Links open in your browser.",
                style = MaterialTheme.typography.bodySmall,
                color = WillowColors.Muted,
                modifier = Modifier.padding(horizontal = 6.dp)
            )
        }
    }
}

@Composable
private fun ArticleView(article: HealthArticle, onBack: () -> Unit) {
    LazyColumn(
        modifier = Modifier.fillMaxSize().background(WillowColors.Cream),
        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth().padding(top = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = onBack) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back", tint = WillowColors.Ink)
                }
                Spacer(modifier = Modifier.width(4.dp))
                Text("Health library", style = MaterialTheme.typography.titleLarge, color = WillowColors.Ink)
            }
        }
        item {
            Text(article.title, style = MaterialTheme.typography.headlineMedium, color = WillowColors.Ink)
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
            SourceLinks(title = "Sources for this page", sources = article.sources)
        }
        item {
            TextButton(onClick = onBack, modifier = Modifier.fillMaxWidth()) {
                Text("Back to Learn", color = WillowColors.Plum)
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
                modifier = Modifier.fillMaxWidth().padding(top = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = onBack) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back", tint = WillowColors.Ink)
                }
                Spacer(modifier = Modifier.width(4.dp))
                Text("Guide", style = MaterialTheme.typography.titleLarge, color = WillowColors.Ink)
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
                    SectionLabel(text = "Question ${index + 1} of ${flow.questions.size}", color = WillowColors.Plum)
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
                    Text(if (complete) "See the answer" else "Answer the questions first")
                }
            }
        } else {
            item {
                WillowCard {
                    SectionLabel(text = "What this can mean", color = WillowColors.Plum)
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
                    SectionLabel(text = "What to watch", color = WillowColors.Plum)
                    outcome.watch.forEach { line ->
                        Text(
                            text = "• $line",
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
                        SectionLabel(text = "When to see a GP", color = WillowColors.Plum)
                        outcome.seeGp.forEach { line ->
                            Text(
                                text = "• $line",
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
                    Text("Read ${outcome.source.title.substringBefore(" –")} on the web")
                }
            }
            item {
                FilledTonalButton(
                    onClick = {
                        answers = emptyMap()
                        submitted = false
                    },
                    shape = CircleShape,
                    modifier = Modifier.fillMaxWidth().height(46.dp)
                ) {
                    Text("Start again")
                }
            }
        }

        item {
            Text(
                text = "Your answers are checked against fixed rules on this phone. Nothing is sent anywhere.",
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
            text = "Links open in your browser. Willow itself never opens the internet for these pages.",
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
        Toast.makeText(context, "No browser found to open ${source.url}", Toast.LENGTH_LONG).show()
    }
}
