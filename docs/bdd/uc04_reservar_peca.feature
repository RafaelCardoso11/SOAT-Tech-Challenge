# language: pt
@implementado
Funcionalidade: UC04 - Reservar Peça
  Como sistema (módulo de Estoque)
  Quero reservar as peças do orçamento
  Para garantir disponibilidade até a execução

  Contexto:
    Dado que existe uma OS com orçamento em elaboração que exige a peça "Pastilha de freio"

  Cenário: Reservar peça disponível
    Dado que o estoque possui 3 unidades disponíveis da peça "Pastilha de freio"
    Quando o sistema tentar reservar 1 unidade da peça "Pastilha de freio" para a OS
    Então o estoque deve registrar o evento "Peça reservada" para a OS
    E a reserva deve estar vinculada à OS
    E o estoque deve ter 2 unidades disponíveis da peça "Pastilha de freio"

  Cenário: Peça indisponível no estoque
    Dado que o estoque possui 0 unidades disponíveis da peça "Pastilha de freio"
    Quando o sistema tentar reservar 1 unidade da peça "Pastilha de freio" para a OS
    Então a reserva não deve ser criada
    E o estoque deve registrar o evento "Peça indisponível" para a OS

  Cenário: Encerrar a OS quando falta peça para o orçamento
    Dado que o estoque possui 5 unidades disponíveis da peça "Disco de freio"
    E que o estoque possui 0 unidades disponíveis da peça "Pastilha de freio"
    Quando o orçamento da OS for gerado com as peças "Disco de freio" e "Pastilha de freio"
    Então a falta de peça deve registrar o evento "OS encerrada"
    E o status da OS após a falta de peça deve ser "Finalizada"
    E o estoque deve ter 5 unidades disponíveis da peça "Disco de freio"
    E a OS não deve ter reservas ativas

  Cenário: Peça reservada não pode ser usada por outra OS
    Dado que o estoque possui 1 unidade disponível da peça "Pastilha de freio"
    E que essa unidade da peça "Pastilha de freio" foi reservada para a OS
    Quando o sistema tentar reservar 1 unidade da peça "Pastilha de freio" para outra OS
    Então a reserva da outra OS não deve ser criada
    E o estoque deve registrar o evento "Peça indisponível" para a outra OS
