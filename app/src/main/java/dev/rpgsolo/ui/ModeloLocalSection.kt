package dev.rpgsolo.ui

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import dev.rpgsolo.R
import dev.rpgsolo.llm.ModelCardState
import dev.rpgsolo.llm.ModelSpec
import dev.rpgsolo.llm.ModelStatus
import dev.rpgsolo.llm.ModelText

/**
 * 5.3.2: gerenciamento do modelo GGUF do narrador local. Mostra o estado de cada modelo do catálogo (ausente, instalado
 * verificado, instalado não verificado, instalando) e oferece importar o arquivo, baixar/retomar (só com endereço e hash
 * oficiais), cancelar e remover. A lógica e as mensagens vêm do `ModelManager` (testado em JVM); aqui só se desenha.
 */
@Composable
fun ModeloLocalSection(model: AppModel) {
    val cards = model.localModelCards()
    var pendingImport by remember { mutableStateOf<ModelSpec?>(null) }
    var confirmRemove by remember { mutableStateOf<ModelSpec?>(null) }
    val picker =
        rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
            val spec = pendingImport
            pendingImport = null
            if (uri != null && spec != null) model.importLocalModel(spec, uri)
        }
    SectionTitle(stringResource(R.string.model_local_title), stringResource(R.string.model_local_supporting))
    cards.forEach { card ->
        ModeloLocalCard(
            card = card,
            onImport = {
                pendingImport = card.spec
                picker.launch(arrayOf("application/octet-stream", "*/*"))
            },
            onDownload = { model.downloadLocalModel(card.spec) },
            onCancel = model::cancelLocalModelInstall,
            onRemove = { confirmRemove = card.spec },
        )
    }
    confirmRemove?.let { spec ->
        AlertDialog(
            onDismissRequest = { confirmRemove = null },
            title = { Text(stringResource(R.string.model_local_remove_title)) },
            text = { Text(stringResource(R.string.model_local_remove_text, spec.displayName)) },
            confirmButton = {
                TextButton(onClick = {
                    model.removeLocalModel(spec)
                    confirmRemove = null
                }) { Text(stringResource(R.string.model_local_remove)) }
            },
            dismissButton = {
                TextButton(onClick = { confirmRemove = null }) { Text(stringResource(R.string.model_local_keep)) }
            },
        )
    }
}

@Composable
private fun ModeloLocalCard(
    card: ModelCardState,
    onImport: () -> Unit,
    onDownload: () -> Unit,
    onCancel: () -> Unit,
    onRemove: () -> Unit,
) {
    val installing = card.status == ModelStatus.INSTALLING
    val accent =
        when (card.status) {
            ModelStatus.VERIFIED -> MaterialTheme.colorScheme.tertiary
            ModelStatus.UNVERIFIED -> MaterialTheme.colorScheme.secondary
            else -> null
        }
    AppCard(accent = accent) {
        Text(card.spec.displayName, style = MaterialTheme.typography.titleMedium)
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            when (card.status) {
                ModelStatus.ABSENT -> Pill(stringResource(R.string.model_local_status_absent), MaterialTheme.colorScheme.secondary)
                ModelStatus.VERIFIED -> Pill(stringResource(R.string.model_local_status_verified), MaterialTheme.colorScheme.tertiary)
                ModelStatus.UNVERIFIED -> Pill(stringResource(R.string.model_local_status_unverified), MaterialTheme.colorScheme.secondary)
                ModelStatus.INSTALLING -> Pill(stringResource(R.string.model_local_status_installing))
            }
        }
        card.spec.sizeBytes?.let { Muted(stringResource(R.string.model_local_official_size, ModelText.size(it))) }
        card.installed?.let {
            Muted(stringResource(R.string.model_local_installed_info, ModelText.size(it.sizeBytes), ModelText.shortHash(it.sha256)))
            if (!it.verified) Muted(stringResource(R.string.model_local_unverified_help))
        }
        if (installing) {
            val fraction = card.progressFraction
            if (fraction != null) {
                LinearProgressIndicator(progress = { fraction }, modifier = Modifier.fillMaxWidth())
            } else {
                LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
            }
            Muted(stringResource(R.string.model_local_progress, ModelText.size(card.progressBytes)))
            TextButton(modifier = Modifier.fillMaxWidth(), onClick = onCancel) { Text(stringResource(R.string.model_local_cancel)) }
        } else {
            if (card.canResume) Muted(stringResource(R.string.model_local_resume_help))
            if (card.canDownload && card.installed == null) {
                Button(modifier = Modifier.fillMaxWidth(), onClick = onDownload) {
                    Text(stringResource(if (card.canResume) R.string.model_local_resume else R.string.model_local_download))
                }
            } else if (card.installed == null) {
                Muted(stringResource(R.string.model_local_download_unavailable))
            }
            Button(modifier = Modifier.fillMaxWidth(), onClick = onImport) {
                Text(stringResource(if (card.installed == null) R.string.model_local_import else R.string.model_local_replace))
            }
            if (card.installed != null || card.canResume) {
                TextButton(modifier = Modifier.fillMaxWidth(), onClick = onRemove) { Text(stringResource(R.string.model_local_remove)) }
            }
        }
        card.error?.let { ErrorText(it) }
        if (card.installed != null && !card.engineReady) Muted(stringResource(R.string.model_local_engine_pending))
    }
}
