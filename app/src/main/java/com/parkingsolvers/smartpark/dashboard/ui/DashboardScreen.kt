package com.parkingsolvers.smartpark.dashboard.ui

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.EvStation
import androidx.compose.material.icons.filled.FileDownload
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.parkingsolvers.smartpark.dashboard.model.PeriodoDashboard
import com.parkingsolvers.smartpark.dashboard.service.FormatoExportacao
import com.parkingsolvers.smartpark.dashboard.service.TipoExportacao
import com.parkingsolvers.smartpark.ui.components.BadgeTone
import com.parkingsolvers.smartpark.ui.components.FeedbackAnimado
import com.parkingsolvers.smartpark.ui.components.PageHeader
import com.parkingsolvers.smartpark.ui.components.SmartParkCard
import com.parkingsolvers.smartpark.ui.components.SmartParkMotion
import com.parkingsolvers.smartpark.ui.components.StatusBadge
import com.parkingsolvers.smartpark.ui.components.escalaAoPressionar
import com.parkingsolvers.smartpark.ui.theme.OcreContainer
import com.parkingsolvers.smartpark.ui.theme.OcreSinal

@Composable
fun DashboardScreen(
    viewModel: DashboardViewModel,
    podeConfigurarVagas: Boolean = false,
    podeExportarDados: Boolean = true
) {
    val dados by viewModel.dashboard.collectAsState()
    val periodo by viewModel.periodo.collectAsState()
    val uiState by viewModel.uiState.collectAsState()
    val context = LocalContext.current
    var mostrarDialogoCapacidade by remember { mutableStateOf(false) }
    var mostrarDialogoExportacao by remember { mutableStateOf(false) }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Spacer(modifier = Modifier.height(8.dp))
            PageHeader(
                titulo = "Ocupação do campus",
                subtitulo = "Monitoramento de servidores, visitantes externos, recarga elétrica e turnos"
            )
        }

        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    PeriodoDashboard.entries.forEach { opcao ->
                        FilterChip(
                            selected = periodo == opcao,
                            onClick = { viewModel.selecionarPeriodo(opcao) },
                            label = {
                                Text(
                                    text = opcao.label,
                                    maxLines = 1,
                                    softWrap = false
                                )
                            }
                        )
                    }
                }
                if (podeConfigurarVagas && dados != null) {
                    Spacer(modifier = Modifier.width(8.dp))
                    val vagasInteraction = remember { MutableInteractionSource() }
                    TextButton(
                        onClick = {
                            viewModel.limparErrosConfiguracao()
                            mostrarDialogoCapacidade = true
                        },
                        interactionSource = vagasInteraction,
                        modifier = Modifier.escalaAoPressionar(vagasInteraction)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Tune,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = "Vagas",
                            maxLines = 1,
                            softWrap = false
                        )
                    }
                }
            }
        }

        if (podeExportarDados && dados != null) {
            item {
                val exportarInteraction = remember { MutableInteractionSource() }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End
                ) {
                    OutlinedButton(
                        onClick = {
                            viewModel.limparErrosExportacao()
                            mostrarDialogoExportacao = true
                        },
                        interactionSource = exportarInteraction,
                        modifier = Modifier.escalaAoPressionar(exportarInteraction)
                    ) {
                        Icon(
                            imageVector = Icons.Default.FileDownload,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Exportar dados (${periodo.label})", maxLines = 1, softWrap = false)
                    }
                }
            }
        }

        item {
            FeedbackAnimado(mensagem = uiState.mensagemFeedback)
        }

        if (dados == null) {
            item {
                Text(
                    text = "Carregando indicadores do estacionamento...",
                    style = MaterialTheme.typography.bodyMedium
                )
            }
        } else {
            val dashboard = dados!!
            val servidoresNoPatio = (dashboard.veiculosNoCampusAgora - dashboard.visitantesNoCampusAgora).coerceAtLeast(0)

            item {
                val progressoGeral by animateFloatAsState(
                    targetValue = dashboard.percentualOcupacaoAtual,
                    animationSpec = tween(500, easing = SmartParkMotion.CurvaPadrao),
                    label = "progresso_geral_admin"
                )
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.primary
                ) {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.Bottom
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Veículos no pátio agora (${dashboard.vagasLivresAgora} livres)",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.85f)
                                )
                                Text(
                                    text = "${dashboard.veiculosNoCampusAgora} de ${dashboard.capacidadeTotal} vagas",
                                    style = MaterialTheme.typography.headlineMedium,
                                    color = MaterialTheme.colorScheme.onPrimary
                                )
                            }
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "${(dashboard.percentualOcupacaoAtual * 100).toInt()}%",
                                style = MaterialTheme.typography.headlineSmall,
                                color = MaterialTheme.colorScheme.onPrimary,
                                maxLines = 1,
                                softWrap = false
                            )
                        }

                        LinearProgressIndicator(
                            progress = { progressoGeral },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(6.dp),
                            color = MaterialTheme.colorScheme.onPrimary,
                            trackColor = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.25f)
                        )

                        Text(
                            text = "$servidoresNoPatio de servidores e ${dashboard.visitantesNoCampusAgora} de visitantes externos",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.9f)
                        )
                    }
                }
            }

            if (dashboard.veiculosEsquecidosAgora > 0) {
                item {
                    SmartParkCard(
                        modifier = Modifier.fillMaxWidth(),
                        containerColor = OcreContainer,
                        borderColor = OcreSinal.copy(alpha = 0.55f)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(14.dp),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Default.Warning,
                                contentDescription = null,
                                tint = OcreSinal
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "${dashboard.veiculosEsquecidosAgora} veículo(s) com entrada em dia anterior",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = OcreSinal
                                )
                                Text(
                                    text = "Ainda constam sem baixa de saída. Verifique Portaria ou Visitantes.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = OcreSinal.copy(alpha = 0.9f)
                                )
                            }
                        }
                    }
                }
            }

            item {
                val lotadoEletrico = dashboard.capacidadeCarregamentoEletrico > 0 &&
                    dashboard.vagasEletricasOcupadasAgora >= dashboard.capacidadeCarregamentoEletrico
                val progressoEletrico by animateFloatAsState(
                    targetValue = dashboard.percentualEletricasAtual,
                    animationSpec = tween(500, easing = SmartParkMotion.CurvaPadrao),
                    label = "progresso_eletrico_admin"
                )
                SmartParkCard(
                    modifier = Modifier.fillMaxWidth(),
                    borderColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                modifier = Modifier.weight(1f),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.Default.EvStation,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(22.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = "Carregamento de veículos elétricos",
                                    style = MaterialTheme.typography.titleSmall,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Spacer(modifier = Modifier.width(8.dp))
                            StatusBadge(
                                texto = if (lotadoEletrico) "Lotado" else "${dashboard.vagasEletricasLivresAgora} livre(s)",
                                tone = if (lotadoEletrico) BadgeTone.ALERTA else BadgeTone.SUCESSO
                            )
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.Bottom
                        ) {
                            Text(
                                text = "${dashboard.vagasEletricasOcupadasAgora} de ${dashboard.capacidadeCarregamentoEletrico} vagas em uso",
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.weight(1f)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "${(dashboard.percentualEletricasAtual * 100).toInt()}%",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                softWrap = false
                            )
                        }

                        LinearProgressIndicator(
                            progress = { progressoEletrico },
                            modifier = Modifier.fillMaxWidth()
                        )

                        if (podeConfigurarVagas) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "Estrutura expansível conforme novas estações",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.weight(1f)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                val expandirInteraction = remember { MutableInteractionSource() }
                                OutlinedButton(
                                    onClick = {
                                        viewModel.limparErrosConfiguracao()
                                        mostrarDialogoCapacidade = true
                                    },
                                    interactionSource = expandirInteraction,
                                    modifier = Modifier.escalaAoPressionar(expandirInteraction)
                                ) {
                                    Text("Expandir", maxLines = 1, softWrap = false)
                                }
                            }
                        }
                    }
                }
            }

            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    MetricaCard(
                        titulo = "Vagas exclusivas",
                        valor = "${dashboard.vagasExclusivasOcupadasAgora}/${dashboard.capacidadeExclusivas}",
                        subtitulo = "${dashboard.vagasExclusivasLivresAgora} livres agora",
                        modifier = Modifier.weight(1f)
                    )
                    MetricaCard(
                        titulo = "Visitantes externos",
                        valor = dashboard.visitantesNoCampusAgora.toString(),
                        subtitulo = "${dashboard.totalVisitantesPeriodo} no período",
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    MetricaCard(
                        titulo = "Servidores ativos",
                        valor = dashboard.totalServidoresAtivos.toString(),
                        subtitulo = "${dashboard.totalVeiculosAtivos} veículos ativos",
                        modifier = Modifier.weight(1f)
                    )
                    MetricaCard(
                        titulo = "Temporários",
                        valor = dashboard.totalTemporariosVigentes.toString(),
                        subtitulo = "vigentes hoje",
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            item {
                SmartParkCard(modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Text(
                            text = "Movimentação por turno",
                            style = MaterialTheme.typography.titleMedium
                        )
                        Text(
                            text = "${dashboard.totalEntradasPeriodo} entradas em ${dashboard.diasComMovimento} dia(s). " +
                                "A barra compara a média diária de entradas do turno com as ${dashboard.capacidadeTotal} vagas.",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        dashboard.ocupacaoPorTurno.forEach { item ->
                            val progressoTurno by animateFloatAsState(
                                targetValue = item.percentualLotacao,
                                animationSpec = tween(500, easing = SmartParkMotion.CurvaPadrao),
                                label = "turno_${item.turno.name}"
                            )
                            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "${item.turno.label} (${item.turno.faixaHorario})",
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = FontWeight.Medium,
                                        modifier = Modifier.weight(1f)
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = "${item.totalEntradas} entradas (${(item.percentualLotacao * 100).toInt()}%)",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        softWrap = false
                                    )
                                }
                                LinearProgressIndicator(
                                    progress = { progressoTurno },
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }
                        }
                    }
                }
            }

            item {
                SmartParkCard(modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(
                            text = "Uso por tipo de vaga",
                            style = MaterialTheme.typography.titleMedium
                        )
                        dashboard.usoPorTipoVaga.forEachIndexed { index, vaga ->
                            if (index > 0) {
                                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = vaga.tipoVaga.label,
                                    style = MaterialTheme.typography.bodyMedium,
                                    modifier = Modifier.weight(1f)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = "${vaga.ocupadasAgora} ocupadas agora (${vaga.totalRegistros} no período)",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }
        }

        item { Spacer(modifier = Modifier.height(16.dp)) }
    }

    if (mostrarDialogoCapacidade && dados != null) {
        ConfigurarVagasDialog(
            capacidadeTotalAtual = dados!!.capacidadeTotal,
            capacidadeExclusivasAtual = dados!!.capacidadeExclusivas,
            capacidadeEletricasAtual = dados!!.capacidadeCarregamentoEletrico,
            erroGeral = uiState.erroConfiguracao,
            errosCampos = uiState.errosCampos,
            onDismiss = { mostrarDialogoCapacidade = false },
            onSalvar = { total, exclusivas, eletricas ->
                viewModel.atualizarCapacidades(
                    capacidadeTotal = total,
                    capacidadeExclusivas = exclusivas,
                    capacidadeCarregamentoEletrico = eletricas,
                    onSucesso = { mostrarDialogoCapacidade = false }
                )
            }
        )
    }

    if (mostrarDialogoExportacao) {
        ExportarDadosDialog(
            periodoLabel = periodo.label,
            exportando = uiState.exportando,
            erro = uiState.erroExportacao,
            onDismiss = { if (!uiState.exportando) mostrarDialogoExportacao = false },
            onExportar = { tipo, formato ->
                viewModel.exportarDados(
                    context = context,
                    tipo = tipo,
                    formato = formato,
                    onSucesso = { mostrarDialogoExportacao = false }
                )
            }
        )
    }
}

