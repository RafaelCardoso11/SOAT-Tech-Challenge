#!/usr/bin/env bash
set -euo pipefail

REGION=us-east-1
INFRA="$(cd "$(dirname "$0")" && pwd)"

# O AWS CLI no Windows termina a linha com \r, que quebraria o nome do bucket.
CONTA="$(aws sts get-caller-identity --region "$REGION" --query Account --output text | tr -d '\r')"
BUCKET="${TF_STATE_BUCKET:-oficina-tfstate-${CONTA}}"

if ! aws s3api head-bucket --bucket "$BUCKET" --expected-bucket-owner "$CONTA" --region "$REGION" >/dev/null 2>&1; then
  aws s3api create-bucket --bucket "$BUCKET" --region "$REGION" >/dev/null
  aws s3api wait bucket-exists --bucket "$BUCKET" --region "$REGION"
fi
aws s3api put-bucket-versioning --bucket "$BUCKET" --region "$REGION" \
  --versioning-configuration Status=Enabled

terraform -chdir="$INFRA" init -input=false -reconfigure -backend-config="bucket=${BUCKET}"
