package com.fiap.soat.oficina.ordemservico.adapter.inbound.web.dto

import com.fiap.soat.oficina.ordemservico.domain.model.ItemSolicitado
import com.fiap.soat.oficina.ordemservico.domain.model.TipoItem
import java.math.BigDecimal

data class CriarOrdemServicoRequest(
    val documento: String,
    val placa: String,
    val marca: String,
    val modelo: String,
    val ano: Int,
    val relato: String,
    val nome: String? = null,
    val email: String? = null,
    val servicos: List<ServicoSolicitadoRequest> = emptyList(),
    val pecas: List<PecaSolicitadaRequest> = emptyList(),
) {
    fun itensSolicitados(): List<ItemSolicitado> =
        servicos.map { ItemSolicitado(TipoItem.SERVICO, it.descricao, it.valor, servicoId = it.servicoId) } +
            pecas.map {
                ItemSolicitado(TipoItem.PECA, it.descricao, it.valor, itemEstoqueId = it.itemEstoqueId, quantidade = it.quantidade)
            }
}

data class ServicoSolicitadoRequest(
    val servicoId: Long? = null,
    val descricao: String? = null,
    val valor: BigDecimal? = null,
)

data class PecaSolicitadaRequest(
    val itemEstoqueId: Long? = null,
    val quantidade: Int? = null,
    val descricao: String? = null,
    val valor: BigDecimal? = null,
)
