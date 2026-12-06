package com.fiap.soat.oficina.ordemservico.adapter.inbound.web

import com.fiap.soat.oficina.ordemservico.adapter.inbound.web.dto.DecisaoOrcamentoWebhookRequest
import com.fiap.soat.oficina.ordemservico.adapter.inbound.web.dto.OrcamentoResponse
import com.fiap.soat.oficina.ordemservico.domain.port.inbound.ProcessarDecisaoOrcamentoUseCase
import org.springframework.beans.factory.annotation.Value
import org.springframework.http.HttpStatus
import org.springframework.http.ResponseEntity
import org.springframework.web.bind.annotation.PostMapping
import org.springframework.web.bind.annotation.RequestBody
import org.springframework.web.bind.annotation.RequestHeader
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.RestController
import java.security.MessageDigest

@RestController
@RequestMapping("/api/webhooks/orcamentos")
class WebhookOrcamentoController(
    private val processarDecisao: ProcessarDecisaoOrcamentoUseCase,
    @Value("\${webhook.orcamento.token:}") private val segredo: String,
) {

    @PostMapping
    fun receber(
        @RequestHeader(CABECALHO_TOKEN, required = false) token: String?,
        @RequestBody request: DecisaoOrcamentoWebhookRequest,
    ): ResponseEntity<Any> {
        if (!autorizado(token)) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(mapOf("erro" to "Token do webhook inválido"))
        }
        val ordem = processarDecisao.processar(request.ordemServicoId, request.aprovado(), request.motivo)
        return ResponseEntity.ok(OrcamentoResponse.de(ordem))
    }

    private fun autorizado(token: String?): Boolean =
        segredo.isNotBlank() && token != null &&
            MessageDigest.isEqual(token.toByteArray(), segredo.toByteArray())

    companion object {
        const val CABECALHO_TOKEN = "X-Webhook-Token"
    }
}
