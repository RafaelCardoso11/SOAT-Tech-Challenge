# Technical Plan: Webhook de decisão do orçamento

**Spec Ref:** `specs/webhook-orcamento/spec.md`
**Status:** Draft

## Summary
Segue `docs/arquitetura.md` (ADR-0002 hexagonal). Novo adapter de entrada HTTP fora do JWT
(`/api/webhooks/**`), autenticado por um segredo no cabeçalho `X-Webhook-Token`. Um novo caso de uso
`ProcessarDecisaoOrcamentoService` trata a idempotência e delega para os casos de uso existentes de
aprovação e rejeição, sem duplicar regra.

## Requirement Mapping
| Spec Ref | Componente / Camada | Nota |
|---|---|---|
| `FR-001` | `adapter/inbound/web/WebhookOrcamentoController` + `dto/DecisaoOrcamentoWebhookRequest` | `POST /api/webhooks/orcamentos` |
| `FR-002` | `ProcessarDecisaoOrcamentoService` → `AprovarOrcamentoUseCase` | reuso |
| `FR-003` | `ProcessarDecisaoOrcamentoService` → `RejeitarOrcamentoUseCase` | reuso |
| `FR-004`/`FR-005` | `WebhookOrcamentoController` | `MessageDigest.isEqual`; segredo vazio → 401 |
| `FR-006` | `ProcessarDecisaoOrcamentoService` | aprovado já aprovado; recusado já finalizado sem aprovação → devolve a OS |
| `FR-007` | regras do agregado (`check`) | `IllegalStateException` → 409 pelo handler existente |

## Entry Point(s)
- `POST /api/webhooks/orcamentos`, cabeçalho `X-Webhook-Token: <segredo>`
- Corpo: `{ "ordemServicoId": 10, "decisao": "APROVADO" | "RECUSADO", "motivo": "opcional" }`
- Respostas: `200 { status, total }` · `400` decisão inválida · `401` segredo ausente/errado · `404` OS inexistente · `409` conflito

## Component Plan (`modules/ordemservico/.../`)
| Camada | Ação | Caminho | Notas |
|---|---|---|---|
| Domain (port in) | Criar | `domain/port/inbound/ProcessarDecisaoOrcamentoUseCase` | `processar(ordemServicoId, aprovado, motivo)` |
| Application | Criar | `application/usecase/ProcessarDecisaoOrcamentoService` | idempotência + delegação |
| Adapter (in/web) | Criar | `adapter/inbound/web/WebhookOrcamentoController` + DTO | valida segredo |
| Adapter (config) | Modificar | `adapter/config/OrdemServicoBeanConfig` | bean do caso de uso |
| Bootstrap | Modificar | `config/SecurityConfig` | `permitAll` em `/api/webhooks/**` |
| Bootstrap | Modificar | `config/OpenApiConfig` | esquema `webhookToken` (apiKey no cabeçalho) nas rotas de webhook |
| Bootstrap | Modificar | `application.yml` | `webhook.orcamento.token: ${WEBHOOK_ORCAMENTO_TOKEN:}` |

## Data Model / Persistence
- Nenhuma mudança.

## Integrations & Observability
- Sistema externo → oficina. Eventos e e-mails são os dos casos de uso reutilizados.

## Test Strategy
- **Unit (MockK):** `ProcessarDecisaoOrcamentoServiceTest` — aprova, recusa, aprovação repetida, recusa repetida, OS inexistente.
- **Integração (MockMvc + Testcontainers):** `WebhookOrcamentoHttpIntegrationTest` — 401 sem/errado, 200 aprovar e reenviar, 200 recusar, 409 decisão contrária, 400 decisão inválida.
- **BDD:** `docs/bdd/uc16_webhook_orcamento.feature` (`@implementado`) dirigindo o caso de uso com mocks.

## Quality / Lint Risks & Mitigation
- Rota fora do JWT → protegida pelo segredo; sem segredo configurado, tudo é 401.
- Teste de OpenAPI exige `security` só em `/admin/` → o esquema do webhook não interfere.

## Alternatives Considered
- **JWT para o parceiro:** exige emitir e renovar tokens para sistemas externos.
- **HMAC do corpo:** mais seguro, mas exige o parceiro calcular assinatura; fica como evolução.

## Risks / Open Questions
- Segredo único para todos os parceiros (registrado como Non-Goal).
