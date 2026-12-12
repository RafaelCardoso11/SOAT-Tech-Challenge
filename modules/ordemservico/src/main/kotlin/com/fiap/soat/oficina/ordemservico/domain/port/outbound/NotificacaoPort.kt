package com.fiap.soat.oficina.ordemservico.domain.port.outbound

import com.fiap.soat.oficina.ordemservico.domain.model.StatusOS
import com.fiap.soat.oficina.shared.domain.vo.Dinheiro
import com.fiap.soat.oficina.shared.domain.vo.Documento
import com.fiap.soat.oficina.shared.domain.vo.Placa

interface NotificacaoPort {
    fun notificarOrcamentoGerado(ordemServicoId: Long, documento: Documento, total: Dinheiro, tokenAprovacao: String)
    fun notificarOrcamentoRejeitado(ordemServicoId: Long, motivo: String?)
    fun notificarOrcamentoExpirado(ordemServicoId: Long)
    fun notificarVeiculoPronto(ordemServicoId: Long, documento: Documento)
    fun notificarMudancaDeStatus(ordemServicoId: Long, documento: Documento, placa: Placa, status: StatusOS)
}
