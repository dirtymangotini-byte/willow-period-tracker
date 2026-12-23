package com.mangotini.willow.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.mangotini.willow.R
import com.mangotini.willow.health.HealthConnectRationale
import com.mangotini.willow.ui.components.LogoMark
import com.mangotini.willow.ui.theme.WillowColors

/**
 * The plain-English list of Health Connect data types and what each one is used for.
 * Shared by the Settings confirmation dialog and the rationale activity.
 */
@Composable
fun HealthRationaleList(modifier: Modifier = Modifier) {
    Column(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        HealthConnectRationale.items.forEach { item ->
            Column(modifier = Modifier.fillMaxWidth()) {
                Text(
                    text = item.title,
                    style = MaterialTheme.typography.titleSmall,
                    color = WillowColors.Ink
                )
                Text(
                    text = item.purpose,
                    style = MaterialTheme.typography.bodySmall,
                    color = WillowColors.Muted,
                    modifier = Modifier.padding(top = 2.dp)
                )
            }
        }
        Text(
            text = HealthConnectRationale.NOT_SHARED,
            style = MaterialTheme.typography.bodySmall,
            color = WillowColors.Ink
        )
        Text(
            text = HealthConnectRationale.STAYS_ON_PHONE,
            style = MaterialTheme.typography.bodySmall,
            color = WillowColors.Ink
        )
    }
}

/**
 * Full-screen rationale. Health Connect opens it from the privacy policy link on the
 * permission screen, on Android 14 and newer and on Android 8 to 13.
 */
@Composable
fun HealthPermissionsRationaleScreen(onClose: () -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(WillowColors.Cream)
            .verticalScroll(rememberScrollState())
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(horizontal = 20.dp, vertical = 18.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            LogoMark(modifier = Modifier.size(40.dp))
            Spacer(modifier = Modifier.width(10.dp))
            Text(
                text = stringResource(R.string.healthrat_title),
                style = MaterialTheme.typography.headlineSmall,
                color = WillowColors.Ink,
                modifier = Modifier.semantics { heading() }
            )
        }
        Text(
            text = stringResource(R.string.healthrat_intro),
            style = MaterialTheme.typography.bodyMedium,
            color = WillowColors.Muted,
            modifier = Modifier.padding(top = 10.dp, bottom = 14.dp)
        )
        HealthRationaleList()
        Button(
            onClick = onClose,
            shape = CircleShape,
            modifier = Modifier.fillMaxWidth().padding(top = 18.dp).height(48.dp)
        ) {
            Text(stringResource(R.string.action_close))
        }
    }
}