@Composable
private fun ExportarDadosDialog(
    periodoLabel: String,
    exportando: Boolean,
    erro: String?,
    onDismiss: () -> Unit,
    onExportar: (TipoExportacao, FormatoExportacao) -> Unit
) {
    var tipoSelecionado by remember { mutableStateOf(TipoExportacao.OCUPACAO) }
    var formatoSelecionado by remember { mutableStateOf(FormatoExportacao.CSV) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Exportar dados ($periodoLabel)") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = "Gere um arquivo para abrir em planilhas ou compartilhar com outros aplicativos.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                Text("Dados a exportar:", style = MaterialTheme.typography.labelMedium)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    TipoExportacao.entries.forEach { tipo ->
                        FilterChip(
                            selected = tipoSelecionado == tipo,
                            onClick = { if (!exportando) tipoSelecionado = tipo },
                            label = { Text(tipo.label, maxLines = 1, softWrap = false) }
                        )
                    }
                }

                Text("Formato do arquivo:", style = MaterialTheme.typography.labelMedium)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FormatoExportacao.entries.forEach { formato ->
                        FilterChip(
                            selected = formatoSelecionado == formato,
                            onClick = { if (!exportando) formatoSelecionado = formato },
                            label = { Text(formato.label, maxLines = 1, softWrap = false) }
                        )
                    }
                }

                if (exportando) {
                    LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
                }

                FeedbackAnimado(mensagem = erro, ehErro = true)
            }
        },
        confirmButton = {
            val interaction = remember { MutableInteractionSource() }
            Button(
                onClick = { onExportar(tipoSelecionado, formatoSelecionado) },
                enabled = !exportando,
                interactionSource = interaction,
                modifier = Modifier.escalaAoPressionar(interaction)
            ) {
                Text(if (exportando) "Gerando..." else "Exportar e compartilhar")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, enabled = !exportando) {
                Text("Cancelar")
            }
        }
    )
}

