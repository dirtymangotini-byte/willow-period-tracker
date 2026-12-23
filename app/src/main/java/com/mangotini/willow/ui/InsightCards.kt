package com.mangotini.willow.ui

import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.mangotini.willow.R
import com.mangotini.willow.domain.InsightCard
import com.mangotini.willow.ui.components.SectionLabel
import com.mangotini.willow.ui.components.WillowCard
import com.mangotini.willow.ui.theme.WillowColors

/**
 * One plain-English insight card. The title is marked as a heading for screen readers, and the
 * card always shows how many cycles it is based on. Colour is never the only signal: the
 * "not enough history" state says so in words.
 */
@Composable
fun InsightCardItem(card: InsightCard, modifier: Modifier = Modifier) {
    WillowCard(
        modifier = modifier,
        containerColor = if (card.hasEnough) MaterialTheme.colorScheme.surface else WillowColors.Sand
    ) {
        SectionLabel(
            text = stringResource(if (card.hasEnough) R.string.insightcard_label else R.string.insightcard_not_enough_history),
            color = if (card.hasEnough) WillowColors.Plum else WillowColors.Muted
        )
        Text(
            text = card.title,
            style = MaterialTheme.typography.titleMedium,
            color = WillowColors.Ink,
            modifier = Modifier.padding(top = 4.dp).semantics { heading() }
        )
        Text(
            text = card.body,
            style = MaterialTheme.typography.bodyMedium,
            color = WillowColors.Muted,
            modifier = Modifier.padding(top = 6.dp)
        )
        Text(
            text = card.basis,
            style = MaterialTheme.typography.bodySmall,
            color = WillowColors.Muted,
            modifier = Modifier.padding(top = 8.dp)
        )
    }
}
