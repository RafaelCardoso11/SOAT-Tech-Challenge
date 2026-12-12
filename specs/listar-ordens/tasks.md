# Tasks: Listar Ordens de Serviço por prioridade

**Plan:** specs/listar-ordens/plan.md

## Domain

- [x] T001 - Em `domain/model/StatusOS`: adicionar `EM_ANDAMENTO_POR_PRIORIDADE` (`EM_EXECUCAO`, `AGUARDANDO_APROVACAO`, `EM_DIAGNOSTICO`, `RECEBIDA`)
- [x] T002 - Atualizar o KDoc de `OrdemServicoRepository.listar` com a nova regra

## Data / persistence

- [x] T003 - Em `OrdemServicoSpringDataRepository`: criar `listarPorPrioridade(status, pageable)` (JPQL com `order by case`, desempate por `id`, `countQuery`) e remover `findAllBy`/`findByStatus`
- [x] T004 - Em `OrdemServicoRepositoryAdapter.listar`: sem filtro usar `EM_ANDAMENTO_POR_PRIORIDADE`; com filtro usar só o status pedido

## Tests

- [x] T005 - `ListarOrdensPersistenceIntegrationTest`: prioridade + mais antiga primeiro; exclusão de finalizadas/entregues; filtro explícito traz finalizada; paginação por status
- [x] T006 - `ConsultarOrdensAdminHttpIntegrationTest`: listagem HTTP com OS em execução, diagnóstico, recebida e finalizada

## BDD

- [x] T009 - `docs/bdd/uc14_listar_ordens.feature` (`@integracao`) + `bootstrap/.../bddintegracao/` (Cucumber com contexto Spring e Postgres via Testcontainers)

## Docs

- [x] T007 - README: regra da listagem na tabela de rotas de OS

## Finalize

- [ ] T008 - Rodar `./gradlew build` (testes + Jacoco ≥ 80%) e corrigir falhas
