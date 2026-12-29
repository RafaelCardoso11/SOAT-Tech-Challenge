#!/usr/bin/env bash
set -euo pipefail

NAMESPACE=oficina-aws
TAG="${1:-latest}"
ROOT="$(cd "$(dirname "$0")/.." && pwd)"

saida() { terraform -chdir="$ROOT/infra" output -raw "$1"; }

REGION="$(saida region)"
CLUSTER="$(saida cluster_name)"
DB_ADDRESS="$(saida db_address)"
DB_USERNAME="$(saida db_username)"
DB_PASSWORD="$(saida db_password)"

aws eks update-kubeconfig --region "$REGION" --name "$CLUSTER" --alias "$CLUSTER-aws"
# Contexto explícito para nunca aplicar por engano no kind local.
k() { kubectl --context "$CLUSTER-aws" "$@"; }

k apply -f "$ROOT/k8s/overlays/aws/namespace.yaml"

if [ -z "$(k -n "$NAMESPACE" get secret oficina-secrets --ignore-not-found -o name)" ]; then
  k apply -f - <<YAML
apiVersion: v1
kind: Secret
metadata:
  name: oficina-secrets
  namespace: $NAMESPACE
type: Opaque
stringData:
  JWT_SECRET: "${JWT_SECRET:-$(openssl rand -hex 32)}"
  WEBHOOK_ORCAMENTO_TOKEN: "${WEBHOOK_ORCAMENTO_TOKEN:-$(openssl rand -hex 16)}"
YAML
fi
# As credenciais do banco são sempre regravadas: elas mudam se o RDS for recriado.
k -n "$NAMESPACE" patch secret oficina-secrets --type merge -p \
  "{\"stringData\":{\"SPRING_DATASOURCE_USERNAME\":\"$DB_USERNAME\",\"SPRING_DATASOURCE_PASSWORD\":\"$DB_PASSWORD\"}}"
DB_CHECKSUM="sha256-$(printf '%s' "$DB_USERNAME:$DB_PASSWORD" | sha256sum | cut -c1-16)"

kubectl kustomize "$ROOT/k8s/overlays/aws" \
  | sed -e "s#rds-endpoint\.invalid#${DB_ADDRESS}#" \
        -e "s#checksum-definido-no-deploy#${DB_CHECKSUM}#" \
        -e "s#\(image: ghcr.io/rafaelcardoso11/soat-tech-challenge\):.*#\1:${TAG}#" \
  | k apply -f -

k -n "$NAMESPACE" rollout status deployment/mailpit --timeout=120s
k -n "$NAMESPACE" rollout status deployment/oficina --timeout=300s
k -n "$NAMESPACE" get pods,svc,hpa
