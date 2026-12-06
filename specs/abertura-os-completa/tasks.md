# Tasks: Abertura de OS com cliente, veículo, serviços e peças

**Plan:** specs/abertura-os-completa/plan.md

## Data / persistence

- [x] T001 - `V15__create_item_solicitado.sql`
- [x] T002 - `ItemSolicitadoJpaEntity` + relação em `OrdemServicoJpaEntity`

## Domain

- [x] T003 - `OrdemServico.itensSolicitados` em `criar`/`reconstituir`
- [x] T004 - `CriarOrdemServico`: `nomeCliente`, `emailCliente`, `itens`
- [x] T005 - `ClientePort`

## Application

- [x] T006 - `CriarOrdemServicoService`: valida itens, garante cliente, `@Transactional`
- [x] T007 - `GerarOrcamentoService`: itens solicitados quando o pedido vem vazio

## Adapters

- [x] T008 - `OrdemServicoRepositoryAdapter`: grava e reconstitui itens solicitados
- [x] T009 - `ClienteAdapter`
- [x] T010 - DTOs: `CriarOrdemServicoRequest`, `GerarOrcamentoRequest` (itens opcionais), detalhe com `itensSolicitados`
- [x] T011 - `OrdemServicoBeanConfig`

## Tests

- [x] T012 - Unit: `CriarOrdemServicoServiceTest`, `GerarOrcamentoServiceTest`, `ClienteAdapterTest`
- [x] T013 - Integração: `AberturaOsCompletaHttpIntegrationTest`
- [x] T014 - BDD: cenários novos em `uc01_criar_ordem_de_servico.feature` + `CriarOsSteps`

## Docs

- [x] T015 - README: exemplo de abertura completa

## Finalize

- [ ] T016 - `./gradlew build` (CI) verde
