#!/usr/bin/env bash
set -euo pipefail

AMBIENTE="${AMBIENTE:-dev}"
NAMESPACE="oficina-${AMBIENTE}"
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

kubectl kustomize "$ROOT/k8s/overlays/${AMBIENTE}" \
  | sed -E "s#image: (oficina|ghcr.io/rafaelcardoso11/soat-tech-challenge):.*#image: ${IMAGE}#" \
  | kubectl apply -f -
kubectl -n "$NAMESPACE" rollout status statefulset/postgres --timeout=180s
kubectl -n "$NAMESPACE" rollout status deployment/mailpit --timeout=120s
kubectl -n "$NAMESPACE" rollout status deployment/oficina --timeout=300s

kubectl -n kube-system rollout status deployment/metrics-server --timeout=120s
kubectl -n "$NAMESPACE" get pods,svc,hpa
