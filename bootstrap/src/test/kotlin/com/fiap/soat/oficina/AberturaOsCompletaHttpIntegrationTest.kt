package com.fiap.soat.oficina

import com.fasterxml.jackson.databind.ObjectMapper
import org.junit.jupiter.api.Test
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc
import org.springframework.boot.test.context.SpringBootTest
import org.springframework.boot.testcontainers.service.connection.ServiceConnection
import org.springframework.http.MediaType
import org.springframework.test.web.servlet.MockMvc
import org.springframework.test.web.servlet.get
import org.springframework.test.web.servlet.post
import org.testcontainers.containers.PostgreSQLContainer
import org.testcontainers.junit.jupiter.Container
import org.testcontainers.junit.jupiter.Testcontainers
import org.testcontainers.utility.DockerImageName

@SpringBootTest
@AutoConfigureMockMvc
@Testcontainers(disabledWithoutDocker = true)
class AberturaOsCompletaHttpIntegrationTest {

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

    private fun post(url: String, corpo: Any? = null) = mockMvc.post(url) {
        header("Authorization", "Bearer $jwt")
        contentType = MediaType.APPLICATION_JSON
        if (corpo != null) content = objectMapper.writeValueAsString(corpo)
    }

    private fun get(url: String) = mockMvc.get(url) { header("Authorization", "Bearer $jwt") }

    private fun idDe(resposta: String) = objectMapper.readTree(resposta).get("id").asLong()

    private fun cadastrarServico(nome: String, preco: Int) =
        idDe(post("/api/v1/admin/servicos", mapOf("nome" to nome, "descricao" to nome, "preco" to preco)).andReturn().response.contentAsString)

    private fun cadastrarPeca(nome: String, preco: Int) = idDe(
        post(
            "/api/v1/admin/estoque/itens",
            mapOf("nome" to nome, "tipo" to "PECA", "preco" to preco, "saldoInicial" to 10),
        ).andReturn().response.contentAsString,
    )

    private fun abertura(documento: String, servicoId: Long, pecaId: Long) = mapOf(
        "documento" to documento,
        "nome" to "Maria Silva",
        "email" to "maria.$documento@email.com",
        "placa" to "ABC1D23",
        "marca" to "Fiat",
        "modelo" to "Uno",
        "ano" to 2020,
        "relato" to "Barulho ao frear",
        "servicos" to listOf(mapOf("servicoId" to servicoId)),
        "pecas" to listOf(mapOf("itemEstoqueId" to pecaId, "quantidade" to 2)),
    )

    @Test
    fun `abertura completa cadastra o cliente, guarda os itens e o orcamento usa os itens solicitados`() {
        val servico = cadastrarServico("Troca de pastilhas A", 150)
        val peca = cadastrarPeca("Pastilha A", 100)

        val id = idDe(
            post("/api/admin/ordens", abertura("529.982.247-25", servico, peca)).andExpect {
                status { isCreated() }
                jsonPath("$.status") { value("RECEBIDA") }
            }.andReturn().response.contentAsString,
        )

        get("/api/v1/admin/clientes/documento/52998224725").andExpect {
            status { isOk() }
            jsonPath("$.nome") { value("Maria Silva") }
        }
        get("/api/admin/ordens/$id").andExpect {
            status { isOk() }
            jsonPath("$.itensSolicitados.length()") { value(2) }
            jsonPath("$.itensSolicitados[0].servicoId") { value(servico) }
            jsonPath("$.itensSolicitados[1].itemEstoqueId") { value(peca) }
        }

        post("/api/admin/ordens/$id/diagnostico/iniciar").andExpect { status { isOk() } }
        post("/api/admin/ordens/$id/diagnostico/finalizar", mapOf("pecaIdentificada" to true)).andExpect { status { isOk() } }
        post("/api/admin/ordens/$id/orcamento", emptyMap<String, Any>()).andExpect {
            status { isOk() }
            jsonPath("$.status") { value("AGUARDANDO_APROVACAO") }
            jsonPath("$.total") { value(350.0) }
        }
    }

    @Test
    fun `item inexistente impede a abertura e nao cadastra o cliente`() {
        val peca = cadastrarPeca("Pastilha B", 100)

        post("/api/admin/ordens", abertura("111.444.777-35", 999_999L, peca)).andExpect { status { isNotFound() } }

        get("/api/v1/admin/clientes/documento/11144477735").andExpect { status { isNotFound() } }
    }

    @Test
    fun `abertura no formato antigo continua funcionando`() {
        post(
            "/api/admin/ordens",
            mapOf(
                "documento" to "123.456.789-09", "placa" to "ABC1D23", "marca" to "Fiat",
                "modelo" to "Uno", "ano" to 2020, "relato" to "Barulho",
            ),
        ).andExpect {
            status { isCreated() }
            jsonPath("$.id") { exists() }
        }
    }

    companion object {
        @Container
        @ServiceConnection
        @JvmStatic
        val postgres: PostgreSQLContainer<*> = PostgreSQLContainer(DockerImageName.parse("postgres:16-alpine"))
    }
}
