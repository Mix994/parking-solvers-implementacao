package com.parkingsolvers.smartpark.dashboard.service

import android.content.Context
import android.content.Intent
import androidx.core.content.FileProvider
import com.parkingsolvers.smartpark.dashboard.model.PeriodoDashboard
import com.parkingsolvers.smartpark.rede.ApiErrorMapper
import com.parkingsolvers.smartpark.rede.SmartParkApi
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

enum class TipoExportacao(val path: String, val label: String) {
    OCUPACAO("ocupacao", "Resumo de ocupação"),
    MOVIMENTACOES("movimentacoes", "Movimentações"),
    VISITANTES("visitantes", "Visitantes")
}

enum class FormatoExportacao(val extensao: String, val label: String, val mimeType: String) {
    CSV("csv", "CSV (Planilhas)", "text/csv"),
    JSON("json", "JSON (Outros apps)", "application/json")
}

class ExportacaoService(private val api: SmartParkApi) {

    suspend fun exportarParaArquivo(
        context: Context,
        tipo: TipoExportacao,
        periodo: PeriodoDashboard,
        formato: FormatoExportacao
    ): File {
        val bytes = ApiErrorMapper.executar {
            api.exportarDados(tipo.path, periodo.name, formato.extensao).bytes()
        }
        return withContext(Dispatchers.IO) {
            val pasta = File(context.cacheDir, "exportacoes").apply { mkdirs() }
            val arquivo = File(pasta, "smartpark-${tipo.path}-${periodo.name.lowercase()}.${formato.extensao}")
            arquivo.writeBytes(bytes)
            arquivo
        }
    }

    fun compartilharArquivo(
        context: Context,
        arquivo: File,
        formato: FormatoExportacao
    ) {
        val uri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            arquivo
        )
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = formato.mimeType
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_SUBJECT, "SmartPark — ${arquivo.name}")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        val chooser = Intent.createChooser(intent, "Compartilhar ${arquivo.name}").apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(chooser)
    }
}
