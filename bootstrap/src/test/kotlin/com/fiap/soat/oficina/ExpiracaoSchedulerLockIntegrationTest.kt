package com.fiap.soat.oficina

import com.fiap.soat.oficina.ordemservico.adapter.inbound.scheduler.ExpiracaoScheduler
import com.fiap.soat.oficina.ordemservico.domain.port.inbound.ExpirarOrcamentosUseCase
import org.junit.jupiter.api.Test
import org.mockito.Mockito.times
import org.mockito.Mockito.verify
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.test.context.SpringBootTest
import org.springframework.boot.testcontainers.service.connection.ServiceConnection
import org.springframework.test.context.bean.override.mockito.MockitoBean
import org.testcontainers.containers.PostgreSQLContainer
import org.testcontainers.junit.jupiter.Container
import org.testcontainers.junit.jupiter.Testcontainers
import org.testcontainers.utility.DockerImageName
import java.util.concurrent.Executors
import java.util.concurrent.TimeUnit

@SpringBootTest
@Testcontainers(disabledWithoutDocker = true)
class ExpiracaoSchedulerLockIntegrationTest {

    @Autowired
    lateinit var scheduler: ExpiracaoScheduler

    @MockitoBean
    lateinit var expirarOrcamentos: ExpirarOrcamentosUseCase

    @Test
    fun `execucoes simultaneas do job expiram uma unica vez`() {
        val replicas = Executors.newFixedThreadPool(3)
        repeat(3) { replicas.submit { scheduler.verificar() } }
        replicas.shutdown()
        replicas.awaitTermination(30, TimeUnit.SECONDS)

        verify(expirarOrcamentos, times(1)).executar()
    }

    companion object {
        @Container
        @ServiceConnection
        @JvmStatic
        val postgres: PostgreSQLContainer<*> = PostgreSQLContainer(DockerImageName.parse("postgres:16-alpine"))
    }
}
