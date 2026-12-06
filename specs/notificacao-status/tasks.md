# Tasks: Notificação de mudança de status da OS

**Plan:** specs/notificacao-status/plan.md

## Domain

- [x] T001 - `domain/port/outbound/NotificacaoPort`: adicionar `notificarMudancaDeStatus(ordemServicoId, documento, placa, status)`

## Application

- [x] T002 - Criar `application/usecase/RepositorioQueNotificaStatus` (decorador de `OrdemServicoRepository`)

## Adapters

- [x] T003 [P] - `NotificacaoPorEmail`: e-mail de mudança de status
- [x] T004 [P] - `NotificacaoPortStub`: no-op
- [x] T005 - `OrdemServicoBeanConfig`: usar o repositório decorado nos casos de uso que mudam status

## Tests

- [x] T006 - Unit `RepositorioQueNotificaStatusTest`
- [x] T007 - Teste do e-mail de status em `NotificacaoPorEmail`
- [x] T008 - BDD `docs/bdd/uc15_notificar_status.feature` + `NotificarStatusSteps`

## Finalize

- [ ] T009 - Rodar `./gradlew build` (testes + Jacoco ≥ 80%) e corrigir falhas
