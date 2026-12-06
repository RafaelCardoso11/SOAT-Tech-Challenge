package com.fiap.soat.oficina.ordemservico.application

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
import io.mockk.every
import io.mockk.mockk
import io.mockk.verify
import org.assertj.core.api.Assertions.assertThat
import org.assertj.core.api.Assertions.assertThatThrownBy
import org.junit.jupiter.api.Test
import java.math.BigDecimal
import java.time.Instant
import java.time.temporal.ChronoUnit

class ProcessarDecisaoOrcamentoServiceTest {

    private val repositorio = mockk<OrdemServicoRepository>()
    private val aprovar = mockk<AprovarOrcamentoUseCase>()
    private val rejeitar = mockk<RejeitarOrcamentoUseCase>()
    private val servico = ProcessarDecisaoOrcamentoService(repositorio, aprovar, rejeitar)

    private fun os(status: StatusOS, aprovadoEm: Instant? = null) = OrdemServico.reconstituir(
        id = 7L,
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

    @Test
    fun `aprovacao delega para o caso de uso de aprovar`() {
        val aprovada = os(StatusOS.EM_EXECUCAO, Instant.now())
        every { repositorio.buscarPorId(7L) } returns os(StatusOS.AGUARDANDO_APROVACAO)
        every { aprovar.aprovar(7L) } returns aprovada

        assertThat(servico.processar(7L, aprovado = true, motivo = null)).isSameAs(aprovada)
    }

    @Test
    fun `recusa delega para o caso de uso de rejeitar com o motivo`() {
        val recusada = os(StatusOS.FINALIZADA)
        every { repositorio.buscarPorId(7L) } returns os(StatusOS.AGUARDANDO_APROVACAO)
        every { rejeitar.rejeitar(7L, "Caro demais") } returns recusada

        assertThat(servico.processar(7L, aprovado = false, motivo = "Caro demais")).isSameAs(recusada)
    }

    @Test
    fun `aprovacao repetida devolve a OS sem aprovar de novo`() {
        val aprovada = os(StatusOS.EM_EXECUCAO, Instant.now())
        every { repositorio.buscarPorId(7L) } returns aprovada

        assertThat(servico.processar(7L, aprovado = true, motivo = null)).isSameAs(aprovada)
        verify(exactly = 0) { aprovar.aprovar(any()) }
    }

    @Test
    fun `recusa repetida devolve a OS sem rejeitar de novo`() {
        val recusada = os(StatusOS.FINALIZADA)
        every { repositorio.buscarPorId(7L) } returns recusada

        assertThat(servico.processar(7L, aprovado = false, motivo = null)).isSameAs(recusada)
        verify(exactly = 0) { rejeitar.rejeitar(any(), any()) }
    }

    @Test
    fun `recusa de orcamento ja aprovado vai para a regra de rejeicao`() {
        every { repositorio.buscarPorId(7L) } returns os(StatusOS.EM_EXECUCAO, Instant.now())
        every { rejeitar.rejeitar(7L, null) } throws IllegalStateException("A rejeição só é possível com a OS aguardando aprovação")

        assertThatThrownBy { servico.processar(7L, aprovado = false, motivo = null) }
            .isInstanceOf(IllegalStateException::class.java)
    }

    @Test
    fun `OS inexistente lanca nao encontrado`() {
        every { repositorio.buscarPorId(99L) } returns null

        assertThatThrownBy { servico.processar(99L, aprovado = true, motivo = null) }
            .isInstanceOf(NoSuchElementException::class.java)
    }
}
