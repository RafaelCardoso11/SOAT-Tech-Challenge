#!/usr/bin/env bash
set -euo pipefail

NAMESPACE="${NAMESPACE:-oficina-dev}"
ROOT="$(cd "$(dirname "$0")/../.." && pwd)"

kubectl -n "$NAMESPACE" delete job carga-k6 --ignore-not-found
kubectl kustomize "$ROOT/k8s/carga" | sed "s/namespace: oficina-dev/namespace: ${NAMESPACE}/" | kubectl apply -f -

kubectl -n "$NAMESPACE" get hpa oficina -w &
OBSERVADOR=$!
trap 'kill $OBSERVADOR 2>/dev/null || true' EXIT

kubectl -n "$NAMESPACE" wait --for=condition=complete job/carga-k6 --timeout=10m || true
kubectl -n "$NAMESPACE" logs job/carga-k6 --tail=40
kubectl -n "$NAMESPACE" get pods -l app.kubernetes.io/name=oficina
