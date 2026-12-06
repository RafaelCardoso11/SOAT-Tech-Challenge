package com.fiap.soat.oficina.ordemservico.application.usecase

import com.fiap.soat.oficina.ordemservico.domain.model.OrdemServico
import com.fiap.soat.oficina.ordemservico.domain.model.StatusOS
import com.fiap.soat.oficina.ordemservico.domain.port.inbound.AprovarOrcamentoUseCase
import com.fiap.soat.oficina.ordemservico.domain.port.inbound.ProcessarDecisaoOrcamentoUseCase
import com.fiap.soat.oficina.ordemservico.domain.port.inbound.RejeitarOrcamentoUseCase
import com.fiap.soat.oficina.ordemservico.domain.port.outbound.OrdemServicoRepository
import org.springframework.transaction.annotation.Transactional

@Transactional
class ProcessarDecisaoOrcamentoService(
    private val repositorio: OrdemServicoRepository,
    private val aprovarOrcamento: AprovarOrcamentoUseCase,
    private val rejeitarOrcamento: RejeitarOrcamentoUseCase,
) : ProcessarDecisaoOrcamentoUseCase {

    override fun processar(ordemServicoId: Long, aprovado: Boolean, motivo: String?): OrdemServico {
        val ordem = repositorio.buscarPorId(ordemServicoId)
            ?: throw NoSuchElementException("Ordem de serviço não encontrada")
        return when {
            aprovado && jaAprovada(ordem) -> ordem
            !aprovado && jaRecusada(ordem) -> ordem
            aprovado -> aprovarOrcamento.aprovar(ordemServicoId)
            else -> rejeitarOrcamento.rejeitar(ordemServicoId, motivo)
        }
    }

    private fun jaAprovada(ordem: OrdemServico) = ordem.orcamento?.aprovadoEm != null

    private fun jaRecusada(ordem: OrdemServico) =
        ordem.status == StatusOS.FINALIZADA && ordem.orcamento != null && ordem.orcamento?.aprovadoEm == null
}