@Composable
private fun ConfigurarVagasDialog(
    capacidadeTotalAtual: Int,
    capacidadeExclusivasAtual: Int,
    capacidadeEletricasAtual: Int,
    erroGeral: String?,
    errosCampos: Map<String, String>,
    onDismiss: () -> Unit,
    onSalvar: (total: Int, exclusivas: Int, eletricas: Int) -> Unit
) {
    var totalTexto by remember { mutableStateOf(capacidadeTotalAtual.toString()) }
    var exclusivasTexto by remember { mutableStateOf(capacidadeExclusivasAtual.toString()) }
    var eletricas by remember { mutableIntStateOf(capacidadeEletricasAtual) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Capacidade e expansão de vagas") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = "Ajuste as vagas de carregamento de veículos elétricos conforme a expansão do campus (padrão inicial: 2 vagas).",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Carregamento elétrico",
                            style = MaterialTheme.typography.titleSmall
                        )
                        Text(
                            text = "Expanda para mais estações",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        val menosInteraction = remember { MutableInteractionSource() }
                        val maisInteraction = remember { MutableInteractionSource() }
                        FilledTonalIconButton(
                            onClick = { if (eletricas > 0) eletricas-- },
                            interactionSource = menosInteraction,
                            modifier = Modifier.escalaAoPressionar(menosInteraction, 0.92f)
                        ) {
                            Icon(Icons.Default.Remove, contentDescription = "Diminuir vaga elétrica")
                        }
                        Text(
                            text = eletricas.toString(),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        FilledTonalIconButton(
                            onClick = { eletricas++ },
                            interactionSource = maisInteraction,
                            modifier = Modifier.escalaAoPressionar(maisInteraction, 0.92f)
                        ) {
                            Icon(Icons.Default.Add, contentDescription = "Expandir vaga elétrica")
                        }
                    }
                }

                OutlinedTextField(
                    value = totalTexto,
                    onValueChange = { totalTexto = it.filter { c -> c.isDigit() }.take(4) },
                    label = { Text("Capacidade total do pátio") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    isError = errosCampos.containsKey("capacidadeTotal"),
                    supportingText = errosCampos["capacidadeTotal"]?.let { { Text(it) } },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = exclusivasTexto,
                    onValueChange = { exclusivasTexto = it.filter { c -> c.isDigit() }.take(4) },
                    label = { Text("Vagas exclusivas (PCD, Idoso, Oficial)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    isError = errosCampos.containsKey("capacidadeExclusivas"),
                    supportingText = errosCampos["capacidadeExclusivas"]?.let { { Text(it) } },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                erroGeral?.let {
                    Text(
                        text = it,
                        color = MaterialTheme.colorScheme.error,
                        style = MaterialTheme.typography.bodySmall
                    )
                }
            }
        },
        confirmButton = {
            val salvarInteraction = remember { MutableInteractionSource() }
            Button(
                onClick = {
                    onSalvar(
                        totalTexto.toIntOrNull() ?: 0,
                        exclusivasTexto.toIntOrNull() ?: -1,
                        eletricas
                    )
                },
                interactionSource = salvarInteraction,
                modifier = Modifier.escalaAoPressionar(salvarInteraction)
            ) {
                Text("Salvar capacidades")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancelar") }
        }
    )
}

@Composable
private fun MetricaCard(
    titulo: String,
    valor: String,
    subtitulo: String,
    modifier: Modifier = Modifier
) {
    SmartParkCard(modifier = modifier) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Text(
                text = titulo,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                text = valor,
                style = MaterialTheme.typography.headlineSmall,
                color = MaterialTheme.colorScheme.primary
            )
            Text(
                text = subtitulo,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}
