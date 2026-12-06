# Tasks: Webhook de decisão do orçamento

**Plan:** specs/webhook-orcamento/plan.md

## Domain / Application

- [ ] T001 - `domain/port/inbound/ProcessarDecisaoOrcamentoUseCase`
- [ ] T002 - `application/usecase/ProcessarDecisaoOrcamentoService` (idempotência + delegação)
- [ ] T003 - Bean em `adapter/config/OrdemServicoBeanConfig`

## Adapter (inbound/web)

- [ ] T004 - `WebhookOrcamentoController` + `dto/DecisaoOrcamentoWebhookRequest`

## Bootstrap

- [ ] T005 - `SecurityConfig`: `permitAll` em `/api/webhooks/**`
- [ ] T006 - `OpenApiConfig`: esquema `webhookToken`
- [ ] T007 - `application.yml`: `webhook.orcamento.token`

## Tests

- [ ] T008 - Unit `ProcessarDecisaoOrcamentoServiceTest`
- [ ] T009 - Integração `WebhookOrcamentoHttpIntegrationTest`
- [ ] T010 - BDD `docs/bdd/uc16_webhook_orcamento.feature` + `WebhookOrcamentoSteps`

## Docs

- [ ] T011 - README: rota do webhook e variável `WEBHOOK_ORCAMENTO_TOKEN`; `.env.example`

## Finalize

- [ ] T012 - `./gradlew build` (CI) verde
