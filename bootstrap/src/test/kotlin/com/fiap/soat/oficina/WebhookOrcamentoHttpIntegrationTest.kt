package com.fiap.soat.oficina

import com.fasterxml.jackson.databind.ObjectMapper
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc
import org.springframework.boot.test.context.SpringBootTest
import org.springframework.boot.testcontainers.service.connection.ServiceConnection
import org.springframework.http.MediaType
import org.springframework.test.web.servlet.MockMvc
import org.springframework.test.web.servlet.ResultActionsDsl
import org.springframework.test.web.servlet.get
import org.springframework.test.web.servlet.post
import org.testcontainers.containers.PostgreSQLContainer
import org.testcontainers.junit.jupiter.Container
import org.testcontainers.junit.jupiter.Testcontainers
import org.testcontainers.utility.DockerImageName

@SpringBootTest(properties = ["webhook.orcamento.token=segredo-de-teste"])
@AutoConfigureMockMvc
@Testcontainers(disabledWithoutDocker = true)
class WebhookOrcamentoHttpIntegrationTest {

    @Autowired
    lateinit var mockMvc: MockMvc

    @Autowired
    lateinit var objectMapper: ObjectMapper

    private val jwt: String by lazy {
        val resposta = mockMvc.post("/api/auth/login") {
            contentType = MediaType.APPLICATION_JSON
            content = """{"nomeUsuario":"admin","senha":"admin@123"}"""
        }.andReturn().response.contentAsString
        objectMapper.readTree(resposta).get("token").asText()
    }

    private fun admin(url: String, corpo: String? = null) = mockMvc.post(url) {
        header("Authorization", "Bearer $jwt")
        contentType = MediaType.APPLICATION_JSON
        if (corpo != null) content = corpo
    }

    private fun osAguardandoAprovacao(): Long {
        val criada = admin(
            "/api/admin/ordens",
            """{"documento":"123.456.789-09","placa":"ABC1D23","marca":"Fiat","modelo":"Uno","ano":2020,"relato":"Barulho"}""",
        ).andReturn().response.contentAsString
        val id = objectMapper.readTree(criada).get("id").asLong()
        admin("/api/admin/ordens/$id/diagnostico/iniciar").andExpect { status { isOk() } }
        admin("/api/admin/ordens/$id/diagnostico/finalizar", """{ "pecaIdentificada": true }""")
            .andExpect { status { isOk() } }
        admin(
            "/api/admin/ordens/$id/orcamento",
            """{ "itens": [ { "tipo": "serviço", "descricao": "Troca", "valor": 150.00 } ] }""",
        ).andExpect { status { isOk() } }
        return id
    }

    private fun webhook(id: Long, decisao: String, token: String? = "segredo-de-teste", motivo: String? = null): ResultActionsDsl =
        mockMvc.post("/api/webhooks/orcamentos") {
            if (token != null) header("X-Webhook-Token", token)
            contentType = MediaType.APPLICATION_JSON
            content = objectMapper.writeValueAsString(
                mapOf("ordemServicoId" to id, "decisao" to decisao, "motivo" to motivo),
            )
        }

    private fun statusDa(id: Long): String {
        val resposta = mockMvc.get("/api/public/ordens/$id").andReturn().response.contentAsString
        return objectMapper.readTree(resposta).get("status").asText()
    }

    @Test
    fun `sem token ou com token errado responde 401 e nao muda a OS`() {
        val id = osAguardandoAprovacao()

        webhook(id, "APROVADO", token = null).andExpect { status { isUnauthorized() } }
        webhook(id, "APROVADO", token = "errado").andExpect { status { isUnauthorized() } }

        assertThat(statusDa(id)).isEqualTo("AGUARDANDO_APROVACAO")
    }

    @Test
    fun `aprovacao externa coloca a OS em execucao e o reenvio e idempotente`() {
        val id = osAguardandoAprovacao()

        webhook(id, "APROVADO").andExpect {
            status { isOk() }
            jsonPath("$.status") { value("EM_EXECUCAO") }
            jsonPath("$.total") { value(150.0) }
        }
        webhook(id, "aprovado").andExpect {
            status { isOk() }
            jsonPath("$.status") { value("EM_EXECUCAO") }
        }
    }

    @Test
    fun `recusa externa finaliza a OS e decisao contraria depois gera conflito`() {
        val id = osAguardandoAprovacao()

        webhook(id, "RECUSADO", motivo = "Caro demais").andExpect {
            status { isOk() }
            jsonPath("$.status") { value("FINALIZADA") }
        }
        webhook(id, "RECUSADO").andExpect { status { isOk() } }
        webhook(id, "APROVADO").andExpect { status { isConflict() } }
    }

    @Test
    fun `decisao desconhecida responde 400 e OS inexistente 404`() {
        val id = osAguardandoAprovacao()

        webhook(id, "TALVEZ").andExpect {
            status { isBadRequest() }
            jsonPath("$.erro") { value("Decisão inválida: use APROVADO ou RECUSADO") }
        }
        webhook(999_999L, "APROVADO").andExpect { status { isNotFound() } }
    }

    companion object {
        @Container
        @ServiceConnection
        @JvmStatic
        val postgres: PostgreSQLContainer<*> = PostgreSQLContainer(DockerImageName.parse("postgres:16-alpine"))
    }
}
