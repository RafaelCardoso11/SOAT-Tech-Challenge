# Infraestrutura (Terraform) — AWS Academy

Provisiona o cluster **Amazon EKS** e o banco **Amazon RDS PostgreSQL** da Oficina na conta do **AWS Academy Learner Lab**.

> Decisões em aberto: #125 (conta/região/state), #126 (banco), #127 (rede/custo), #128 (imagem/CI), #129 (e-mail/probes). Os valores abaixo seguem as propostas dessas issues.

## Recursos criados

| Arquivo | Recurso | Detalhe |
|---|---|---|
| `network.tf` | VPC `10.0.0.0/16` | 2 AZs, DNS habilitado |
| | 2 subnets públicas | nós do EKS e Load Balancers (`kubernetes.io/role/elb`) |
| | 2 subnets privadas | RDS, sem rota para a internet |
| | Internet Gateway + rota pública | sem NAT Gateway, para economizar crédito |
| `eks.tf` | Cluster EKS `oficina` | papel `LabRole`; acesso por API, com o criador como admin |
| | Node group gerenciado | `t3.medium`, 2 nós (mín. 1, máx. 3) |
| | Add-on `metrics-server` | métricas de CPU/memória para o HPA |
| `rds.tf` | RDS PostgreSQL 16 | `db.t3.micro`, 20 GB gp3, single-AZ, sem acesso público |
| | Security group do banco | libera 5432 só a partir do security group do cluster |
| | Senha do banco | gerada pelo Terraform (`random_password`), output sensível |

## Custo aproximado (us-east-1)

~US$ 0,22/h com tudo ligado (EKS US$ 0,10 + 2× t3.medium US$ 0,083 + RDS US$ 0,018 + IPv4 públicos), sem contar Load Balancer. O control plane do EKS cobra mesmo com a sessão do lab parada: **rode `terraform destroy` ao final de cada sessão de trabalho**.

## Pré-requisitos

- Terraform ≥ 1.10, AWS CLI v2 e kubectl.
- Sessão do Learner Lab iniciada (**Start Lab**). Em **AWS Details → AWS CLI**, copie as credenciais temporárias para `~/.aws/credentials` (perfil `default`). Elas expiram junto com a sessão.

## Como aplicar

```bash
cd infra
cp terraform.tfvars.example terraform.tfvars   # opcional, para mudar tamanhos
terraform init
terraform plan
terraform apply                                # ~15–20 min
```

Conectar o kubectl ao cluster:

```bash
$(terraform output -raw kubeconfig_command)
kubectl get nodes
```

Gerar o Secret com as credenciais do banco para a aplicação (o nome do Secret e o namespace dependem dos manifestos em `/k8s`):

```bash
kubectl create secret generic oficina-db \
  --from-literal=SPRING_DATASOURCE_URL="$(terraform output -raw db_jdbc_url)" \
  --from-literal=SPRING_DATASOURCE_USERNAME="$(terraform output -raw db_username)" \
  --from-literal=SPRING_DATASOURCE_PASSWORD="$(terraform output -raw db_password)"
```

## Como destruir

```bash
terraform destroy
```

Antes, apague os Services do tipo `LoadBalancer` (`kubectl delete svc ...`): o Load Balancer criado pelo Kubernetes não é do Terraform e pode impedir a remoção da VPC.

## State

O state fica **local** (`infra/terraform.tfstate`, fora do Git): só quem aplicou consegue destruir. A migração para S3 está em discussão em #125.
