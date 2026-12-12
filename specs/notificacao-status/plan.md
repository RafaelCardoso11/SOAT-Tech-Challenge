# Technical Plan: Notificação de mudança de status da OS

**Spec Ref:** `specs/notificacao-status/spec.md`
**Status:** Draft

## Summary
Segue `docs/arquitetura.md` (ADR-0002 hexagonal, ADR-0010 notificação por SMTP). Toda mudança de status
passa por `OrdemServicoRepository.salvar`. Um decorador do repositório, na camada de aplicação, compara o
status salvo com o anterior e, se mudou, chama `NotificacaoPort.notificarMudancaDeStatus`. Os casos de uso
não mudam; o decorador é aplicado na montagem dos beans.

## Requirement Mapping
| Spec Ref | Componente / Camada | Nota |
|---|---|---|
| `FR-001` | `application/usecase/RepositorioQueNotificaStatus` + `NotificacaoPort.notificarMudancaDeStatus` | compara status anterior × novo |
| `FR-002` | mesmo decorador | OS sem id (nova) → status anterior nulo → notifica `RECEBIDA` |
| `FR-003` | mesmo decorador | status igual → não notifica |
| `FR-004` | `adapter/outbound/notificacao/NotificacaoPorEmail` | reaproveita `emailDoCliente` |
| `FR-005` | `NotificacaoPorEmail.notificarMudancaDeStatus` | `runCatching` + log `WARN` no adaptador; o núcleo segue sem framework de log |

## Entry Point(s)
- Nenhum novo. Disparado pelos casos de uso existentes que mudam status (criar, diagnóstico, gerar/aprovar/rejeitar orçamento, expirar, finalizar execução, entregar).

## Component Plan (`modules/ordemservico/.../`)
| Camada | Ação | Caminho | Notas |
|---|---|---|---|
| Domain (port out) | Modificar | `domain/port/outbound/NotificacaoPort` | `notificarMudancaDeStatus(ordemServicoId, documento, placa, status)` |
| Application | Criar | `application/usecase/RepositorioQueNotificaStatus` | implementa `OrdemServicoRepository` delegando; notifica após `salvar` |
| Adapter (config) | Modificar | `adapter/config/OrdemServicoBeanConfig` | casos de uso que mudam status recebem o repositório decorado |
| Adapter (out) | Modificar | `adapter/outbound/notificacao/NotificacaoPorEmail` | e-mail "Status da OS #N: <status>" |
| Adapter (out) | Modificar | `adapter/outbound/notificacao/NotificacaoPortStub` | no-op |

## Data Model / Persistence
- Nenhuma mudança.

## Integrations & Observability
- SMTP (Mailpit em dev, já existente). Log `WARN` quando o envio falha.

## Test Strategy
- **Unit (MockK):** `RepositorioQueNotificaStatusTest` — OS nova notifica `RECEBIDA`; status mudou notifica; status igual não notifica; consultas repassadas.
- **Adapter:** `NotificacaoPorEmailTest` — destinatário, assunto e corpo do aviso; falha de SMTP não propaga.
- **Integração:** `EmailOrcamentoClienteIntegrationTest` passa a esperar os avisos de status além do e-mail do orçamento.
- **BDD:** `docs/bdd/uc15_notificar_status.feature` (`@implementado`) dirigindo o decorador com repositório e notificação mockados.

## Quality / Lint Risks & Mitigation
- Leitura extra (`buscarPorId`) a cada `salvar` de OS existente → custo baixo frente ao ganho de não espalhar chamadas por oito casos de uso.
- E-mail duplicado em Aguardando Aprovação e Finalizada (já há e-mails específicos) → aceito; os textos têm propósitos diferentes.

## Alternatives Considered
- **Chamar a notificação em cada caso de uso:** oito pontos de alteração e fácil esquecer um novo caso de uso.
- **Listener de eventos de domínio:** os eventos não mapeiam 1:1 para status (ex.: diagnóstico finalizado pode ou não encerrar a OS).

## Risks / Open Questions
- Interpretação do enunciado registrada na spec (aviso de saída, não comando de entrada por e-mail).
