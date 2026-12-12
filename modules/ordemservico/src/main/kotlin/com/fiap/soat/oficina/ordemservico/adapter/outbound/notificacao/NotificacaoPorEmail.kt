package com.fiap.soat.oficina.ordemservico.adapter.outbound.notificacao

import com.fiap.soat.oficina.cadastro.domain.error.RegistroNaoEncontradoException
import com.fiap.soat.oficina.cadastro.domain.port.inbound.ConsultarClienteUseCase
import com.fiap.soat.oficina.ordemservico.domain.model.StatusOS
import com.fiap.soat.oficina.ordemservico.domain.port.outbound.NotificacaoPort
import com.fiap.soat.oficina.shared.domain.vo.Dinheiro
import com.fiap.soat.oficina.shared.domain.vo.Documento
import com.fiap.soat.oficina.shared.domain.vo.Placa
import org.slf4j.LoggerFactory
import org.springframework.beans.factory.annotation.Value
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty
import org.springframework.mail.SimpleMailMessage
import org.springframework.mail.javamail.JavaMailSender
import org.springframework.stereotype.Component
import org.springframework.web.servlet.support.ServletUriComponentsBuilder

@Component
@ConditionalOnProperty(prefix = "notificacao.email", name = ["enabled"], havingValue = "true")
class NotificacaoPorEmail(
    private val mailSender: JavaMailSender,
    @Value("\${notificacao.email.remetente}") private val remetente: String,
    @Value("\${notificacao.email.destinatario-padrao}") private val destinatarioPadrao: String,
    private val clientes: ConsultarClienteUseCase,
) : NotificacaoPort {

    override fun notificarOrcamentoGerado(
        ordemServicoId: Long,
        documento: Documento,
        total: Dinheiro,
        tokenAprovacao: String,
    ) {
        val urlBase = ServletUriComponentsBuilder.fromCurrentContextPath().build().toUriString()
        val link = "$urlBase/api/public/orcamentos/$tokenAprovacao"
        enviar(
            emailDoCliente(documento),
            "Orçamento da OS #$ordemServicoId",
            "O orçamento da sua ordem de serviço #$ordemServicoId foi gerado no valor de R$ ${total.valor}.\n\n" +
                "Veja os itens em $link\n" +
                "Para aprovar, envie POST para $link/aprovar; para rejeitar, POST para $link/rejeitar.",
        )
    }

    override fun notificarOrcamentoRejeitado(ordemServicoId: Long, motivo: String?) {
        val detalhe = motivo?.let { " Motivo: $it." } ?: ""
        enviar(remetente, "Orçamento da OS #$ordemServicoId rejeitado", "O cliente rejeitou o orçamento.$detalhe")
    }

    override fun notificarOrcamentoExpirado(ordemServicoId: Long) {
        enviar(remetente, "Orçamento da OS #$ordemServicoId expirado", "O orçamento expirou sem resposta do cliente.")
    }

    override fun notificarVeiculoPronto(ordemServicoId: Long, documento: Documento) {
        enviar(emailDoCliente(documento), "Veículo da OS #$ordemServicoId pronto", "O serviço foi concluído; o veículo está pronto para retirada.")
    }

    override fun notificarMudancaDeStatus(ordemServicoId: Long, documento: Documento, placa: Placa, status: StatusOS) {
        val descricao = descricaoDe(status)
        runCatching {
            enviar(
                emailDoCliente(documento),
                "OS #$ordemServicoId: $descricao",
                "A ordem de serviço #$ordemServicoId do veículo ${placa.valor} mudou para o status \"$descricao\".",
            )
        }.onFailure { log.warn("Falha ao avisar a mudança de status da OS #{}", ordemServicoId, it) }
    }

    private fun emailDoCliente(documento: Documento): String = try {
        clientes.buscarPorDocumento(documento.valor).email.valor
    } catch (_: RegistroNaoEncontradoException) {
        destinatarioPadrao
    }

    private fun enviar(para: String, assunto: String, corpo: String) {
        val mensagem = SimpleMailMessage().apply {
            from = remetente
            setTo(para)
            subject = assunto
            text = corpo
        }
        mailSender.send(mensagem)
    }

    private companion object {
        val log = LoggerFactory.getLogger(NotificacaoPorEmail::class.java)

        fun descricaoDe(status: StatusOS) = when (status) {
            StatusOS.RECEBIDA -> "Recebida"
            StatusOS.EM_DIAGNOSTICO -> "Em diagnóstico"
            StatusOS.AGUARDANDO_APROVACAO -> "Aguardando aprovação"
            StatusOS.EM_EXECUCAO -> "Em execução"
            StatusOS.FINALIZADA -> "Finalizada"
            StatusOS.ENTREGUE -> "Entregue"
        }
    }
}
