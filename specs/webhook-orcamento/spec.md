# Webhook de decisão do orçamento (Fase 2)

**Issue:** #132
**Status:** Ready for Plan

## Overview / Problema
Hoje o orçamento é aprovado pelo atendente ou pelo cliente, no link do e-mail. A Fase 2 pede um ponto de
entrada para **notificações externas** de aprovação ou recusa: um sistema de terceiros (portal, WhatsApp
Business, CRM) que coleta a decisão do cliente e avisa a oficina.

## Goals & Non-Goals
**Goals:**
- Receber de um sistema externo a decisão do cliente (aprovado ou recusado, com motivo opcional) sobre o orçamento de uma OS.
- Aceitar só notificações de remetentes autorizados por um segredo compartilhado.
- Tolerar reenvio da mesma notificação sem erro nem efeito duplicado.

**Non-Goals:**
- Cadastro de múltiplos parceiros ou segredos por parceiro.
- Assinatura criptográfica do corpo da mensagem.
- Mudar as formas atuais de aprovação (atendente e link do e-mail).

## User Stories
- Como **sistema parceiro**, quero avisar a oficina de que o cliente aprovou ou recusou o orçamento, para a OS seguir sem intervenção manual.
- Como **oficina**, quero ignorar notificações de remetentes desconhecidos, para que ninguém aprove orçamentos indevidamente.

Comportamento:
- Dada uma OS aguardando aprovação / Quando chega uma notificação autorizada de aprovação / Então a OS vai para Em Execução.
- Dada uma OS aguardando aprovação / Quando chega uma notificação autorizada de recusa com motivo / Então a OS é finalizada e o motivo registrado.
- Dada uma OS já aprovada / Quando a mesma aprovação chega de novo / Então a resposta é de sucesso e nada muda.
- Quando chega uma notificação sem o segredo ou com segredo errado / Então ela é rejeitada como não autorizada e nada muda.

## Functional Requirements
- `FR-001`: O sistema MUST receber notificações com a OS, a decisão (aprovado ou recusado) e um motivo opcional.
- `FR-002`: Uma aprovação MUST ter o mesmo efeito da aprovação existente (OS em execução, eventos e avisos).
- `FR-003`: Uma recusa MUST ter o mesmo efeito da rejeição existente (OS finalizada, reservas liberadas, motivo registrado).
- `FR-004`: O sistema MUST rejeitar como não autorizada a notificação sem segredo ou com segredo inválido.
- `FR-005`: Sem segredo configurado, o sistema MUST rejeitar todas as notificações.
- `FR-006`: Repetir a mesma decisão já aplicada MUST responder com sucesso sem novo efeito.
- `FR-007`: Decisão contrária a uma já aplicada MUST ser recusada como conflito.

## Non-Functional Requirements
- O segredo vem da configuração do ambiente, nunca do código, e é comparado em tempo constante.

## Edge Cases
- OS inexistente → não encontrado.
- Decisão desconhecida → dados inválidos.
- Orçamento expirado → conflito (regra existente).
- OS fora de Aguardando Aprovação e sem decisão anterior equivalente → conflito.

## Acceptance Criteria
- [ ] Aprovação e recusa externas mudam a OS como as operações existentes.
- [ ] Segredo ausente ou errado → não autorizado.
- [ ] Reenvio idempotente; decisão contrária → conflito.

## Open Questions
- Nenhuma bloqueante.
