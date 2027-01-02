package com.mangotini.willow.ui

import android.content.Intent
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.mangotini.willow.R
import com.mangotini.willow.data.PartnerShareCrypto
import com.mangotini.willow.domain.CyclePrediction
import com.mangotini.willow.domain.DayLog
import com.mangotini.willow.domain.PartnerShareContent
import com.mangotini.willow.domain.PartnerShareOptions
import com.mangotini.willow.ui.theme.WillowColors
import java.time.LocalDate

@Composable
fun PartnerShareScreen(
    prediction: CyclePrediction,
    logs: Map<LocalDate, DayLog>,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    var includeSymptoms by remember { mutableStateOf(false) }
    var includeIntimacy by remember { mutableStateOf(false) }
    var includeNotes by remember { mutableStateOf(false) }
    var passphrase by remember { mutableStateOf("") }
    val options = PartnerShareOptions(
        includeSymptoms = includeSymptoms,
        includeIntimacy = includeIntimacy,
        includeNotes = includeNotes,
        passphrase = passphrase.takeIf { it.isNotBlank() }
    )
    val bandLabel = when (prediction.fertilityBand) {
        com.mangotini.willow.domain.FertilityBand.HIGHER_ESTIMATE -> stringResource(R.string.model_fertility_higher)
        com.mangotini.willow.domain.FertilityBand.POSSIBLE -> stringResource(R.string.model_fertility_possible)
        com.mangotini.willow.domain.FertilityBand.OUTSIDE_WINDOW -> stringResource(R.string.model_fertility_outside)
    }
    val text = PartnerShareContent.buildText(prediction, logs, prediction.today, options, bandLabel)
    var disabled by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(WillowColors.Cream)
            .verticalScroll(rememberScrollState())
            .padding(20.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onBack) {
                Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = stringResource(R.string.action_back), tint = WillowColors.Ink)
            }
            Spacer(Modifier.width(4.dp))
            Text(
                text = stringResource(R.string.partner_share_title),
                style = MaterialTheme.typography.headlineMedium,
                color = WillowColors.Ink,
                modifier = Modifier.semantics { heading() }
            )
        }
        Spacer(Modifier.height(12.dp))
        if (disabled) {
            Text(stringResource(R.string.partner_share_disabled_note), color = WillowColors.Muted)
            return@Column
        }
        Text(stringResource(R.string.partner_share_limits), style = MaterialTheme.typography.bodySmall, color = WillowColors.Muted)
        Spacer(Modifier.height(12.dp))
        Text(stringResource(R.string.partner_share_preview), style = MaterialTheme.typography.titleMedium, color = WillowColors.Ink)
        Spacer(Modifier.height(4.dp))
        Text(text, style = MaterialTheme.typography.bodySmall, color = WillowColors.Ink)
        Spacer(Modifier.height(12.dp))
        ToggleRow(stringResource(R.string.partner_share_include_symptoms), includeSymptoms) { includeSymptoms = it }
        ToggleRow(stringResource(R.string.partner_share_include_intimacy), includeIntimacy) { includeIntimacy = it }
        ToggleRow(stringResource(R.string.partner_share_include_notes), includeNotes) { includeNotes = it }
        Spacer(Modifier.height(12.dp))
        OutlinedTextField(
            value = passphrase,
            onValueChange = { passphrase = it },
            label = { Text(stringResource(R.string.partner_share_passphrase)) },
            modifier = Modifier.fillMaxWidth()
        )
        if (passphrase.isBlank()) {
            Text(stringResource(R.string.partner_share_no_passphrase_note), style = MaterialTheme.typography.bodySmall, color = WillowColors.Muted)
        }
        Spacer(Modifier.height(12.dp))
        Button(onClick = {
            val shareText = if (passphrase.isNotBlank()) {
                PartnerShareCrypto.encrypt(text, passphrase)
            } else text
            val intent = Intent(Intent.ACTION_SEND).apply {
                type = "text/plain"
                putExtra(Intent.EXTRA_TEXT, shareText)
            }
            context.startActivity(Intent.createChooser(intent, null))
        }, modifier = Modifier.fillMaxWidth()) {
            Text(stringResource(R.string.partner_share_generate))
        }
        Spacer(Modifier.height(8.dp))
        Button(onClick = { disabled = true }, modifier = Modifier.fillMaxWidth()) {
            Text(stringResource(R.string.partner_share_disable))
        }
    }
}

@Composable
private fun ToggleRow(label: String, value: Boolean, onChange: (Boolean) -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(label, modifier = Modifier.weight(1f), color = WillowColors.Ink)
        Switch(checked = value, onCheckedChange = onChange)
    }
}
