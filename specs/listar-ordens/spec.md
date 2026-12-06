# Listar Ordens de Serviço por prioridade (Fase 2)

**Issue:** #130
**Status:** Ready for Plan

## Overview / Problema
A listagem administrativa de OS devolve todas as OS, da mais recente para a mais antiga. Na Fase 2 a oficina precisa de uma fila de trabalho: o que está em andamento e mais urgente
primeiro, sem as OS já encerradas poluindo a lista.

## Goals & Non-Goals
**Goals:**
- Ordenar a listagem por prioridade de status: `Em Execução` > `Aguardando Aprovação` > `Diagnóstico` > `Recebida`.
- Dentro do mesmo status, mostrar as OS **mais antigas primeiro**.
- Excluir da listagem padrão as OS `Finalizada` e `Entregue` (exclusão **lógica**: os registros continuam existindo).

**Non-Goals:**
- Apagar ou arquivar OS encerradas.
- Mudar a consulta pública por número, placa ou documento (UC12).
- Mudar o formato da resposta ou a paginação.

## User Stories
- Como **atendente**, quero ver primeiro as OS em execução e as que aguardam o cliente, para priorizar o atendimento.
- Como **mecânico**, quero que a OS mais antiga de cada etapa apareça antes, para não deixar carro parado.
- Como **gestor**, quero que OS finalizadas e entregues saiam da fila, sem perder o histórico.

Comportamento:
- Dadas OS em `Recebida`, `Em Execução`, `Em Diagnóstico` e `Aguardando Aprovação` / Quando listo sem filtro / Então vejo Execução, Aguardando Aprovação, Diagnóstico e Recebida, nessa ordem.
- Dadas duas OS `Recebida` / Quando listo / Então a criada antes aparece primeiro.
- Dada uma OS `Finalizada` / Quando listo sem filtro / Então ela não aparece; Quando filtro por `Finalizada` / Então ela aparece.

## Functional Requirements
- `FR-001`: A listagem sem filtro MUST ordenar por prioridade de status: Em Execução > Aguardando Aprovação > Em Diagnóstico > Recebida.
- `FR-002`: Dentro do mesmo status, a listagem MUST ordenar da OS mais antiga para a mais nova.
- `FR-003`: A listagem sem filtro MUST NOT trazer OS Finalizadas nem Entregues.
- `FR-004`: A exclusão MUST ser lógica: OS encerradas continuam existindo e consultáveis pelo detalhe e pelo filtro explícito de status.
- `FR-005`: Com filtro de status, a listagem MUST trazer só aquele status, da mais antiga para a mais nova.
- `FR-006`: A paginação (página, tamanho e totais) MUST considerar apenas as OS do filtro aplicado.

## Non-Functional Requirements
- A ordem e os totais MUST continuar corretos com grande volume de OS e em qualquer página.

## Edge Cases
- Nenhuma OS em andamento → página vazia, total zero.
- Página além do fim → conteúdo vazio mantendo o total.
- Filtro por status inexistente → erro de validação (comportamento atual mantido).

## Acceptance Criteria
- [ ] Sem filtro: ordem por prioridade de status e, no mesmo status, mais antigas primeiro.
- [ ] Sem filtro: nenhuma OS finalizada ou entregue.
- [ ] Filtrando por Finalizada: as OS finalizadas aparecem.
- [ ] Totais da página refletem o filtro.

## Open Questions
- `[NEEDS CLARIFICATION: "mais antiga"]` — assumido pela **ordem de abertura** da OS, não pela data de entrada no status atual (não bloqueia; registrado no plan).
