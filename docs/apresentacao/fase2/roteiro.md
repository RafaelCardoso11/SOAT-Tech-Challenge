# Roteiro do vídeo — Fase 2 (até 15 min)

| Tempo | Bloco | O que mostrar |
|---|---|---|
| 0:00–1:00 | Abertura | Objetivo da fase: escalabilidade, automação de infraestrutura e deploy, qualidade do código |
| 1:00–3:00 | Arquitetura | Desenho do README: componentes (monolito modular hexagonal), infraestrutura (kind, Postgres, HPA, metrics-server) e fluxo de deploy (GitHub Actions → GHCR → cluster) |
| 3:00–5:30 | CI/CD | Aba Actions, workflow **CI/CD** da `main`: build e testes (Jacoco ≥ 80%), imagem no GHCR, cluster kind no runner, banco, aplicação, smoke test e `kubectl get pods,svc,hpa` no log |
| 5:30–7:00 | Deploy local | `./k8s/deploy.sh`; `kubectl -n oficina-dev get pods,svc,hpa`; overlays `dev`/`prod` e Applications do Argo CD em `k8s/argocd/` |
| 7:00–11:00 | APIs | Swagger em `localhost:8080/swagger-ui.html`: login; abertura de OS com cliente, serviços e peças; consulta de status; listagem por prioridade sem finalizadas/entregues; webhook de aprovação com `X-Webhook-Token`; e-mails de mudança de status no Mailpit (`localhost:8025`) |
| 11:00–14:00 | Escala automática | `./k8s/carga/demonstrar-hpa.sh`: o k6 gera carga, o HPA sobe as réplicas (`get hpa -w`), `kubectl top pods`; ao fim da carga as réplicas voltam |
| 14:00–15:00 | Encerramento | Recapitular entregáveis: `/k8s`, `/infra`, pipeline, README e links |

## Preparação

```bash
kind delete cluster --name oficina || true
./k8s/deploy.sh
kubectl -n oficina-dev get pods -w   # esperar 1/1 Running
```

Dados de exemplo para a parte das APIs: `docs/apresentacao/fase2/demo.http`.
