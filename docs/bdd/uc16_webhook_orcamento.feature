# language: pt
@implementado
Funcionalidade: UC16 - Receber decisão do orçamento de sistema externo
  Como sistema parceiro
  Quero avisar a oficina da decisão do cliente sobre o orçamento
  Para a OS seguir sem intervenção manual

  Cenário: Aprovação externa
    Dado que a OS 7 está aguardando aprovação do orçamento
    Quando o sistema externo notificar a decisão "APROVADO" para a OS 7
    Então o orçamento da OS 7 deve ser aprovado

  Cenário: Recusa externa com motivo
    Dado que a OS 7 está aguardando aprovação do orçamento
    Quando o sistema externo notificar a decisão "RECUSADO" para a OS 7 com o motivo "Caro demais"
    Então o orçamento da OS 7 deve ser rejeitado com o motivo "Caro demais"

  Cenário: Reenvio da mesma aprovação
    Dado que a OS 7 já teve o orçamento aprovado
    Quando o sistema externo notificar a decisão "APROVADO" para a OS 7
    Então nenhuma nova aprovação deve ser registrada
