# Tasks: Webhook de decisão do orçamento

**Plan:** specs/webhook-orcamento/plan.md

## Domain / Application

- [x] T001 - `domain/port/inbound/ProcessarDecisaoOrcamentoUseCase`
- [x] T002 - `application/usecase/ProcessarDecisaoOrcamentoService` (idempotência + delegação)
- [x] T003 - Bean em `adapter/config/OrdemServicoBeanConfig`

## Adapter (inbound/web)

- [x] T004 - `WebhookOrcamentoController` + `dto/DecisaoOrcamentoWebhookRequest`

## Bootstrap

- [x] T005 - `SecurityConfig`: `permitAll` em `/api/webhooks/**`
- [x] T006 - `OpenApiConfig`: esquema `webhookToken`
- [x] T007 - `application.yml`: `webhook.orcamento.token`

## Tests

- [x] T008 - Unit `ProcessarDecisaoOrcamentoServiceTest`
- [x] T009 - Integração `WebhookOrcamentoHttpIntegrationTest`
- [x] T010 - BDD `docs/bdd/uc16_webhook_orcamento.feature` + `WebhookOrcamentoSteps`

## Docs

- [x] T011 - README: rota do webhook e variável `WEBHOOK_ORCAMENTO_TOKEN`; `.env.example`

## Finalize

- [ ] T012 - `./gradlew build` (CI) verde
