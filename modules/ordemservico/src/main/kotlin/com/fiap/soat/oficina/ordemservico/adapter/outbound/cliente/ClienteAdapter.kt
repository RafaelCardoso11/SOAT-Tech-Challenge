package com.fiap.soat.oficina.ordemservico.adapter.outbound.cliente

import com.fiap.soat.oficina.cadastro.domain.error.RegistroNaoEncontradoException
import com.fiap.soat.oficina.cadastro.domain.port.inbound.ConsultarClienteUseCase
import com.fiap.soat.oficina.cadastro.domain.port.inbound.GerenciarClienteUseCase
import com.fiap.soat.oficina.ordemservico.domain.port.outbound.ClientePort
import com.fiap.soat.oficina.shared.domain.vo.Documento
import org.springframework.stereotype.Component

@Component
class ClienteAdapter(
    private val consultar: ConsultarClienteUseCase,
    private val gerenciar: GerenciarClienteUseCase,
) : ClientePort {

    override fun garantirCadastro(documento: Documento, nome: String?, email: String?) {
        if (existe(documento) || nome.isNullOrBlank() || email.isNullOrBlank()) return
        gerenciar.cadastrar(documento.valor, nome, email)
    }

    private fun existe(documento: Documento): Boolean = try {
        consultar.buscarPorDocumento(documento.valor)
        true
    } catch (_: RegistroNaoEncontradoException) {
        false
    }
}
