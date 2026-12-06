# Abertura de OS com cliente, veículo, serviços e peças (Fase 2)

**Issue:** #131
**Status:** Ready for Plan

## Overview / Problema
Hoje a abertura da OS recebe só o documento do cliente, o veículo e o relato. A Fase 2 pede que a abertura
receba também os dados do cliente e os serviços e peças solicitados, devolvendo a identificação da OS.
Assim o atendente registra tudo numa única chamada, e o orçamento já parte do que o cliente pediu.

## Goals & Non-Goals
**Goals:**
- Receber na abertura os dados do cliente (documento, nome, e-mail), do veículo, o relato e os serviços e peças solicitados.
- Cadastrar o cliente quando o documento ainda não estiver cadastrado e houver nome e e-mail.
- Registrar os serviços e peças solicitados na OS e usá-los para pré-preencher o orçamento.
- Devolver o número único da OS.

**Non-Goals:**
- Gerar orçamento ou reservar peças na abertura (continuam depois do diagnóstico).
- Alterar dados de um cliente já cadastrado.
- Editar os itens solicitados depois da abertura.

## User Stories
- Como **atendente**, quero abrir a OS informando cliente, veículo, serviços e peças numa só operação, para não ter de cadastrar cada parte separadamente.
- Como **mecânico**, quero que o orçamento já venha com os itens pedidos na abertura, para só ajustar o que o diagnóstico mudar.

Comportamento:
- Dado um cliente não cadastrado / Quando abro a OS com nome e e-mail / Então o cliente é cadastrado e a OS é aberta.
- Dado um cliente já cadastrado / Quando abro a OS / Então o cadastro existente é mantido.
- Quando abro a OS com serviços e peças do catálogo / Então a OS guarda os itens e devolve seu número.
- Quando informo um serviço ou peça inexistente ou inativo / Então a OS não é aberta.
- Dada uma OS com itens solicitados e diagnóstico finalizado / Quando o orçamento é gerado sem itens / Então ele usa os itens solicitados.

## Functional Requirements
- `FR-001`: A abertura MUST aceitar documento, nome e e-mail do cliente; nome e e-mail são opcionais.
- `FR-002`: Se o documento não estiver cadastrado e nome e e-mail forem informados, o sistema MUST cadastrar o cliente.
- `FR-003`: Se o cliente já existir, o sistema MUST manter o cadastro sem alterá-lo.
- `FR-004`: A abertura MUST aceitar listas opcionais de serviços e peças solicitados, com as mesmas regras de identificação, descrição, valor e quantidade dos itens de orçamento.
- `FR-005`: Itens que referenciam serviço ou peça inexistente ou inativo MUST impedir a abertura.
- `FR-006`: A OS MUST guardar os itens solicitados e exibi-los no detalhe.
- `FR-007`: Ao gerar o orçamento sem itens, o sistema MUST usar os itens solicitados na abertura; com itens informados, esses prevalecem.
- `FR-008`: A abertura MUST devolver o número único da OS e o status Recebida.
- `FR-009`: Cadastro do cliente e abertura da OS MUST ocorrer juntos: se a abertura falhar, o cliente não fica cadastrado.

## Non-Functional Requirements
- A abertura sem os novos campos MUST continuar funcionando como hoje.

## Edge Cases
- Cliente novo sem nome ou e-mail → abre a OS sem cadastrar (comportamento atual).
- E-mail inválido para cliente novo → dados inválidos, OS não é aberta.
- Peça sem quantidade positiva → dados inválidos.
- Orçamento sem itens e OS sem itens solicitados → dados inválidos (regra atual: orçamento precisa de ao menos um item).

## Acceptance Criteria
- [ ] Abertura completa cadastra o cliente novo, grava os itens e devolve o número.
- [ ] Item inexistente impede a abertura e nada é gravado.
- [ ] Orçamento sem itens usa os solicitados.
- [ ] Abertura no formato antigo continua funcionando.

## Open Questions
- Nenhuma: decisões de pré-preencher o orçamento e cadastrar o cliente novo confirmadas com o time.
