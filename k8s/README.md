# Manifestos Kubernetes

Tudo no namespace `oficina`, aplicado com Kustomize (`kubectl apply -k`).

| Pasta / arquivo | Recursos |
|---|---|
| `kind-config.yaml` | Cluster kind `oficina` (1 control-plane + 2 workers). Expõe a API em `localhost:8080` e o Mailpit em `localhost:8025` |
| `metrics-server/` | metrics-server v0.8.0 (fonte de CPU/memória do HPA), com `--kubelet-insecure-tls` para o kind |
| `namespace.yaml` | Namespace `oficina` |
| `database/` | PostgreSQL 16: `StatefulSet` com volume de 1 Gi, `Service` headless `postgres` e `Secret` `postgres-credentials` |
| `app/configmap.yaml` | `ConfigMap` `oficina-config`: URL do banco, SMTP, validade do orçamento, flags de JVM |
| `app/secret.yaml` | `Secret` `oficina-secrets`: usuário e senha do banco, segredo do JWT |
| `app/deployment.yaml` | `Deployment` `oficina`: probes de startup, liveness e readiness do Actuator; requests 250m/768Mi, limits 1 CPU/1 Gi |
| `app/service.yaml` | `Service` `oficina` (NodePort 30080 → porta 8080 do host) |
| `app/hpa.yaml` | `HorizontalPodAutoscaler`: 2 a 6 pods, alvo de 70% de CPU e 85% de memória |
| `app/mailpit.yaml` | Mailpit (SMTP de desenvolvimento) para ver os e-mails enviados |

Os `Secret` versionados têm só valores de desenvolvimento. Em outro ambiente, recrie-os antes do deploy:

```bash
kubectl -n oficina create secret generic oficina-secrets \
  --from-literal=SPRING_DATASOURCE_USERNAME=oficina \
  --from-literal=SPRING_DATASOURCE_PASSWORD='<senha>' \
  --from-literal=JWT_SECRET='<segredo-longo>' \
  --dry-run=client -o yaml | kubectl apply -f -
```

## Deploy local

Pré-requisitos: Docker, [kind](https://kind.sigs.k8s.io/) e kubectl.

```bash
./k8s/deploy.sh          # cria o cluster (se preciso), builda a imagem e aplica banco + aplicação
kubectl -n oficina get pods,hpa
kind delete cluster --name oficina   # remove tudo
```

Passo a passo, sem o script:

```bash
kind create cluster --config k8s/kind-config.yaml
kubectl apply -k k8s/metrics-server
docker build -t oficina:local -f docker/Dockerfile .
kind load docker-image oficina:local --name oficina
kubectl apply -k k8s
kubectl -n oficina rollout status deployment/oficina
```
