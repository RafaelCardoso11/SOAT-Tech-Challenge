#!/usr/bin/env bash
set -euo pipefail

CLUSTER=oficina
TAG="${1:-local}"
IMAGE="oficina:${TAG}"
ROOT="$(cd "$(dirname "$0")/.." && pwd)"

if ! kind get clusters | grep -qx "$CLUSTER"; then
  kind create cluster --config "$ROOT/k8s/kind-config.yaml" --wait 120s
fi
kubectl config use-context "kind-${CLUSTER}"

kubectl apply -k "$ROOT/k8s/metrics-server"

if [ "${SKIP_BUILD:-0}" != "1" ]; then
  docker build -t "$IMAGE" -f "$ROOT/docker/Dockerfile" "$ROOT"
fi
kind load docker-image "$IMAGE" --name "$CLUSTER"

kubectl apply -f "$ROOT/k8s/namespace.yaml"
kubectl apply -k "$ROOT/k8s/database"
kubectl -n oficina rollout status statefulset/postgres --timeout=180s

kubectl kustomize "$ROOT/k8s/app" | sed "s|image: oficina:local|image: ${IMAGE}|" | kubectl apply -f -
kubectl -n oficina rollout status deployment/mailpit --timeout=120s
kubectl -n oficina rollout status deployment/oficina --timeout=300s

kubectl -n kube-system rollout status deployment/metrics-server --timeout=120s
kubectl -n oficina get pods,svc,hpa
echo "API: http://localhost:8080/swagger-ui.html · Mailpit: http://localhost:8025"
