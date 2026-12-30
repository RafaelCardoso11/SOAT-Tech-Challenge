package com.fiap.soat.oficina.bdd

import com.fiap.soat.oficina.estoque.application.usecase.LiberarReservaService
import com.fiap.soat.oficina.estoque.application.usecase.ReservarPecaService
import com.fiap.soat.oficina.estoque.domain.event.PecaIndisponivel
import com.fiap.soat.oficina.estoque.domain.event.PecaReservada
import com.fiap.soat.oficina.estoque.domain.model.ItemEstoque
import com.fiap.soat.oficina.estoque.domain.model.Reserva
import com.fiap.soat.oficina.estoque.domain.port.outbound.ItemEstoqueRepository
import com.fiap.soat.oficina.estoque.domain.port.outbound.ReservaRepository
import com.fiap.soat.oficina.estoque.domain.port.outbound.PublicadorDeEventos as PublicadorDoEstoque
import com.fiap.soat.oficina.ordemservico.adapter.outbound.estoque.EstoqueAdapter
import com.fiap.soat.oficina.ordemservico.application.usecase.GerarOrcamentoService
import com.fiap.soat.oficina.ordemservico.domain.event.OsEncerrada
import com.fiap.soat.oficina.ordemservico.domain.model.ItemSolicitado
import com.fiap.soat.oficina.ordemservico.domain.model.OrdemServico
import com.fiap.soat.oficina.ordemservico.domain.model.StatusOS
import com.fiap.soat.oficina.ordemservico.domain.model.TipoItem
import com.fiap.soat.oficina.ordemservico.domain.model.TransicaoStatus
import com.fiap.soat.oficina.ordemservico.domain.model.Veiculo
import com.fiap.soat.oficina.ordemservico.domain.port.outbound.OrdemServicoRepository
import com.fiap.soat.oficina.ordemservico.domain.port.outbound.PublicadorDeEventos as PublicadorDaOs
import com.fiap.soat.oficina.shared.domain.event.DomainEvent
import com.fiap.soat.oficina.shared.domain.vo.Documento
import com.fiap.soat.oficina.shared.domain.vo.Placa
import io.cucumber.java.pt.Dado
import io.cucumber.java.pt.Entao
import io.cucumber.java.pt.Quando
import io.mockk.every
import io.mockk.mockk
import org.assertj.core.api.Assertions.assertThat
import java.math.BigDecimal
import java.time.Instant

class ReservarPecaSteps {

    private val itens = ItensEmMemoria()
    private val reservas = ReservasEmMemoria()
    private val publicados = mutableListOf<DomainEvent>()
    private val eventosDoEstoque = object : PublicadorDoEstoque {
        override fun publicar(evento: DomainEvent) { publicados += evento }
    }
    private val eventosDaOs = object : PublicadorDaOs {
        override fun publicar(evento: DomainEvent) { publicados += evento }
    }
    private val reservarPeca = ReservarPecaService(itens, reservas, eventosDoEstoque)
    private val estoque = EstoqueAdapter(
        reservarPeca,
        LiberarReservaService(itens, reservas, eventosDoEstoque),
        mockk(),
    )
    private val ordens = mockk<OrdemServicoRepository>()
    private lateinit var ordem: OrdemServico

    @Dado("que existe uma OS com orçamento em elaboração que exige a peça {string}")
    fun osComOrcamentoEmElaboracao(peca: String) {
        ordem = OrdemServico.reconstituir(
            id = OS,
            documento = Documento.of("123.456.789-09"),
            veiculo = Veiculo(Placa.of("ABC1D23"), "Fiat", "Uno", 2020),
            relato = "Barulho ao frear",
            status = StatusOS.EM_DIAGNOSTICO,
            transicoes = listOf(TransicaoStatus(StatusOS.EM_DIAGNOSTICO, Instant.now())),
            liberadoParaOrcamento = true,
        )
        every { ordens.buscarPorId(OS) } returns ordem
        every { ordens.salvar(any()) } returns OS
    }

    @Dado("^que o estoque possui (\\d+) unidades? (?:disponível|disponíveis) da peça \"([^\"]*)\"$")
    fun estoquePossui(quantidade: Int, peca: String) = itens.cadastrar(peca, quantidade)

    @Dado("que essa unidade da peça {string} foi reservada para a OS")
    fun unidadeReservada(peca: String) {
        assertThat(estoque.reservar(OS, itens.idDe(peca), 1)).isTrue()
    }

    @Quando("o sistema tentar reservar {int} unidade da peça {string} para a OS")
    fun reservarParaOs(quantidade: Int, peca: String) {
        reservarPeca.reservar(OS, itens.idDe(peca), quantidade)
    }

