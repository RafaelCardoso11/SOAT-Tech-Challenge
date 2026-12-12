package com.fiap.soat.oficina.bddintegracao

import com.fiap.soat.oficina.ordemservico.domain.model.OrdemServico
import com.fiap.soat.oficina.ordemservico.domain.model.StatusOS
import com.fiap.soat.oficina.ordemservico.domain.model.Veiculo
import com.fiap.soat.oficina.ordemservico.domain.port.inbound.ConsultarOrdensUseCase
import com.fiap.soat.oficina.ordemservico.domain.port.outbound.OrdemServicoRepository
import com.fiap.soat.oficina.shared.domain.vo.Documento
import com.fiap.soat.oficina.shared.domain.vo.Placa
import io.cucumber.datatable.DataTable
import io.cucumber.java.pt.Dado
import io.cucumber.java.pt.Entao
import io.cucumber.java.pt.Quando
import org.assertj.core.api.Assertions.assertThat
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.transaction.PlatformTransactionManager
import org.springframework.transaction.support.TransactionTemplate

class ListarOrdensSteps {

    @Autowired
    lateinit var repositorio: OrdemServicoRepository

    @Autowired
    lateinit var consultarOrdens: ConsultarOrdensUseCase

    @Autowired
    lateinit var transacoes: PlatformTransactionManager

    private val criadas = linkedMapOf<String, Long>()
    private var listadas: List<Long> = emptyList()

    @Dado("que existem as OS, abertas nesta ordem:")
    fun existemAsOs(tabela: DataTable) {
        tabela.asMaps().forEach { linha -> criadas[linha.getValue("OS")] = criar(StatusOS.valueOf(linha.getValue("status"))) }
    }

    @Quando("o atendente listar as ordens de serviço")
    fun listar() {
        listadas = consultarOrdens.listar(null, 0, 100).conteudo.map { it.numero }
    }

    @Quando("o atendente listar as ordens de serviço com status {string}")
    fun listarPorStatus(status: String) {
        listadas = consultarOrdens.listar(StatusOS.valueOf(status), 0, 100).conteudo.map { it.numero }
    }

    @Entao("a lista deve trazer, nesta ordem, as OS {string}")
    fun ordem(esperadas: String) {
        val nomes = esperadas.split(",").map { it.trim() }
        val ids = criadas.values.toSet()
        assertThat(listadas.filter { it in ids }).containsExactlyElementsOf(nomes.map(criadas::getValue))
    }

    @Entao("a lista não deve trazer as OS {string}")
    fun ausentes(ausentes: String) {
        assertThat(listadas).doesNotContainAnyElementsOf(ausentes.split(",").map { criadas.getValue(it.trim()) })
    }

    private fun criar(status: StatusOS): Long = TransactionTemplate(transacoes).execute {
        val id = repositorio.salvar(
            OrdemServico.criar(Documento.of("123.456.789-09"), Veiculo(Placa.of("ABC1D23"), "Fiat", "Uno", 2020), "Barulho"),
        )
        if (status != StatusOS.RECEBIDA) {
            val atual = repositorio.buscarPorId(id)!!
            repositorio.salvar(OrdemServico.reconstituir(id, atual.documento, atual.veiculo, atual.relato, status, atual.transicoes))
        }
        id
    }!!
}
