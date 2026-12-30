# Sistema de Gestão de Oficina Mecânica

[![CI/CD](https://github.com/RafaelCardoso11/SOAT-Tech-Challenge/actions/workflows/cd.yml/badge.svg)](https://github.com/RafaelCardoso11/SOAT-Tech-Challenge/actions/workflows/cd.yml)

Tech Challenge — Fases 1 e 2 (FIAP SOAT)

## Fase 2 — escalabilidade e automação

Com a demanda maior e a expansão para novas unidades, a oficina precisa de alta disponibilidade e de
deploy automatizado. Nesta fase a aplicação da Fase 1 evolui para:

- **Escalar sob demanda**: Kubernetes com Horizontal Pod Autoscaler por CPU e memória
- **Automatizar provisionamento e deploy**: Terraform para o cluster e o banco na AWS, manifestos Kustomize por ambiente, Argo CD e pipeline de CI/CD
- **Manter a qualidade**: arquitetura hexagonal, SDD + BDD e testes automatizados com gate de cobertura
- **Novas APIs**: abertura de OS com cliente, serviços e peças; listagem por prioridade; webhook de aprovação do orçamento; aviso de mudança de status por e-mail

### Evolução do código desde a Fase 1

A Fase 1 já nasceu em arquitetura hexagonal. Nesta fase, o código foi refatorado para receber as novas regras sem
acoplar os módulos nem repetir lógica:

- **OS e cadastro separados por porta**: a abertura da OS cadastra o cliente pela `ClientePort`, implementada pelo `ClienteAdapter`; o caso de uso não conhece o módulo `cadastro`.
- **Aviso de status em um só lugar**: o decorador `RepositorioQueNotificaStatus` detecta a mudança ao salvar a OS, em vez de cada caso de uso chamar a notificação.
- **Webhook sem regra duplicada**: `ProcessarDecisaoOrcamentoService` traduz a decisão externa e reaproveita os casos de uso de aprovar e rejeitar.
- **Prioridade no domínio**: a ordem dos status em andamento fica em `StatusOS`, e a ordenação é feita no banco, com paginação.
- **Pronto para várias réplicas**: o job de expiração de orçamentos usa trava distribuída (ShedLock).

O domínio não importa nenhum framework. A única dependência do Spring nos casos de uso é o `@Transactional`
([ADR-0009](docs/arquitetura.md#adr-0009--transações-e-consistência)).

### Componentes da aplicação

```mermaid
flowchart LR
    atendente([Atendente / Mecânico]) -->|JWT| api
    cliente([Cliente]) -->|status, link do orçamento| api
    parceiro([Sistema externo]) -->|X-Webhook-Token| api
    subgraph api[Monolito modular]
        os[ordemservico<br/>OS, diagnóstico, orçamento]
        cad[cadastro<br/>clientes, veículos, serviços]
        est[estoque<br/>peças, reservas, baixa]
        aut[autenticacao<br/>JWT]
        os -->|portas| cad
        os -->|portas| est
    end
    api -->|JDBC, schema por módulo| pg[(PostgreSQL 16)]
    api -->|SMTP| mail[Mailpit / SMTP]
    mail -.->|e-mail de status e orçamento| cliente
```

### Infraestrutura provisionada

São dois ambientes com a mesma base de manifestos:

| Ambiente | Cluster | Banco | Para quê |
|---|---|---|---|
| **AWS** | EKS, criado pelo Terraform | RDS PostgreSQL 16, criado pelo Terraform | Nuvem, ligada para teste e demonstração |
| **kind** | Local ou no runner do GitHub Actions | PostgreSQL no cluster (StatefulSet) | Desenvolvimento e CI/CD, sem custo |

**AWS (Terraform em [`infra/`](infra/README.md))**

```mermaid
flowchart TB
    tf[Terraform<br/>state em S3] -->|cria| vpc
    subgraph vpc[VPC, 2 zonas]
        subgraph pub[Subnets públicas]
            subgraph eks[EKS, 2 nós]
                ms[metrics-server] -->|métricas| hpa[HPA<br/>2 a 6 pods]
                svc[Service oficina] --> dep[Deployment oficina]
                hpa -->|escala| dep
                dep --> cfg[ConfigMap e Secrets]
                dep --> mp[Mailpit]
            end
        end
        subgraph priv[Subnets privadas]
            rds[(RDS PostgreSQL 16<br/>db.t3.micro)]
        end
    end
    ghcr[Imagem no GHCR] --> dep
    dep -->|5432, só a partir do cluster| rds
    usuario([Usuário]) -->|port-forward ou Load Balancer| svc
```

**kind (desenvolvimento e CI)**

```mermaid
flowchart TB
    subgraph kind[Cluster kind, 3 nós]
        ms[metrics-server]
        subgraph ns[oficina-dev / oficina-prod]
            svc[Service oficina<br/>NodePort 30080 / 30081] --> dep
            hpa[HPA<br/>CPU 70% · memória 85%] -->|escala| dep[Deployment oficina<br/>probes do Actuator]
            dep --> cm[ConfigMap oficina-config]
            dep --> sec[Secrets<br/>banco, JWT, token do webhook]
            dep --> pgsvc[Service postgres] --> sts[StatefulSet postgres<br/>volume persistente]
            dep --> mp[Mailpit]
        end
        ms -->|métricas| hpa
        argo[Argo CD<br/>Applications dev e prod] -.->|sync de k8s/overlays| ns
    end
    usuario([localhost:8080]) --> svc
```

### Fluxo de deploy

```mermaid
flowchart LR
    dev([push na main]) --> ci[CI<br/>build, testes, Jacoco ≥ 80%]
    ci --> img[Imagem Docker<br/>push no GHCR :sha e :latest]
    img --> k8s[Deploy<br/>cluster kind no runner]
    k8s --> db[Banco<br/>StatefulSet postgres]
    db --> app[Aplicação<br/>kustomize overlay dev]
    app --> smoke[Smoke test<br/>health, login, listagem]
    img -.->|tag em overlays/prod| argo[Argo CD<br/>sync manual de prod]
    tf[Terraform<br/>EKS + RDS] --> aws[deploy-aws.sh<br/>overlay aws, manual]
    img -.->|:sha| aws
```

### Deploy em Kubernetes

Pré-requisitos: Docker, [kind](https://kind.sigs.k8s.io/) e kubectl.

```bash
./k8s/deploy.sh                          # cluster kind + metrics-server + banco + aplicação (overlay dev)
kubectl -n oficina-dev get pods,svc,hpa
curl http://localhost:8080/actuator/health/readiness
./k8s/carga/demonstrar-hpa.sh            # carga com k6 e acompanhamento do HPA
kind delete cluster --name oficina
```

Estrutura dos manifestos, diferenças entre ambientes e uso com Argo CD: [`k8s/README.md`](k8s/README.md).

**Saúde e atualização sem parada** ([ADR-0014](docs/arquitetura.md#adr-0014--saúde-dos-pods-e-migrations-com-várias-réplicas)):

- **Probes**: startup, liveness e readiness usam o Spring Boot Actuator (`/actuator/health/liveness` e `/actuator/health/readiness`).
- **Migrations**: o Flyway roda na subida de cada pod, e a trava no PostgreSQL garante que só uma réplica aplique as mudanças por vez.
- **Rolling update**: `maxUnavailable: 0` mantém os pods antigos atendendo até os novos ficarem prontos.

### Provisionamento com Terraform (AWS)

Cria a VPC, o cluster EKS com node group e metrics-server e o RDS PostgreSQL. Pré-requisitos: Terraform ≥ 1.10, AWS CLI v2,
kubectl e uma sessão ativa do AWS Academy Learner Lab com as credenciais em `~/.aws/credentials`.

```bash
./infra/init.sh                          # cria o bucket do state, se faltar, e roda o init
terraform -chdir=infra plan
terraform -chdir=infra apply             # ~12 min
./k8s/deploy-aws.sh                      # aplica o overlay aws, com o endereço e a senha do RDS
kubectl --context oficina-aws -n oficina-aws port-forward svc/oficina 8080:80
```

Ao terminar, destrua o ambiente, porque o EKS cobra mesmo com o lab parado:

```bash
kubectl --context oficina-aws delete namespace oficina-aws
terraform -chdir=infra destroy
```

Recursos criados, custos, limites do lab e state: [`infra/README.md`](infra/README.md).

**Validado na AWS em 2026-12-13**: 17 recursos criados em 11min31s, APIs funcionando com o RDS e HPA indo de 2 a 6 pods em
54.505 requisições sem falha. O ambiente foi destruído ao final, para não consumir o crédito do lab. Registro completo:
[`docs/evidencias/validacao-aws.md`](docs/evidencias/validacao-aws.md).

### Pipeline de CI/CD

| Workflow | Quando | Etapas |
|---|---|---|
| [`ci.yml`](.github/workflows/ci.yml) | Pull requests | Build, testes unitários, integração (Testcontainers) e BDD, gate Jacoco; `fmt` e `validate` do Terraform, sem credenciais |
| [`cd.yml`](.github/workflows/cd.yml) | Push na `main` | CI → imagem no GHCR → cluster kind → banco → aplicação → smoke test → estado do HPA |
| [`security.yml`](.github/workflows/security.yml) | Push na `main` e semanal | Trivy na imagem |

O deploy automático usa um cluster kind criado no runner: cada push na `main` aplica o banco e os manifestos e testa a API.
O deploy na AWS é manual porque as credenciais do Learner Lab expiram a cada sessão e o lab não permite criar o papel IAM
que o GitHub usaria no lugar delas (OIDC). A imagem é a mesma, publicada no GHCR pela pipeline.

### Collection das APIs

- Swagger UI: `http://localhost:8080/swagger-ui.html` · OpenAPI: `http://localhost:8080/v3/api-docs`
- OpenAPI versionado (importável no Postman e no Insomnia): [`docs/api/openapi.json`](docs/api/openapi.json)
- Requisições da demonstração (REST Client do VS Code / IntelliJ HTTP Client): [`docs/apresentacao/fase2/demo.http`](docs/apresentacao/fase2/demo.http)

### Vídeo da Fase 2

Roteiro em [`docs/apresentacao/fase2/roteiro.md`](docs/apresentacao/fase2/roteiro.md). Link do vídeo: _a publicar_.

## Objetivo (Fase 1)

Substituir o controle manual (anotações e planilhas) de uma oficina mecânica de médio porte por um sistema que organize o atendimento, o diagnóstico, o orçamento, a execução e a entrega dos veículos, com controle de peças e acompanhamento do status da Ordem de Serviço (OS).

## Solução

API REST para a gestão de Ordens de Serviço:

- Abertura da OS com dados do cliente e do veículo
- Diagnóstico, orçamento e reserva de peças
- Aprovação, rejeição, revisão e expiração de orçamentos pelo cliente
- Execução com baixa de peças no estoque e entrega do veículo
- Consulta do status da OS pelo cliente
- CRUD de clientes, veículos, serviços e peças (APIs administrativas protegidas por JWT)

Status da OS: `Recebida` → `Em diagnóstico` → `Aguardando aprovação` → `Em execução` → `Finalizada` → `Entregue`

A OS também vai direto para `Finalizada` (encerrada) quando a peça não é identificada no diagnóstico, quando falta peça no estoque para o orçamento ou quando o orçamento é rejeitado ou expira.

### Casos de uso

| UC | Caso de uso | Situação |
|----|-------------|----------|
| UC01 | Criar Ordem de Serviço | ✅ |
| UC02 | Realizar Diagnóstico | ✅ |
| UC03 | Gerar Orçamento | ✅ |
| UC04 | Reservar Peça | ✅ na geração e revisão do orçamento |
| UC05 | Aprovar Orçamento | ✅ |
| UC06 | Rejeitar Orçamento | ✅ |
| UC07 | Revisar Orçamento | ✅ |
| UC08 | Expirar Orçamento | ✅ |
| UC09 | Iniciar Execução | ✅ |
| UC10 | Finalizar Execução | ✅ |
| UC11 | Entregar Veículo | ✅ |
| UC12 | Consultar Status | ✅ |
| UC13 | Tempo Médio de Execução | ✅ |
| UC14 | Listar OS por prioridade (Fase 2) | ✅ |
| UC15 | Notificar mudança de status por e-mail (Fase 2) | ✅ |
| UC16 | Receber decisão do orçamento por webhook (Fase 2) | ✅ |

## Arquitetura

**Monolito modular** com arquitetura **hexagonal** (Ports & Adapters), um módulo Gradle por *bounded context*. É um único deployable em camadas, como pede o enunciado, mas cada contexto pode ser extraído como serviço sem reescrever o domínio.

```
Adapter IN (REST, scheduler) → Application (use cases) → Domain (agregados, VOs, eventos) → Portas OUT → Adapter OUT (JPA, SMTP, outro módulo)
```

| Módulo | Subdomínio | Responsabilidade |
|--------|-----------|------------------|
| `ordemservico` | Principal (core) | Ciclo de vida da OS, diagnóstico e orçamento |
| `cadastro` | Suporte | Clientes, veículos e serviços |
| `estoque` | Suporte | Peças e insumos, reserva, liberação e baixa |
| `autenticacao` | Genérico | Login e emissão/validação de JWT |
| `shared-kernel` | — | VOs `Documento` (CPF/CNPJ), `Placa`, `Dinheiro` e `DomainEvent` |

Documento de arquitetura: [`docs/arquitetura.md`](docs/arquitetura.md)

Diagramas C4 em [`docs/c4/`](docs/c4/) (Mermaid, importáveis no Miro):

- [Nível 1 — Contexto](docs/c4/c4-nivel1-contexto.mmd)
- [Nível 2 — Contêineres](docs/c4/c4-nivel2-conteineres.mmd)
- [Nível 3 — Componentes](docs/c4/c4-nivel3-componentes.mmd)
- [Implantação — EKS e kind](docs/c4/c4-implantacao.mmd)

## Tecnologias

- Kotlin 1.9 (JVM 17) + Spring Boot 3.5 (Web, Data JPA, Security, Mail, Actuator)
- PostgreSQL 16 com migrations Flyway
- JWT (JJWT 0.12) e BCrypt
- Swagger / OpenAPI (springdoc 2.8)
- JUnit 5, MockK, AssertJ, Testcontainers, Cucumber-JVM e Jacoco
- Docker e Docker Compose (app + PostgreSQL + Mailpit)
- Trivy (scan de vulnerabilidades) e GitHub Actions
- Terraform, Amazon EKS e Amazon RDS (AWS Academy)
- Kubernetes (EKS e kind), Kustomize, HPA, metrics-server e Argo CD
- GitHub Container Registry (GHCR) e k6 (teste de carga)

## Banco de dados

**PostgreSQL**, pelos motivos:

- **ACID**: reserva e baixa de peças e as transições de status da OS precisam de transação forte entre várias tabelas.
- **Integridade**: unicidade de CPF/CNPJ, placa e nome do item de estoque, chaves estrangeiras e `CHECK`s (saldo ≥ 0, reservado ≤ saldo).
- **Concorrência**: lock pessimista de linha no item de estoque durante reserva, entrada e baixa.
- **Isolamento por contexto**: um schema por módulo (`autenticacao`, `cadastro`, `estoque`, `ordemservico`), sem `JOIN` entre schemas; cada um pode virar o banco de um microsserviço.

As migrations ficam em `bootstrap/src/main/resources/db/migration/` e rodam na subida da aplicação.

## Pré-requisitos

- Docker
- Docker Compose
- JDK 17, só para rodar a aplicação e os testes fora do Docker (`./gradlew build`, `./gradlew :bootstrap:bootRun`)

## Execução

Ambiente completo (app + PostgreSQL + Mailpit) via Docker:

```bash
cp .env.example .env            # ajuste os valores
docker compose -f docker/docker-compose.yml up --build
```

Localmente, a aplicação precisa de um PostgreSQL acessível (via `SPRING_DATASOURCE_*`). Suba só o banco pelo compose e rode a app:

```bash
docker compose -f docker/docker-compose.yml up -d postgres
./gradlew :bootstrap:bootRun
```

Sanidade: `curl http://localhost:8080/api/ping` → `{"aplicacao":"oficina","status":"ok"}`
e `http://localhost:8080/actuator/health` → `{"status":"UP"}`.

## Testes

```bash
./gradlew build
```

Roda testes unitários e de integração e aplica o gate de cobertura (Jacoco ≥ 80% nos módulos de domínio). Os testes de integração usam Testcontainers e sobem um PostgreSQL efêmero — exigem Docker em execução (são pulados automaticamente quando o Docker não está disponível).

Cenários BDD em [`docs/bdd/`](docs/bdd/), um arquivo `.feature` por caso de uso (UC01 a UC16). O Cucumber roda no `bootstrap` os cenários `@implementado` (com mocks) e, numa suíte separada, os `@integracao` (contexto Spring e PostgreSQL via Testcontainers).

## Documentação da API

Swagger UI: `http://localhost:8080/swagger-ui.html` · OpenAPI JSON: `http://localhost:8080/v3/api-docs`

E-mails enviados em dev (orçamento gerado, rejeitado, expirado, veículo pronto e aviso a cada mudança de status da OS) ficam no Mailpit: `http://localhost:8025`.

## Análise de vulnerabilidades

Scan de dependências com Trivy:

```bash
./gradlew :bootstrap:bootJar
trivy rootfs --scanners vuln --severity HIGH,CRITICAL bootstrap/build/libs
```

Roda também no CI (workflow `Security`). Detalhes em [`docs/security/`](docs/security/README.md).

## Autenticação

As APIs administrativas exigem um token **JWT** no cabeçalho `Authorization: Bearer <token>`. Ficam abertas só o login (`/api/auth/**`), a consulta pública da OS e a decisão do orçamento pelo cliente (`/api/public/**`), `/api/ping`, o Swagger e `/actuator/health`.

Usuários de demonstração (semeados na inicialização):

| Usuário | Senha |
|---------|-------|
| `admin` | `admin@123` |
| `mecanico` | `mecanico@123` |

Obter o token e usá-lo:

```bash
# login
curl -s -X POST http://localhost:8080/api/auth/login \
  -H 'Content-Type: application/json' \
  -d '{"nomeUsuario":"admin","senha":"admin@123"}'
# → {"token":"<jwt>","tipo":"Bearer","expiraEmSegundos":3600}

# chamar rota administrativa com o token
curl -H "Authorization: Bearer <jwt>" http://localhost:8080/api/v1/admin/...
```

O segredo de assinatura e a expiração vêm do ambiente (`JWT_SECRET`, `JWT_EXPIRATION_MINUTES`).

## Cadastro de clientes, veículos e serviços

APIs administrativas versionadas (`/api/v1/admin/**`), protegidas por JWT e documentadas no Swagger UI
(botão **Authorize** com o token do login). Especificação em [`specs/cadastro/`](specs/cadastro/).

| Recurso | Rotas |
|---------|-------|
| Clientes | `POST/GET /api/v1/admin/clientes` · `GET/PUT /{id}` · `GET /documento/{cpf-ou-cnpj}` · `POST /{id}/inativar` |
| Veículos | `POST/GET /api/v1/admin/veiculos` (`?clienteId=`) · `GET/PUT /{id}` · `GET /placa/{placa}` · `POST /{id}/inativar` |
| Serviços | `POST/GET /api/v1/admin/servicos` · `GET/PUT /{id}` · `POST /{id}/inativar` |

Regras principais:

- CPF/CNPJ e placa são validados e **únicos** (inclusive entre cadastros inativos); o documento do cliente e a placa do veículo não podem ser alterados.
- O veículo pertence a um cliente **ativo** e o dono pode ser trocado.
- Não há exclusão física: o "excluir" do CRUD é a **inativação** (`POST /{id}/inativar`). Apagar o registro quebraria o histórico das OS que já usaram aquele cliente, veículo ou serviço; o inativo some das buscas com `?ativo=true`. Um cliente só é inativado sem veículos ativos.
- As listagens e buscas aceitam `?ativo=true|false`; nas buscas por chave, `?ativo=true` trata cadastro inativo como não encontrado.
- Erros: `400` dado inválido · `404` não encontrado · `409` duplicidade ou regra de negócio, com corpo `{"erro": "...", "campo": "..."}`.

Exemplo:

```bash
curl -X POST http://localhost:8080/api/v1/admin/clientes \
  -H "Authorization: Bearer <jwt>" -H 'Content-Type: application/json' \
  -d '{"documento":"123.456.789-09","nome":"Maria Silva","email":"maria@email.com"}'
```

## Ordem de Serviço e orçamento

Rotas administrativas em `/api/admin/ordens`, protegidas por JWT. Especificações em `specs/criar-ordem-servico/`, `specs/realizar-diagnostico/`, `specs/gerar-orcamento/`, `specs/aprovar-orcamento/`, `specs/rejeitar-orcamento/`, `specs/revisar-orcamento/`, `specs/expirar-orcamento/`, `specs/iniciar-execucao/`, `specs/finalizar-execucao/`, `specs/entregar-veiculo/` e `specs/tempo-medio-execucao/`.

| Operação | Rota |
|----------|------|
| Criar OS (UC01) | `POST /api/admin/ordens` com cliente, veículo e relato; opcionais `nome` e `email` (cadastram o cliente se o documento for novo), `servicos` (`servicoId` ou `descricao` + `valor`) e `pecas` (`itemEstoqueId` + `quantidade`). Os itens ficam na OS e preenchem o orçamento gerado sem `itens` |
| Listar e detalhar OS | `GET /api/admin/ordens` (sem filtro traz só as OS em andamento, por prioridade `EM_EXECUCAO` > `AGUARDANDO_APROVACAO` > `EM_DIAGNOSTICO` > `RECEBIDA` e, no mesmo status, as mais antigas primeiro; finalizadas e entregues saem da lista, mas continuam no banco e no filtro `?status=` com `RECEBIDA`, `EM_DIAGNOSTICO`, `AGUARDANDO_APROVACAO`, `EM_EXECUCAO`, `FINALIZADA` ou `ENTREGUE`; paginado com `?page=0&size=20`) · `GET /api/admin/ordens/{id}` (orçamento com serviços e peças, execução e histórico de status) |
| Diagnóstico (UC02) | `POST /api/admin/ordens/{id}/diagnostico/iniciar` · `/inspecao` · `/finalizar` |
| Gerar orçamento (UC03) | `POST /api/admin/ordens/{id}/orcamento` |
| Aprovar / rejeitar / revisar (UC05–UC07) | `POST /api/admin/ordens/{id}/orcamento/aprovar` · `/rejeitar` · `/revisar` |
| Cliente vê, aprova ou rejeita pelo link do e-mail (UC05, UC06) | `GET /api/public/orcamentos/{token}` · `POST …/aprovar` · `POST …/rejeitar` |
| Decisão do orçamento vinda de sistema externo (UC16) | `POST /api/webhooks/orcamentos` com o cabeçalho `X-Webhook-Token` e o corpo `{"ordemServicoId": 10, "decisao": "APROVADO" \| "RECUSADO", "motivo": "opcional"}`. O segredo vem de `WEBHOOK_ORCAMENTO_TOKEN`; sem ele configurado, o webhook responde 401. Reenviar a mesma decisão não tem efeito |
| Expirar orçamentos vencidos (UC08) | `POST /api/admin/orcamentos/expirar` |
| Iniciar / finalizar execução (UC09, UC10) | `POST /api/admin/ordens/{id}/execucao/iniciar` · `/finalizar` com `{"todosAplicados": true}` |
| Entregar veículo (UC11) | `POST /api/admin/ordens/{id}/entrega` → comprovante |
| Tempo médio de execução (UC13) | `GET /api/admin/relatorios/tempo-medio-execucao` |

Regras principais:

- O orçamento é montado com os itens informados e o total é calculado; ele vale `ORCAMENTO_VALIDADE_DIAS` dias (padrão 7). Serviço leva `servicoId` e peça leva `itemEstoqueId` + `quantidade`: nome e preço vêm do cadastro/estoque (peça = preço × quantidade). `descricao` e `valor`, quando enviados, prevalecem (`valor` é o da linha); sem id, o item avulso exige `descricao` e `valor`. Id inexistente ou inativo responde 404; item sem preço possível, 400. Vale para gerar e revisar.
- Um job agendado (`ORCAMENTO_EXPIRACAO_CRON`, padrão de hora em hora) expira os orçamentos vencidos sem resposta; a rota `/expirar` dispara a mesma verificação manualmente.
- Ao gerar ou revisar o orçamento, as peças são reservadas no estoque; na revisão, as reservas anteriores da OS são liberadas antes de reservar as do orçamento revisado. Se alguma faltar, as reservas da OS são liberadas e a OS é encerrada.
- Rejeição e expiração encerram a OS e liberam as reservas de peça; a revisão gera um novo orçamento e reinicia o prazo.
- Ao iniciar a execução, as peças reservadas são baixadas do estoque. A finalização exige todos os itens aplicados, muda a OS para `Finalizada` e avisa o cliente que o veículo está pronto.
- A entrega só acontece com a OS `Finalizada` e devolve o comprovante (número, veículo, documento, status e data da entrega).
- O tempo médio de execução considera as OS com início e fim de execução registrados, em minutos.
- Cada transição de status é registrada com data e hora (histórico da OS).

Consulta pública (UC12), sem token:

```bash
curl http://localhost:8080/api/public/ordens/{numero}
curl "http://localhost:8080/api/public/ordens?placa=ABC1D23"
curl "http://localhost:8080/api/public/ordens?documento=12345678909"
```

Decisão do orçamento pelo cliente, sem token JWT: o e-mail do orçamento gerado ou revisado traz um link com um
token próprio daquele orçamento. A revisão gera um token novo e invalida o anterior; depois da decisão ou da expiração,
o token deixa de aceitar aprovação ou rejeição (`409`). Token desconhecido responde `404`. O link usa o endereço pelo qual a API foi chamada ao gerar o
orçamento. O e-mail vai para o cliente cadastrado com o documento da OS; se a OS não tiver cliente no cadastro, vai para
`NOTIFICACAO_EMAIL_DESTINATARIO`.

```bash
curl http://localhost:8080/api/public/orcamentos/{token}                     # itens, total e validade
curl -X POST http://localhost:8080/api/public/orcamentos/{token}/aprovar
curl -X POST http://localhost:8080/api/public/orcamentos/{token}/rejeitar \
  -H 'Content-Type: application/json' -d '{"motivo":"Muito caro"}'
```

## Estoque — peças e insumos

Itens de estoque (peça ou insumo) em `/api/v1/admin/estoque/itens`, protegidos por JWT e documentados no
Swagger UI. Especificação em [`specs/estoque/`](specs/estoque/).

| Operação | Rota |
|----------|------|
| Cadastrar / listar | `POST` · `GET /api/v1/admin/estoque/itens` (`?ativo=true\|false`) |
| Detalhar / alterar | `GET` · `PUT /api/v1/admin/estoque/itens/{id}` |
| Entrada de estoque | `POST /api/v1/admin/estoque/itens/{id}/entradas` com `{"quantidade": 10}` |
| Inativar | `POST /api/v1/admin/estoque/itens/{id}/inativar` |

Regras principais:

- Cada item tem nome **único** (sem diferenciar maiúsculas), descrição opcional, tipo (`PECA` ou `INSUMO`), preço e saldo inicial opcional.
- As respostas trazem `saldo` (quantidade física), `reservado` (separado para OS) e `disponivel` (saldo menos reservado).
- O saldo só aumenta por **entrada** (quantidade inteira maior que zero); alterar o item não mexe no saldo.
- Não há exclusão física: itens são **inativados**, pelo mesmo motivo do cadastro (histórico das OS e reservas); item inativo não é alterado nem recebe entrada, e a busca por id aceita `?ativo=true` para tratá-lo como não encontrado.
- A concorrência é resolvida com lock de linha no item e `CHECK`s no banco (saldo ≥ 0 e reservado ≤ saldo).
- Erros: `400` dado inválido · `404` não encontrado · `409` nome duplicado ou item inativo, com corpo `{"erro": "...", "campo": "..."}`.

Exemplo:

```bash
curl -X POST http://localhost:8080/api/v1/admin/estoque/itens \
  -H "Authorization: Bearer <jwt>" -H 'Content-Type: application/json' \
  -d '{"nome":"Pastilha de freio","tipo":"PECA","preco":200.00,"saldoInicial":10}'
```

### Estoque — reservas e baixa

Reserva de peças para uma OS, liberação e baixa, em `/api/v1/admin/estoque/ordens/{osId}`. O `osId` é o
da OS (outro módulo); o estoque não valida a existência da OS.

| Operação | Rota |
|----------|------|
| Reservar | `POST …/reservas` com `{"itemId": 1, "quantidade": 2}` → `201` ou `409` se não há disponível |
| Consultar reservas da OS | `GET …/reservas` (ativas, liberadas e consumidas) |
| Liberar | `POST …/reservas/liberar` (todas da OS) ou `?itemId=` (só a do item) → `204` |
| Baixar (início da execução) | `POST …/baixa` → `200` com as reservas consumidas |

Regras principais:

- **Reservar** separa a quantidade para a OS: sobe o `reservado` e cai o `disponivel`, sem mexer no `saldo`. Sem disponível suficiente nada é reservado (nem parcial) e a resposta é `409`.
- Uma unidade reservada para uma OS **não é prometida a outra**, mesmo com requisições simultâneas pela última unidade (lock de linha no item e `CHECK`s no banco).
- Uma OS tem no máximo **uma reserva ativa por item**; depois de liberada, pode reservar de novo.
- **Liberar** devolve ao disponível. **Baixar** diminui o `saldo` e consome as reservas ativas da OS, **tudo ou nada**. As duas operações são idempotentes.
- Item inativo não é reservado e item com reserva ativa não pode ser inativado.
- Os fatos `PecaReservada`, `PecaIndisponivel`, `ReservaLiberada` e `PecasBaixadas` são publicados como eventos de domínio.

Exemplo:

```bash
curl -X POST http://localhost:8080/api/v1/admin/estoque/ordens/7/reservas \
  -H "Authorization: Bearer <jwt>" -H 'Content-Type: application/json' \
  -d '{"itemId":1,"quantidade":2}'
```

## Estrutura do projeto

```
.
├── bootstrap/      # Aplicação Spring Boot (deployable único)
├── shared-kernel/  # VOs e base de domínio compartilhados
├── modules/        # Bounded contexts: autenticacao, cadastro, estoque, ordemservico
├── buildSrc/       # convenção de build (gate Jacoco)
├── specs/          # Spec-Driven Development: spec/plan/tasks por feature
├── docs/           # arquitetura.md, apresentacao/ (roteiro, slides e demo do vídeo), bdd/, c4/, ddd/, evidencias/ (validação na AWS), security/ e enunciados/ (enunciado de cada fase)
├── docker/         # Dockerfile e docker-compose
├── infra/          # Terraform: VPC, EKS e RDS na AWS
├── k8s/            # Kustomize: base, overlays dev/prod/aws, Applications do Argo CD, metrics-server, carga (k6) e scripts de deploy
├── .github/        # workflows de CI, CI/CD e segurança
└── README.md
```

## Documentação DDD

Board do Event Storming no Miro: [Tech01](https://miro.com/app/board/uXjVHq1XvOs=/?share_link_id=344863119386) (público, sem login). Exportado e alinhado ao código em [`docs/ddd/`](docs/ddd/):

- [`event-storming.pdf`](docs/ddd/event-storming.pdf) ([fonte](docs/ddd/fontes/event-storming.md)): criação e acompanhamento da OS, gestão de peças e insumos, com eventos, comandos, políticas, atores, read models, agregados e hotspots
- [`diagramas.pdf`](docs/ddd/diagramas.pdf) ([fonte](docs/ddd/fontes/diagramas.md)): mapa de contexto, bounded contexts, agregados/entidades/VOs, ciclo de vida da OS, sequência do orçamento e C4
- [`linguagem-ubiqua.md`](docs/ddd/linguagem-ubiqua.md): linguagem ubíqua, glossário e relação entre documentação e código
- [`fontes/`](docs/ddd/fontes/): fontes editáveis dos PDFs e o [mapa de contexto](docs/ddd/fontes/mapa-de-contexto.jpg) original

Os PDFs são gerados das fontes `.md` com `python3 docs/ddd/fontes/gerar-pdfs.py` (Google Chrome).

## Vídeo da entrega (Fase 1)

https://www.youtube.com/watch?v=l6qo31qtMqE
