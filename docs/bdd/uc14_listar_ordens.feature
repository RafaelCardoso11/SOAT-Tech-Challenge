# language: pt
@integracao
Funcionalidade: UC14 - Listar ordens de serviço por prioridade
  Como atendente
  Quero ver primeiro as OS mais urgentes e sem as já encerradas
  Para organizar a fila de trabalho da oficina

  Contexto:
    Dado que existem as OS, abertas nesta ordem:
      | OS | status               |
      | A  | RECEBIDA             |
      | B  | EM_EXECUCAO          |
      | C  | FINALIZADA           |
      | D  | EM_DIAGNOSTICO       |
      | E  | AGUARDANDO_APROVACAO |
      | F  | ENTREGUE             |
      | G  | RECEBIDA             |

  Cenário: Ordenar por prioridade de status e, no mesmo status, das mais antigas
    Quando o atendente listar as ordens de serviço
    Então a lista deve trazer, nesta ordem, as OS "B, E, D, A, G"

  Cenário: OS finalizadas e entregues saem da listagem
    Quando o atendente listar as ordens de serviço
    Então a lista não deve trazer as OS "C, F"

  Cenário: OS encerradas continuam acessíveis pelo filtro de status
    Quando o atendente listar as ordens de serviço com status "FINALIZADA"
    Então a lista deve trazer, nesta ordem, as OS "C"
