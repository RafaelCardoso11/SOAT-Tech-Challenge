package com.fiap.soat.oficina.ordemservico.adapter.inbound.web.dto

data class DecisaoOrcamentoWebhookRequest(
    val ordemServicoId: Long,
    val decisao: String,
    val motivo: String? = null,
) {
    fun aprovado(): Boolean = when (decisao.trim().uppercase()) {
        "APROVADO" -> true
        "RECUSADO" -> false
        else -> throw IllegalArgumentException("Decisão inválida: use APROVADO ou RECUSADO")
    }
}
