package com.parkingsolvers.smartpark.ui.components

import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.parkingsolvers.smartpark.BuildConfig
import com.parkingsolvers.smartpark.atualizacao.AtualizacaoService
import com.parkingsolvers.smartpark.rede.VersaoAppApiResponse
import kotlinx.coroutines.launch

@Composable
fun AtualizacaoDisponivelDialog(
    versao: VersaoAppApiResponse,
    atualizacaoService: AtualizacaoService,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var baixando by remember { mutableStateOf(false) }
    var progresso by remember { mutableStateOf<Float?>(null) }
    var erro by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = { if (!baixando && !versao.obrigatoria) onDismiss() },
        title = { Text("Nova versão disponível") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                StatusBadge(
                    texto = "v${BuildConfig.VERSION_NAME} → v${versao.versionName}",
                    tone = BadgeTone.INFO
                )

                if (versao.notas.isNotBlank()) {
                    Text(
                        text = versao.notas,
                        style = MaterialTheme.typography.bodyMedium
                    )
                }

                if (baixando) {
                    Text(
                        text = progresso?.let { "Baixando atualização (${(it * 100).toInt()}%)..." }
                            ?: "Baixando atualização...",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.primary
                    )
                    if (progresso != null) {
                        LinearProgressIndicator(
                            progress = { progresso!! },
                            modifier = Modifier.fillMaxWidth()
                        )
                    } else {
                        LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
                    }
                }

                erro?.let { msg ->
                    Text(
                        text = msg,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error
                    )
                    OutlinedButton(
                        onClick = {
                            runCatching { atualizacaoService.abrirNoNavegador(context, versao.downloadUrl) }
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Abrir no navegador")
                    }
                }
            }
        },
        confirmButton = {
            val interaction = remember { MutableInteractionSource() }
            Button(
                enabled = !baixando,
                interactionSource = interaction,
                modifier = Modifier.escalaAoPressionar(interaction),
                onClick = {
                    scope.launch {
                        baixando = true
                        progresso = 0f
                        erro = null
                        try {
                            val apk = atualizacaoService.baixarApk(
                                context = context,
                                downloadUrl = versao.downloadUrl,
                                onProgresso = { p -> progresso = p }
                            )
                            baixando = false
                            atualizacaoService.instalarApk(context, apk)
                            if (!versao.obrigatoria) onDismiss()
                        } catch (e: Exception) {
                            baixando = false
                            erro = e.message ?: "Não foi possível instalar automaticamente. Use o botão abaixo para baixar pelo navegador."
                        }
                    }
                }
            ) {
                Text(if (baixando) "Baixando..." else "Atualizar agora")
            }
        },
        dismissButton = {
            if (!versao.obrigatoria && !baixando) {
                TextButton(onClick = onDismiss) {
                    Text("Depois")
                }
            }
        }
    )
}
