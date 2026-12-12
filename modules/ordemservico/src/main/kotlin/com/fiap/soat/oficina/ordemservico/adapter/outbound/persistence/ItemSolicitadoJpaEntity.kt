package com.fiap.soat.oficina.ordemservico.adapter.outbound.persistence

import jakarta.persistence.Column
import jakarta.persistence.Entity
import jakarta.persistence.GeneratedValue
import jakarta.persistence.GenerationType
import jakarta.persistence.Id
import jakarta.persistence.Table
import java.math.BigDecimal

@Entity
@Table(name = "item_solicitado", schema = "ordemservico")
class ItemSolicitadoJpaEntity(
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    var id: Long? = null,

    @Column(nullable = false)
    var tipo: String = "",

    var descricao: String? = null,

    var valor: BigDecimal? = null,

    var servicoId: Long? = null,

    var itemEstoqueId: Long? = null,

    var quantidade: Int? = null,
)
