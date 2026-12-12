package com.fiap.soat.oficina.ordemservico.adapter.outbound.persistence

import org.springframework.data.domain.Page
import org.springframework.data.domain.Pageable
import org.springframework.data.jpa.repository.JpaRepository
import org.springframework.data.jpa.repository.Query
import java.time.Instant

interface OrdemServicoSpringDataRepository : JpaRepository<OrdemServicoJpaEntity, Long> {
    fun findByOrcamento_TokenAprovacao(token: String): OrdemServicoJpaEntity?
    fun findByPlacaOrderByIdDesc(placa: String): List<OrdemServicoJpaEntity>
    fun findByDocumentoOrderByIdDesc(documento: String): List<OrdemServicoJpaEntity>
    fun findByStatusAndOrcamento_ValidoAteBefore(status: String, momento: Instant): List<OrdemServicoJpaEntity>
    fun findByExecucaoIniciadaEmIsNotNullAndExecucaoFinalizadaEmIsNotNull(): List<OrdemServicoJpaEntity>

    @Query(
        value = """
            select o.id as id, o.status as status, o.documento as documento, o.placa as placa,
                   o.marca as marca, o.modelo as modelo, o.ano as ano, o.relato as relato
            from OrdemServicoJpaEntity o
            where o.status in :status
            order by case o.status
                when 'EM_EXECUCAO' then 0
                when 'AGUARDANDO_APROVACAO' then 1
                when 'EM_DIAGNOSTICO' then 2
                when 'RECEBIDA' then 3
                else 4 end,
              o.id
        """,
        countQuery = "select count(o) from OrdemServicoJpaEntity o where o.status in :status",
    )
    fun listarPorPrioridade(status: Collection<String>, pageable: Pageable): Page<OrdemServicoResumoView>
}