    @Quando("o sistema tentar reservar {int} unidade da peça {string} para outra OS")
    fun reservarParaOutraOs(quantidade: Int, peca: String) {
        reservarPeca.reservar(OUTRA_OS, itens.idDe(peca), quantidade)
    }

    @Quando("o orçamento da OS for gerado com as peças {string} e {string}")
    fun gerarOrcamento(primeira: String, segunda: String) {
        val solicitados = listOf(primeira, segunda).map {
            ItemSolicitado(TipoItem.PECA, it, BigDecimal("200.00"), itemEstoqueId = itens.idDe(it), quantidade = 1)
        }
        GerarOrcamentoService(
            ordens, eventosDaOs, estoque, mockk(relaxed = true), mockk(relaxed = true), validadeDias = 7L,
        ).gerar(OS, solicitados)
    }

    @Entao("o estoque deve registrar o evento {string} para a OS")
    fun eventoParaOs(nome: String) = assertThat(ordensComEvento(nome)).contains(OS)

    @Entao("o estoque deve registrar o evento {string} para a outra OS")
    fun eventoParaOutraOs(nome: String) = assertThat(ordensComEvento(nome)).contains(OUTRA_OS)

    @Entao("a reserva deve estar vinculada à OS")
    fun reservaVinculada() = assertThat(reservas.listarAtivasPorOs(OS)).hasSize(1)

    @Entao("a reserva não deve ser criada")
    fun reservaNaoCriada() = assertThat(reservas.listarPorOs(OS)).isEmpty()

    @Entao("a OS não deve ter reservas ativas")
    fun semReservaAtiva() = assertThat(reservas.listarAtivasPorOs(OS)).isEmpty()

    @Entao("a reserva da outra OS não deve ser criada")
    fun semReservaDaOutraOs() = assertThat(reservas.listarPorOs(OUTRA_OS)).isEmpty()

    @Entao("o estoque deve ter {int} unidades disponíveis da peça {string}")
    fun disponivelDeveSer(quantidade: Int, peca: String) =
        assertThat(itens.buscarPorId(itens.idDe(peca))!!.disponivel).isEqualTo(quantidade)

    @Entao("a falta de peça deve registrar o evento {string}")
    fun osEncerrada(nome: String) = assertThat(publicados).contains(OsEncerrada(OS))

    @Entao("o status da OS após a falta de peça deve ser {string}")
    fun statusDeveSer(status: String) = assertThat(ordem.status).isEqualTo(StatusOS.valueOf(status.uppercase()))

    private fun ordensComEvento(nome: String): List<Long> = when (nome) {
        "Peça reservada" -> publicados.filterIsInstance<PecaReservada>().map { it.osId }
        "Peça indisponível" -> publicados.filterIsInstance<PecaIndisponivel>().map { it.osId }
        else -> error("evento desconhecido: $nome")
    }

    private class ItensEmMemoria : ItemEstoqueRepository {
        private val itens = mutableMapOf<Long, ItemEstoque>()

        fun cadastrar(nome: String, saldo: Int) {
            val id = itens.size + 1L
            itens[id] = ItemEstoque.reconstituir(id, nome, null, "PECA", BigDecimal("200.00"), saldo, 0, true)
        }

        fun idDe(nome: String): Long = itens.values.first { it.nome == nome }.id!!

        override fun salvar(item: ItemEstoque) = item.also { itens[it.id!!] = it }
        override fun buscarPorId(id: Long) = itens[id]
        override fun buscarPorIdParaAtualizar(id: Long) = itens[id]
        override fun existePorNome(nome: String, ignorandoId: Long?) = itens.values.any { it.nome == nome }
        override fun listar(ativo: Boolean?) = itens.values.toList()
    }

    private class ReservasEmMemoria : ReservaRepository {
        private val reservas = mutableMapOf<Long, Reserva>()

        override fun salvar(reserva: Reserva): Reserva {
            val id = reserva.id ?: (reservas.size + 1L)
            return Reserva.reconstituir(
                id, reserva.osId, reserva.itemId, reserva.quantidade.valor, reserva.situacao.name,
            ).also { reservas[id] = it }
        }

        override fun buscarAtivaPorOsEItem(osId: Long, itemId: Long) =
            listarAtivasPorOs(osId).firstOrNull { it.itemId == itemId }

        override fun listarAtivasPorOs(osId: Long) = listarPorOs(osId).filter { it.ativa }
        override fun listarPorOs(osId: Long) = reservas.values.filter { it.osId == osId }
    }

    private companion object {
        const val OS = 7L
        const val OUTRA_OS = 8L
    }
}
