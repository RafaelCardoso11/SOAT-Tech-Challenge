package com.fiap.soat.oficina.ordemservico.application.usecase

import com.fiap.soat.oficina.ordemservico.domain.model.OrdemServico
import com.fiap.soat.oficina.ordemservico.domain.port.outbound.NotificacaoPort
import com.fiap.soat.oficina.ordemservico.domain.port.outbound.OrdemServicoRepository

/** Avisa o cliente sempre que um `salvar` muda o status da OS. */
class RepositorioQueNotificaStatus(
    private val repositorio: OrdemServicoRepository,
    private val notificacao: NotificacaoPort,
) : OrdemServicoRepository by repositorio {

    override fun salvar(ordemServico: OrdemServico): Long {
        val statusAnterior = ordemServico.id?.let { repositorio.buscarPorId(it)?.status }
        val id = repositorio.salvar(ordemServico)
        if (statusAnterior != ordemServico.status) {
            notificacao.notificarMudancaDeStatus(id, ordemServico.documento, ordemServico.veiculo.placa, ordemServico.status)
        }
        return id
    }
}
