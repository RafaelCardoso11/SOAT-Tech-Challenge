package com.fiap.soat.oficina.ordemservico.application

import com.fiap.soat.oficina.ordemservico.application.usecase.RepositorioQueNotificaStatus
import com.fiap.soat.oficina.ordemservico.domain.model.OrdemServico
import com.fiap.soat.oficina.ordemservico.domain.model.StatusOS
import com.fiap.soat.oficina.ordemservico.domain.model.TransicaoStatus
import com.fiap.soat.oficina.ordemservico.domain.model.Veiculo
import com.fiap.soat.oficina.ordemservico.domain.port.outbound.NotificacaoPort
import com.fiap.soat.oficina.ordemservico.domain.port.outbound.OrdemServicoRepository
import com.fiap.soat.oficina.shared.domain.vo.Documento
import com.fiap.soat.oficina.shared.domain.vo.Placa
import io.mockk.every
import io.mockk.mockk
import io.mockk.verify
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test
import java.time.Instant

class RepositorioQueNotificaStatusTest {

    private val repositorio = mockk<OrdemServicoRepository>()
    private val notificacao = mockk<NotificacaoPort>(relaxed = true)
    private val decorado = RepositorioQueNotificaStatus(repositorio, notificacao)

    private val documento = Documento.of("123.456.789-09")
    private val placa = Placa.of("ABC1D23")

    private fun os(status: StatusOS) = OrdemServico.reconstituir(
        id = 7L,
        documento = documento,
        veiculo = Veiculo(placa, "Fiat", "Uno", 2020),
        relato = "Barulho ao frear",
        status = status,
        transicoes = listOf(TransicaoStatus(status, Instant.now())),
    )

    @Test
    fun `OS nova avisa o status recebida`() {
        val nova = OrdemServico.criar(documento, Veiculo(placa, "Fiat", "Uno", 2020), "Barulho ao frear")
        every { repositorio.salvar(nova) } returns 7L

        assertThat(decorado.salvar(nova)).isEqualTo(7L)

        verify { notificacao.notificarMudancaDeStatus(7L, documento, placa, StatusOS.RECEBIDA) }
    }

    @Test
    fun `mudanca de status avisa o novo status`() {
        val ordem = os(StatusOS.RECEBIDA)
        every { repositorio.buscarPorId(7L) } returns os(StatusOS.RECEBIDA)
        every { repositorio.salvar(ordem) } returns 7L
        ordem.iniciarDiagnostico()

        decorado.salvar(ordem)

        verify { notificacao.notificarMudancaDeStatus(7L, documento, placa, StatusOS.EM_DIAGNOSTICO) }
    }

    @Test
    fun `salvar sem mudar o status nao avisa`() {
        val ordem = os(StatusOS.EM_DIAGNOSTICO)
        every { repositorio.buscarPorId(7L) } returns os(StatusOS.EM_DIAGNOSTICO)
        every { repositorio.salvar(ordem) } returns 7L
        ordem.registrarInspecao("Pastilhas gastas")

        decorado.salvar(ordem)

        verify(exactly = 0) { notificacao.notificarMudancaDeStatus(any(), any(), any(), any()) }
    }

    @Test
    fun `consultas sao repassadas ao repositorio`() {
        val ordem = os(StatusOS.RECEBIDA)
        every { repositorio.buscarPorId(7L) } returns ordem

        assertThat(decorado.buscarPorId(7L)).isSameAs(ordem)
    }
}
