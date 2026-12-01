package com.parkingsolvers.smartpark

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.togetherWith
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.lifecycle.viewmodel.compose.viewModel
import com.parkingsolvers.smartpark.auth.ui.LoginScreen
import com.parkingsolvers.smartpark.auth.ui.LoginViewModel
import com.parkingsolvers.smartpark.notificacao.NotificacaoPortariaHelper
import com.parkingsolvers.smartpark.rede.VersaoAppApiResponse
import com.parkingsolvers.smartpark.ui.components.AppShell
import com.parkingsolvers.smartpark.ui.components.AtualizacaoDisponivelDialog
import com.parkingsolvers.smartpark.ui.components.SmartParkMotion
import com.parkingsolvers.smartpark.ui.theme.ParkingSolversTheme

class MainActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        val container = (application as SmartParkApplication).container
        tratarIntentNotificacao(intent, container)

        setContent {
            ParkingSolversTheme {
                val sessao by container.authService.sessaoAtual.collectAsState()
                var atualizacaoDisponivel by remember { mutableStateOf<VersaoAppApiResponse?>(null) }
                var mostrarDialogoAtualizacao by remember { mutableStateOf(false) }

                LaunchedEffect(Unit) {
                    val versaoRemota = container.atualizacaoService.verificarSilencioso()
                    if (versaoRemota != null) {
                        atualizacaoDisponivel = versaoRemota
                        mostrarDialogoAtualizacao = true
                    }
                }

                AnimatedContent(
                    targetState = sessao,
                    transitionSpec = {
                        (fadeIn(tween(340, easing = SmartParkMotion.CurvaPadrao)) +
                            scaleIn(tween(340, easing = SmartParkMotion.CurvaPadrao), initialScale = 0.96f))
                            .togetherWith(
                                fadeOut(tween(200, easing = SmartParkMotion.CurvaPadrao)) +
                                    scaleOut(tween(200, easing = SmartParkMotion.CurvaPadrao), targetScale = 1.02f)
                            )
                    },
                    label = "transicao_sessao"
                ) { usuarioLogado ->
                    if (usuarioLogado == null) {
                        val loginViewModel: LoginViewModel = viewModel(
                            factory = LoginViewModel.factory(
                                authService = container.authService
                            )
                        )
                        LoginScreen(viewModel = loginViewModel)
                    } else {
                        AppShell(
                            sessao = usuarioLogado,
                            container = container,
                            atualizacaoDisponivel = atualizacaoDisponivel,
                            onAbrirAtualizacao = { versao ->
                                atualizacaoDisponivel = versao
                                mostrarDialogoAtualizacao = true
                            },
                            onSair = { container.authService.sair() }
                        )
                    }
                }

                if (mostrarDialogoAtualizacao && atualizacaoDisponivel != null) {
                    AtualizacaoDisponivelDialog(
                        versao = atualizacaoDisponivel!!,
                        atualizacaoService = container.atualizacaoService,
                        onDismiss = { mostrarDialogoAtualizacao = false }
                    )
                }
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        val container = (application as SmartParkApplication).container
        tratarIntentNotificacao(intent, container)
    }

    private fun tratarIntentNotificacao(intent: Intent?, container: AppContainer) {
        if (intent?.getBooleanExtra(NotificacaoPortariaHelper.EXTRA_ABRIR_PORTARIA, false) == true) {
            container.solicitarAberturaPortaria()
            intent.removeExtra(NotificacaoPortariaHelper.EXTRA_ABRIR_PORTARIA)
        }
    }
}
