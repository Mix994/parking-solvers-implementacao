package com.parkingsolvers.smartpark.atualizacao

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.core.content.FileProvider
import com.parkingsolvers.smartpark.BuildConfig
import com.parkingsolvers.smartpark.rede.ApiErrorMapper
import com.parkingsolvers.smartpark.rede.SmartParkApi
import com.parkingsolvers.smartpark.rede.VersaoAppApiResponse
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.File
import java.io.FileOutputStream
import java.io.IOException
import java.util.concurrent.TimeUnit

class AtualizacaoService(private val api: SmartParkApi) {

    private val downloadClient by lazy {
        OkHttpClient.Builder()
            .connectTimeout(30, TimeUnit.SECONDS)
            .readTimeout(120, TimeUnit.SECONDS)
            .followRedirects(true)
            .build()
    }

    suspend fun verificarSilencioso(versionCodeAtual: Int = BuildConfig.VERSION_CODE): VersaoAppApiResponse? =
        runCatching { verificarAtualizacao(versionCodeAtual) }.getOrNull()

    suspend fun verificarManual(versionCodeAtual: Int = BuildConfig.VERSION_CODE): VersaoAppApiResponse? =
        ApiErrorMapper.executar { verificarAtualizacao(versionCodeAtual) }

    suspend fun verificarAtualizacao(versionCodeAtual: Int = BuildConfig.VERSION_CODE): VersaoAppApiResponse? {
        val remota = api.obterVersaoApp()
        return if (remota.versionCode > versionCodeAtual && remota.downloadUrl.isNotBlank()) {
            remota
        } else {
            null
        }
    }

    suspend fun baixarApk(
        context: Context,
        downloadUrl: String,
        onProgresso: (Float?) -> Unit
    ): File = withContext(Dispatchers.IO) {
        val pasta = File(context.cacheDir, "updates").apply { mkdirs() }
        val destino = File(pasta, "SmartPark-update.apk")
        val temporario = File(pasta, "SmartPark-update.apk.part")

        val request = Request.Builder().url(downloadUrl).build()
        downloadClient.newCall(request).execute().use { response ->
            if (!response.isSuccessful) {
                throw IOException("Falha ao baixar atualização (HTTP ${response.code}).")
            }
            val body = response.body ?: throw IOException("Resposta vazia ao baixar o APK.")
            val total = body.contentLength()
            var baixado = 0L

            body.byteStream().use { input ->
                FileOutputStream(temporario).use { output ->
                    val buffer = ByteArray(16 * 1024)
                    while (true) {
                        val lidos = input.read(buffer)
                        if (lidos <= 0) break
                        output.write(buffer, 0, lidos)
                        baixado += lidos
                        if (total > 0L) {
                            onProgresso((baixado.toFloat() / total.toFloat()).coerceIn(0f, 1f))
                        } else {
                            onProgresso(null)
                        }
                    }
                }
            }
        }

        if (!temporario.exists() || temporario.length() < 4L) {
            temporario.delete()
            throw IOException("Arquivo APK incompleto no servidor.")
        }

        val cabecalho = ByteArray(2)
        temporario.inputStream().use { it.read(cabecalho) }
        if (cabecalho[0] != 'P'.code.toByte() || cabecalho[1] != 'K'.code.toByte()) {
            temporario.delete()
            throw IOException("O link de atualização não retornou um APK válido.")
        }

        if (destino.exists()) destino.delete()
        if (!temporario.renameTo(destino)) {
            temporario.copyTo(destino, overwrite = true)
            temporario.delete()
        }
        destino
    }

    fun instalarApk(context: Context, apkFile: File) {
        val uri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            apkFile
        )
        val intent = Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(uri, "application/vnd.android.package-archive")
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(intent)
    }

    fun abrirNoNavegador(context: Context, url: String) {
        val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url)).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(intent)
    }
}
