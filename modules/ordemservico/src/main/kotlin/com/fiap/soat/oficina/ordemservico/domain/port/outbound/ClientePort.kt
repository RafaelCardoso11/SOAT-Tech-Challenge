package com.fiap.soat.oficina.ordemservico.domain.port.outbound

import com.fiap.soat.oficina.shared.domain.vo.Documento

interface ClientePort {
    fun garantirCadastro(documento: Documento, nome: String?, email: String?)
}
