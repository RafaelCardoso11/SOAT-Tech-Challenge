package com.fiap.soat.oficina.ordemservico.domain.port.inbound

import com.fiap.soat.oficina.ordemservico.domain.model.OrdemServico

interface ProcessarDecisaoOrcamentoUseCase {
    fun processar(ordemServicoId: Long, aprovado: Boolean, motivo: String?): OrdemServico
}
