package com.fiap.soat.oficina.bdd

import com.fiap.soat.oficina.ordemservico.application.usecase.ProcessarDecisaoOrcamentoService
import com.fiap.soat.oficina.ordemservico.domain.model.ItemOrcamento
import com.fiap.soat.oficina.ordemservico.domain.model.Orcamento
import com.fiap.soat.oficina.ordemservico.domain.model.OrdemServico
import com.fiap.soat.oficina.ordemservico.domain.model.StatusOS
import com.fiap.soat.oficina.ordemservico.domain.model.TipoItem
import com.fiap.soat.oficina.ordemservico.domain.model.TransicaoStatus
import com.fiap.soat.oficina.ordemservico.domain.model.Veiculo
import com.fiap.soat.oficina.ordemservico.domain.port.inbound.AprovarOrcamentoUseCase
import com.fiap.soat.oficina.ordemservico.domain.port.inbound.RejeitarOrcamentoUseCase
import com.fiap.soat.oficina.ordemservico.domain.port.outbound.OrdemServicoRepository
import com.fiap.soat.oficina.shared.domain.vo.Dinheiro
import com.fiap.soat.oficina.shared.domain.vo.Documento
import com.fiap.soat.oficina.shared.domain.vo.Placa
import io.cucumber.java.pt.Dado
import io.cucumber.java.pt.Entao
import io.cucumber.java.pt.Quando
import io.mockk.every
import io.mockk.mockk
import io.mockk.verify
import java.math.BigDecimal
import java.time.Instant
import java.time.temporal.ChronoUnit

class WebhookOrcamentoSteps {

    private val repositorio = mockk<OrdemServicoRepository>()
    private val aprovar = mockk<AprovarOrcamentoUseCase>()
    private val rejeitar = mockk<RejeitarOrcamentoUseCase>()
    private val servico = ProcessarDecisaoOrcamentoService(repositorio, aprovar, rejeitar)

    private fun os(id: Long, status: StatusOS, aprovadoEm: Instant?) = OrdemServico.reconstituir(
        id = id,
        documento = Documento.of("123.456.789-09"),
        veiculo = Veiculo(Placa.of("ABC1D23"), "Fiat", "Uno", 2020),
        relato = "Barulho ao frear",
        status = status,
        transicoes = listOf(TransicaoStatus(status, Instant.now())),
        orcamento = Orcamento(
            listOf(ItemOrcamento(TipoItem.SERVICO, "Troca de pastilhas", Dinheiro.of(BigDecimal("150.00")))),
            Instant.now().plus(7, ChronoUnit.DAYS),
            aprovadoEm = aprovadoEm,
        ),
    )

    @Dado("que a OS {long} está aguardando aprovação do orçamento")
    fun aguardando(id: Long) {
        val ordem = os(id, StatusOS.AGUARDANDO_APROVACAO, null)
        every { repositorio.buscarPorId(id) } returns ordem
        every { aprovar.aprovar(id) } returns ordem
        every { rejeitar.rejeitar(id, any()) } returns ordem
    }

    @Dado("que a OS {long} já teve o orçamento aprovado")
    fun jaAprovada(id: Long) {
        every { repositorio.buscarPorId(id) } returns os(id, StatusOS.EM_EXECUCAO, Instant.now())
    }

    @Quando("o sistema externo notificar a decisão {string} para a OS {long}")
    fun notificar(decisao: String, id: Long) {
        servico.processar(id, decisao == "APROVADO", null)
    }

    @Quando("o sistema externo notificar a decisão {string} para a OS {long} com o motivo {string}")
    fun notificarComMotivo(decisao: String, id: Long, motivo: String) {
        servico.processar(id, decisao == "APROVADO", motivo)
    }

    @Entao("o orçamento da OS {long} deve ser aprovado")
    fun aprovado(id: Long) {
        verify { aprovar.aprovar(id) }
    }

    @Entao("o orçamento da OS {long} deve ser rejeitado com o motivo {string}")
    fun rejeitado(id: Long, motivo: String) {
        verify { rejeitar.rejeitar(id, motivo) }
    }

    @Entao("nenhuma nova aprovação deve ser registrada")
    fun semNovaAprovacao() {
        verify(exactly = 0) { aprovar.aprovar(any()) }
    }
}
