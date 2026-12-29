# Technical Plan: Listar Ordens de Serviço por prioridade

**Spec Ref:** `specs/listar-ordens/spec.md`
**Status:** Draft

## Summary
Segue `docs/arquitetura.md` (ADR-0002 hexagonal, ADR-0004 schema por módulo). Mudança só no lado de leitura da listagem administrativa. O domínio passa a declarar quais status estão
"em andamento" e em que prioridade; o adapter de persistência faz filtro e ordenação numa única query
paginada. Controller, caso de uso e DTOs não mudam de contrato.

## Requirement Mapping
| Spec Ref | Componente / Camada | Nota |
|---|---|---|
| `FR-001` | `OrdemServicoSpringDataRepository.listarPorPrioridade` | `order by case status ...` |
| `FR-002` | mesma query | desempate por `id` crescente (ordem de abertura) |
| `FR-003` | `StatusOS.EM_ANDAMENTO_POR_PRIORIDADE` + `OrdemServicoRepositoryAdapter.listar` | sem filtro, usa só os status em andamento |
| `FR-004` | nenhum delete; filtro explícito continua aceitando qualquer status | exclusão lógica |
| `FR-005` | `OrdemServicoRepositoryAdapter.listar` | filtro vira lista de um status; mesma ordenação |
| `FR-006` | `countQuery` com o mesmo `where` | totais coerentes |

## Entry Point(s)
- `GET /api/admin/ordens[?status=&page=&size=]` (JWT) — contrato inalterado; muda a ordem e o conjunto padrão.

## Component Plan (`modules/ordemservico/.../`)
| Camada | Ação | Caminho | Notas |
|---|---|---|---|
| Domain (model) | Modificar | `domain/model/StatusOS` | `EM_ANDAMENTO_POR_PRIORIDADE` |
| Domain (port out) | Modificar | `domain/port/outbound/OrdemServicoRepository` | KDoc de `listar` com a nova regra |
| Adapter (out/persist) | Modificar | `adapter/outbound/persistence/OrdemServicoSpringDataRepository` | `listarPorPrioridade` substitui `findAllBy`/`findByStatus` |
| Adapter (out/persist) | Modificar | `adapter/outbound/persistence/OrdemServicoRepositoryAdapter` | `listar` monta o filtro e chama a nova query |

## Data Model / Persistence
- Sem migração. A query usa `ordem_servico.status` e `id`.

## Integrations & Observability
- Nenhuma integração nova; sem evento de domínio (leitura).

## Test Strategy
- **BDD:** `docs/bdd/uc14_listar_ordens.feature` (tag `@integracao`), executada por uma suíte Cucumber separada (`RunCucumberIntegracaoTest`) com `cucumber-spring`: contexto Spring real e Postgres via Testcontainers, porque a regra vive na query.
- **Integração (Testcontainers):** `ListarOrdensPersistenceIntegrationTest` (ordem por prioridade, mais antiga primeiro, exclusão de finalizadas/entregues, filtro explícito, paginação) e `ConsultarOrdensAdminHttpIntegrationTest` (fluxo HTTP real até `EM_EXECUCAO` e `FINALIZADA`).
- **Unit:** `ConsultarOrdensService` não muda (validação de página/tamanho já coberta).

## Quality / Lint Risks & Mitigation
- Testes de integração compartilham o banco entre métodos da classe → asserções filtram pelas OS criadas no próprio teste.
- Prioridade duplicada entre `StatusOS` e o `case` da query → teste de integração valida a ordem completa da lista contra `EM_ANDAMENTO_POR_PRIORIDADE`.

## Alternatives Considered
- **Ordenar em memória no caso de uso:** quebra a paginação. Descartado.
- **Coluna `prioridade` na tabela:** exige migração e manter dado derivado. Descartado.
- **Data de entrada no status atual como "mais antiga":** exige join com `transicao_status`; a ordem de abertura atende o enunciado.

## Risks / Open Questions
- **"Mais antiga" = ordem de abertura** (`id` crescente, gerado na criação). Alternativa (data de entrada no status atual) descartada acima.
- **BDD com Spring:** a suíte `@implementado` (mocks) segue com o `DefaultObjectFactory`; só a suíte `@integracao` usa o `SpringFactory`, para não subir contexto Spring nos cenários rápidos.
