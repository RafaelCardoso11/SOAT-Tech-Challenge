# Manifestos Kubernetes

Kustomize com uma base comum e um overlay por ambiente, no formato que o Argo CD sincroniza.

```
k8s/
├── base/                 recursos comuns, sem namespace nem segredos
│   ├── app/              ConfigMap, Deployment, Service, HPA, Mailpit
│   └── database/         PostgreSQL 16 (StatefulSet + Service headless)
├── overlays/
│   ├── dev/              namespace oficina-dev, Secrets de desenvolvimento, HPA 1–4, NodePort 30080 (API) e 30025 (Mailpit)
│   ├── prod/             namespace oficina-prod, imagem do GHCR, HPA 3–10, mais CPU/memória, volume de 10 Gi, NodePort 30081
│   └── aws/              namespace oficina-aws, imagem do GHCR, HPA 2–6, banco no RDS em vez do StatefulSet
├── argocd/               Application do Argo CD por ambiente (dev com sync automático, prod manual)
├── metrics-server/       fonte de CPU/memória do HPA (com --kubelet-insecure-tls para o kind)
├── kind-config.yaml      cluster local: 1 control-plane + 2 workers
├── deploy.sh             sobe o cluster kind e aplica um overlay
└── deploy-aws.sh         aplica o overlay aws no EKS criado pelo Terraform
```

| Recurso | Base | dev | prod |
|---|---|---|---|
| Namespace | — | `oficina-dev` | `oficina-prod` |
| Imagem | `oficina:local` | `oficina:local` (carregada no kind) | `ghcr.io/rafaelcardoso11/soat-tech-challenge:latest` |
| HPA (CPU 70%, memória 85%) | 2–6 pods | 1–4 pods | 3–10 pods |
| Requests / limits | 250m/768Mi · 1 CPU/1Gi | base | 500m/768Mi · 2 CPU/1,5Gi |
| Secrets | — | versionados com valores de dev | criados fora do Git (ver abaixo) |
| Acesso no kind | — | `localhost:8080` e Mailpit `localhost:8025` | `localhost:8081` |

## Deploy local (kind)

```bash
./k8s/deploy.sh                    # overlay dev
AMBIENTE=prod ./k8s/deploy.sh      # overlay prod
kubectl -n oficina-dev get pods,svc,hpa
kind delete cluster --name oficina
```

Para prod, crie os Secrets antes do primeiro deploy:

```bash
kubectl create namespace oficina-prod
kubectl -n oficina-prod create secret generic postgres-credentials \
  --from-literal=POSTGRES_DB=oficina --from-literal=POSTGRES_USER=oficina --from-literal=POSTGRES_PASSWORD='<senha>'
kubectl -n oficina-prod create secret generic oficina-secrets \
  --from-literal=SPRING_DATASOURCE_USERNAME=oficina --from-literal=SPRING_DATASOURCE_PASSWORD='<senha>' \
  --from-literal=JWT_SECRET='<segredo-longo>' --from-literal=WEBHOOK_ORCAMENTO_TOKEN='<token>'
```

## Deploy na AWS (EKS + RDS)

Com a infraestrutura criada por [`infra/`](../infra/README.md):

```bash
./k8s/deploy-aws.sh                # imagem :latest
./k8s/deploy-aws.sh <sha>          # versão específica publicada pelo CI/CD
```

O overlay `aws` não deve ser aplicado direto: o endereço do RDS e os Secrets vêm do Terraform, pelo script. O `metrics-server` também vem do Terraform (add-on do EKS), então `k8s/metrics-server` é só para o kind.

## Argo CD

```bash
kubectl create namespace argocd
kubectl apply -n argocd -f https://raw.githubusercontent.com/argoproj/argo-cd/stable/manifests/install.yaml
kubectl apply -f k8s/argocd/
```

`oficina-dev` sincroniza sozinho a cada push na `main`; `oficina-prod` é promovido com sync manual (`argocd app sync oficina-prod`) depois de atualizar a tag da imagem em `overlays/prod/kustomization.yaml`.
