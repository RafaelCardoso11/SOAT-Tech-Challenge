package com.fiap.soat.oficina.ordemservico.domain.port.inbound

import com.fiap.soat.oficina.ordemservico.domain.model.ItemSolicitado

interface CriarOrdemServicoUseCase {
    fun criar(comando: CriarOrdemServico): Long
}

class CriarOrdemServico(
    val documento: String,
    val placa: String,
    val marca: String,
    val modelo: String,
    val ano: Int,
    val relato: String,
    val nomeCliente: String? = null,
    val emailCliente: String? = null,
    val itens: List<ItemSolicitado> = emptyList(),
)
