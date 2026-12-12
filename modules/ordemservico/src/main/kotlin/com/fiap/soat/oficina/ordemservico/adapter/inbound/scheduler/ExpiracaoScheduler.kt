package com.fiap.soat.oficina.ordemservico.adapter.inbound.scheduler

import com.fiap.soat.oficina.ordemservico.domain.port.inbound.ExpirarOrcamentosUseCase
import net.javacrumbs.shedlock.spring.annotation.SchedulerLock
import org.springframework.scheduling.annotation.Scheduled
import org.springframework.stereotype.Component

@Component
class ExpiracaoScheduler(
    private val expirarOrcamentos: ExpirarOrcamentosUseCase,
) {

    @Scheduled(cron = "\${orcamento.expiracao-cron:0 0 * * * *}")
    @SchedulerLock(name = "expirar-orcamentos", lockAtMostFor = "PT10M", lockAtLeastFor = "PT30S")
    fun verificar() {
        expirarOrcamentos.executar()
    }
}
