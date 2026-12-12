# Technical Plan: Abertura de OS com cliente, veículo, serviços e peças

**Spec Ref:** `specs/abertura-os-completa/spec.md`
**Status:** Draft

## Summary
Segue `docs/arquitetura.md` (ADR-0002 hexagonal, ADR-0005/0006 fronteiras por portas). O agregado
`OrdemServico` passa a guardar `itensSolicitados` (`ItemSolicitado`, já existente). A abertura valida os
itens com o `MontadorDeItensOrcamento` (mesmas regras do orçamento) e garante o cliente por uma nova porta
de saída `ClientePort`, implementada por um adapter que usa as portas de entrada do módulo `cadastro`.
`GerarOrcamentoService` usa os itens solicitados quando o pedido vem sem itens.

## Requirement Mapping
| Spec Ref | Componente / Camada | Nota |
|---|---|---|
| `FR-001` | `dto/CriarOrdemServicoRequest` + `CriarOrdemServico` | `nome`, `email` opcionais |
| `FR-002`/`FR-003` | `domain/port/outbound/ClientePort` + `adapter/outbound/cliente/ClienteAdapter` | busca por documento; cadastra se ausente e com nome+e-mail |
| `FR-004`/`FR-005` | `CriarOrdemServicoService` + `MontadorDeItensOrcamento` | valida com o catálogo; erro → 404/400 pelo handler existente |
| `FR-006` | `OrdemServico.itensSolicitados` + `ItemSolicitadoJpaEntity` + `OrdemServicoDetalheResponse` | persistido na abertura |
| `FR-007` | `GerarOrcamentoService` + `GerarOrcamentoRequest` (itens com padrão vazio) | `itens.ifEmpty { ordem.itensSolicitados }` |
| `FR-008` | `OrdemServicoController` | resposta atual `{ id, status }` |
| `FR-009` | `@Transactional` em `CriarOrdemServicoService` | cadastro e OS na mesma transação |

## Entry Point(s)
`POST /api/admin/ordens` (JWT), formato atual mais campos opcionais:
```json
{ "documento": "123.456.789-09", "nome": "Maria", "email": "maria@email.com",
  "placa": "ABC1D23", "marca": "Fiat", "modelo": "Uno", "ano": 2020, "relato": "Barulho ao frear",
  "servicos": [ { "servicoId": 1 }, { "descricao": "Alinhamento", "valor": 80.00 } ],
  "pecas": [ { "itemEstoqueId": 3, "quantidade": 2 } ] }
```
Resposta `201 { "id": 10, "status": "RECEBIDA" }`. `POST /api/admin/ordens/{id}/orcamento` passa a aceitar corpo sem `itens`.

## Component Plan (`modules/ordemservico/.../`)
| Camada | Ação | Caminho | Notas |
|---|---|---|---|
| Domain (model) | Modificar | `domain/model/OrdemServico` | `itensSolicitados` em `criar` e `reconstituir` |
| Domain (port in) | Modificar | `domain/port/inbound/CriarOrdemServicoUseCase` | `nomeCliente`, `emailCliente`, `itens` no comando |
| Domain (port out) | Criar | `domain/port/outbound/ClientePort` | `garantirCadastro(documento, nome, email)` |
| Application | Modificar | `application/usecase/CriarOrdemServicoService` | valida itens, garante cliente, `@Transactional` |
| Application | Modificar | `application/usecase/GerarOrcamentoService` | fallback para itens solicitados |
| Adapter (out) | Criar | `adapter/outbound/cliente/ClienteAdapter` | usa `ConsultarClienteUseCase` e `GerenciarClienteUseCase` |
| Adapter (out/persist) | Criar/Modificar | `ItemSolicitadoJpaEntity`, `OrdemServicoJpaEntity`, `OrdemServicoRepositoryAdapter` | grava na criação, reconstitui |
| Adapter (in/web) | Modificar | `dto/CriarOrdemServicoRequest`, `dto/OrcamentoDtos`, `dto/OrdemServicoAdminDtos`, `OrdemServicoController` | novos campos |
| Adapter (config) | Modificar | `OrdemServicoBeanConfig` | injeta `CatalogoPort` e `ClientePort` |

## Data Model / Persistence
- Migração `V15__create_item_solicitado.sql`: tabela `ordemservico.item_solicitado` (`id`, `ordem_servico_id` FK, `tipo`, `descricao`, `valor`, `servico_id`, `item_estoque_id`, `quantidade`) + índice por OS.

## Integrations & Observability
- `cadastro` via portas de entrada públicas (ADR-0005), como já faz o `CatalogoAdapter`.
- Evento `OrdemServicoCriada` inalterado.

## Test Strategy
- **Unit:** `CriarOrdemServicoServiceTest` (itens válidos, item inexistente, cliente garantido); `GerarOrcamentoServiceTest` (fallback); `ClienteAdapterTest` (existe, novo com dados, novo sem dados).
- **Integração:** `AberturaOsCompletaHttpIntegrationTest` — abertura completa cadastra cliente e grava itens; item inexistente → 404 sem OS nem cliente; orçamento sem itens usa os solicitados; formato antigo continua.
- **BDD:** `docs/bdd/uc01_criar_ordem_de_servico.feature` ganha cenários de abertura com itens e cliente novo.

## Quality / Lint Risks & Mitigation
- Muitos testes constroem `CriarOrdemServicoService` e `CriarOrdemServico` → novos parâmetros com valor padrão quando possível; testes atualizados.
- Itens solicitados guardam o pedido cru (ids, descrição e valor opcionais); preço é resolvido no orçamento, com o catálogo vigente.

## Alternatives Considered
- **Payload aninhado (`cliente`, `veiculo`):** mais expressivo, mas quebra o contrato atual e o vídeo da Fase 1.
- **Gerar orçamento na abertura:** pula o diagnóstico; descartado com o time.

## Risks / Open Questions
- Cliente inativo com o mesmo documento: mantido sem alteração (FR-003); a OS é aberta normalmente, como hoje.
