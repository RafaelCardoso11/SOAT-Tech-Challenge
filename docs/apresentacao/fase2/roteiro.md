# Roteiro do vídeo — Fase 2 (até 15 min)

| Tempo | Bloco | O que mostrar |
|---|---|---|
| 0:00–1:00 | Abertura | Objetivo da fase: escalabilidade, automação de infraestrutura e deploy, qualidade do código |
| 1:00–3:00 | Arquitetura | Desenho do README: componentes (monolito modular hexagonal), infraestrutura (kind para desenvolvimento e CI; EKS + RDS na AWS) e fluxo de deploy (GitHub Actions → GHCR → cluster) |
| 3:00–5:00 | CI/CD | Aba Actions, workflow **CI/CD** da `main`: build e testes (Jacoco ≥ 80%), imagem no GHCR, cluster kind no runner, banco, aplicação, smoke test e `kubectl get pods,svc,hpa` no log |
| 5:00–7:00 | Terraform e AWS | `infra/`: VPC, EKS e RDS; `terraform -chdir=infra plan` sem mudanças pendentes; cluster e banco no console da AWS; `./k8s/deploy-aws.sh` e os pods em `oficina-aws` |
| 7:00–8:00 | Deploy local | `./k8s/deploy.sh`; `kubectl -n oficina-dev get pods,svc,hpa`; overlays `dev`, `prod` e `aws` e Applications do Argo CD em `k8s/argocd/` |
| 8:00–11:30 | APIs | Swagger em `localhost:8080/swagger-ui.html`: login; abertura de OS com cliente, serviços e peças; consulta de status; listagem por prioridade sem finalizadas/entregues; webhook de aprovação com `X-Webhook-Token`; e-mails de mudança de status no Mailpit (`localhost:8025`) |
| 11:30–14:00 | Escala automática | `./k8s/carga/demonstrar-hpa.sh`: o k6 gera carga, o HPA sobe as réplicas (`get hpa -w`), `kubectl top pods`; o HPA vai de 1 a 4 pods em cerca de 1 min. A redução começa uns 2 min depois da carga: cortar a espera na edição |
| 14:00–15:00 | Encerramento | Recapitular entregáveis: `/k8s`, `/infra`, pipeline, README e links |

## Preparação

```bash
kind delete cluster --name oficina || true
./k8s/deploy.sh
kubectl -n oficina-dev get pods -w   # esperar 1/1 Running
```

Para o bloco da AWS, com a sessão do Learner Lab iniciada e antes de gravar (o `apply` leva cerca de 12 min):

```bash
./infra/init.sh
terraform -chdir=infra apply
./k8s/deploy-aws.sh
```

O `deploy-aws.sh` troca o contexto do `kubectl`. Antes dos blocos no kind, rode `kubectl config use-context kind-oficina`.
Ao terminar a gravação, destrua o ambiente como descrito em [`infra/README.md`](../../../infra/README.md), porque o EKS
continua cobrando.

Dados de exemplo para a parte das APIs: `docs/apresentacao/fase2/demo.http`.

Se o lab não estiver disponível na gravação, os resultados do teste já feito no EKS (tempos, APIs e HPA de 2 a 6 pods) estão em
[`docs/evidencias/validacao-aws.md`](../../evidencias/validacao-aws.md).
