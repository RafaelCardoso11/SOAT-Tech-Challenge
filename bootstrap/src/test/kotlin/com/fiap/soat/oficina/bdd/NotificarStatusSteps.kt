package com.fiap.soat.oficina.bdd

import com.fiap.soat.oficina.ordemservico.application.usecase.CriarOrdemServicoService
import com.fiap.soat.oficina.ordemservico.application.usecase.RealizarDiagnosticoService
import com.fiap.soat.oficina.ordemservico.application.usecase.RepositorioQueNotificaStatus
import com.fiap.soat.oficina.ordemservico.domain.model.OrdemServico
import com.fiap.soat.oficina.ordemservico.domain.model.StatusOS
import com.fiap.soat.oficina.ordemservico.domain.model.TransicaoStatus
import com.fiap.soat.oficina.ordemservico.domain.model.Veiculo
import com.fiap.soat.oficina.ordemservico.domain.port.inbound.CriarOrdemServico
import com.fiap.soat.oficina.ordemservico.domain.port.outbound.NotificacaoPort
import com.fiap.soat.oficina.ordemservico.domain.port.outbound.OrdemServicoRepository
import com.fiap.soat.oficina.ordemservico.domain.port.outbound.PublicadorDeEventos
import com.fiap.soat.oficina.shared.domain.vo.Documento
import com.fiap.soat.oficina.shared.domain.vo.Placa
import io.cucumber.java.pt.Dado
import io.cucumber.java.pt.Entao
import io.cucumber.java.pt.Quando
import io.mockk.every
import io.mockk.mockk
import io.mockk.verify
import java.time.Instant

class NotificarStatusSteps {

    private val repositorio = mockk<OrdemServicoRepository>()
    private val notificacao = mockk<NotificacaoPort>(relaxed = true)
    private val eventos = mockk<PublicadorDeEventos>(relaxed = true)
    private val notificando = RepositorioQueNotificaStatus(repositorio, notificacao)
    private val criar = CriarOrdemServicoService(notificando, eventos)
    private val diagnostico = RealizarDiagnosticoService(notificando, eventos)

    @Dado("que existe uma OS número {long} com status {string}")
    fun existeOs(numero: Long, status: String) {
        val st = StatusOS.valueOf(status)
        // Cada busca devolve uma cópia nova, como o repositório real: o decorador compara com o estado gravado.
        every { repositorio.buscarPorId(numero) } answers {
            OrdemServico.reconstituir(
                id = numero,
                documento = Documento.of("123.456.789-09"),
                veiculo = Veiculo(Placa.of("ABC1D23"), "Fiat", "Uno", 2020),
                relato = "Barulho ao frear",
                status = st,
                transicoes = listOf(TransicaoStatus(st, Instant.now())),
            )
        }
        every { repositorio.salvar(any()) } returns numero
    }

    @Quando("o atendente abrir uma OS para a placa {string}")
    fun abrirOs(placa: String) {
        every { repositorio.salvar(any()) } returns 1L
        criar.criar(CriarOrdemServico("123.456.789-09", placa, "Fiat", "Uno", 2020, "Barulho ao frear"))
    }

    @Quando("o mecânico iniciar o diagnóstico da OS {long}")
    fun iniciarDiagnostico(numero: Long) {
        diagnostico.iniciar(numero)
    }

    @Quando("o mecânico registrar a inspeção da OS {long}")
    fun registrarInspecao(numero: Long) {
        diagnostico.registrarInspecao(numero, "Pastilhas gastas")
    }

    @Entao("o cliente deve ser avisado do status {string}")
    fun avisado(status: String) {
        verify { notificacao.notificarMudancaDeStatus(any(), any(), any(), StatusOS.valueOf(status)) }
    }

    @Entao("nenhum aviso de status deve ser enviado")
    fun semAviso() {
        verify(exactly = 0) { notificacao.notificarMudancaDeStatus(any(), any(), any(), any()) }
    }
}
