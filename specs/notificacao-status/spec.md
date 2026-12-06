# Notificação de mudança de status da OS (Fase 2)

**Issue:** #133
**Status:** Ready for Plan

## Overview / Problema
Hoje o cliente só recebe e-mail quando o orçamento é gerado e quando o veículo fica pronto. Nas demais
etapas ele precisa consultar a OS para saber o andamento. A Fase 2 pede que a atualização de status da
OS chegue ao cliente por uma ferramenta como o e-mail.

## Goals & Non-Goals
**Goals:**
- Avisar o cliente por e-mail sempre que a OS mudar de status, incluindo a abertura.
- Informar no aviso o número da OS, o novo status e a placa do veículo.

**Non-Goals:**
- Novos canais (SMS, WhatsApp, push).
- Alterar os e-mails já existentes (orçamento gerado, rejeitado, expirado, veículo pronto).
- Retentativa ou fila de envio.

## User Stories
- Como **cliente**, quero receber um e-mail a cada mudança de status da minha OS, para acompanhar o atendimento sem precisar consultar.
- Como **atendente**, quero que o aviso saia sozinho, para não precisar avisar o cliente manualmente.

Comportamento:
- Dada uma OS Recebida / Quando o diagnóstico é iniciado / Então o cliente recebe um e-mail informando o status Em Diagnóstico.
- Dada uma OS / Quando uma operação não muda o status (ex.: registrar inspeção) / Então nenhum e-mail de status é enviado.
- Dado que o envio de e-mail falha / Quando o status muda / Então a mudança de status é mantida.

## Functional Requirements
- `FR-001`: A cada mudança de status de uma OS, o sistema MUST enviar ao cliente um aviso com o número da OS, o novo status e a placa.
- `FR-002`: A abertura da OS MUST gerar o aviso com o status Recebida.
- `FR-003`: Operações que não mudam o status MUST NOT gerar aviso de status.
- `FR-004`: O aviso MUST ir para o e-mail cadastrado do cliente; sem cadastro, para o destinatário padrão (regra já existente).
- `FR-005`: Falha no envio MUST NOT desfazer nem impedir a mudança de status.

## Non-Functional Requirements
- O aviso é best-effort: falhas são registradas em log.

## Edge Cases
- Cliente sem cadastro → destinatário padrão.
- Servidor de e-mail indisponível → status persistido, falha logada.
- Envio desligado por configuração → nenhum e-mail (comportamento atual).

## Acceptance Criteria
- [ ] Cada transição de status gera um e-mail visível no Mailpit.
- [ ] Operações sem mudança de status não geram e-mail de status.
- [ ] Falha de envio não afeta a OS.

## Open Questions
- `[NEEDS CLARIFICATION: "atualização de status via e-mail"]` — interpretado como **avisar o cliente** da atualização. Receber comandos de mudança de status por e-mail (entrada) fica fora (não bloqueia).
