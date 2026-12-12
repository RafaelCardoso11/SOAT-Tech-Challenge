package com.fiap.soat.oficina.ordemservico.adapter

import com.fiap.soat.oficina.cadastro.domain.error.RegistroNaoEncontradoException
import com.fiap.soat.oficina.cadastro.domain.model.Cliente
import com.fiap.soat.oficina.cadastro.domain.port.inbound.ConsultarClienteUseCase
import com.fiap.soat.oficina.cadastro.domain.port.inbound.GerenciarClienteUseCase
import com.fiap.soat.oficina.ordemservico.adapter.outbound.cliente.ClienteAdapter
import com.fiap.soat.oficina.shared.domain.vo.Documento
import io.mockk.every
import io.mockk.mockk
import io.mockk.verify
import org.junit.jupiter.api.Test

class ClienteAdapterTest {

    private val consultar = mockk<ConsultarClienteUseCase>()
    private val gerenciar = mockk<GerenciarClienteUseCase>(relaxed = true)
    private val adapter = ClienteAdapter(consultar, gerenciar)
    private val documento = Documento.of("123.456.789-09")

    private fun naoCadastrado() {
        every { consultar.buscarPorDocumento("12345678909") } throws RegistroNaoEncontradoException("Cliente não encontrado")
    }

    @Test
    fun `cliente novo com nome e email e cadastrado`() {
        naoCadastrado()

        adapter.garantirCadastro(documento, "Maria", "maria@email.com")

        verify { gerenciar.cadastrar("12345678909", "Maria", "maria@email.com") }
    }

    @Test
    fun `cliente ja cadastrado nao e alterado`() {
        every { consultar.buscarPorDocumento("12345678909") } returns
            Cliente.criar("12345678909", "Maria", "maria@email.com")

        adapter.garantirCadastro(documento, "Outro Nome", "outro@email.com")

        verify(exactly = 0) { gerenciar.cadastrar(any(), any(), any()) }
    }

    @Test
    fun `cliente novo sem nome ou email nao e cadastrado`() {
        naoCadastrado()

        adapter.garantirCadastro(documento, null, "maria@email.com")
        adapter.garantirCadastro(documento, "Maria", " ")

        verify(exactly = 0) { gerenciar.cadastrar(any(), any(), any()) }
    }
}
