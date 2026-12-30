# Infraestrutura (Terraform) — AWS Academy

Provisiona o cluster **Amazon EKS** e o banco **Amazon RDS PostgreSQL** da Oficina na conta do **AWS Academy Learner Lab**.

> Aplicado e validado em uma conta do Learner Lab em 2026-12-13 ([registro do teste](../docs/evidencias/validacao-aws.md)). Decisões para o time: #125 (conta/região/state), #126 (banco), #127 (rede/custo) e #128 (CI/CD). Os valores abaixo seguem as propostas dessas issues.

## Recursos criados

| Arquivo | Recurso | Detalhe |
|---|---|---|
| `network.tf` | VPC `10.0.0.0/16` | 2 AZs, DNS habilitado |
| | 2 subnets públicas | nós do EKS e Load Balancers (`kubernetes.io/role/elb`) |
| | 2 subnets privadas | RDS, sem rota para a internet |
| | Internet Gateway + rota pública | sem NAT Gateway, para economizar crédito |
| `eks.tf` | Cluster EKS `oficina` | papel `LabEksClusterRole` do lab, localizado pelo nome; acesso por API, com o criador como admin |
| | Node group gerenciado | `t3.medium`, 2 nós (mín. 1, máx. 3) |
| | Add-on `metrics-server` | métricas de CPU/memória para o HPA |
| `rds.tf` | RDS PostgreSQL 16 | `db.t3.micro`, 20 GB gp2 (único tipo SSD aceito pelo lab no RDS), single-AZ, sem acesso público |
| | Security group do banco | libera 5432 só a partir do security group do cluster |
| | Senha do banco | gerada pelo Terraform (`random_password`), output sensível |

## Custo aproximado (us-east-1)

~US$ 0,22/h com tudo ligado (EKS US$ 0,10 + 2× t3.medium US$ 0,083 + RDS US$ 0,018 + IPv4 públicos), sem contar Load Balancer. O control plane do EKS cobra mesmo com a sessão do lab parada: **rode `terraform destroy` ao final de cada sessão de trabalho**.

## Pré-requisitos

- Terraform ≥ 1.10, AWS CLI v2, um `kubectl` de versão próxima à do cluster e `bash` (no Windows, Git Bash).
- Sessão do Learner Lab iniciada (**Start Lab**). Em **AWS Details → AWS CLI**, copie as credenciais temporárias para `~/.aws/credentials` (perfil `default`). Elas expiram junto com a sessão e nunca vão para o Git.

## Limites do Learner Lab

Conforme o Readme do lab (versão de 2025-06-24):

- **Instâncias:** EC2 e EKS de nano a large; RDS de nano a medium. No máximo 9 instâncias EC2 ligadas por região: com 20 ou mais, a conta é desativada e tudo é apagado.
- **Orçamento:** ao estourar, a conta é desativada e tudo é perdido. O saldo mostrado no lab atrasa de 8 a 12 horas.
- **Fim da sessão:** as instâncias EC2 param e religam sozinhas na sessão seguinte. O RDS pode continuar ligado, e o EKS continua cobrando.

## Como aplicar

```bash
aws sts get-caller-identity                              # confirma as credenciais
cp infra/terraform.tfvars.example infra/terraform.tfvars # opcional
./infra/init.sh                                          # cria o bucket do state, se faltar, e roda o init
terraform -chdir=infra plan
terraform -chdir=infra apply                             # ~12 min
./k8s/deploy-aws.sh                                      # ou ./k8s/deploy-aws.sh <sha do commit>
```

O [`deploy-aws.sh`](../k8s/deploy-aws.sh) liga o Terraform aos manifestos: lê os outputs, configura o `kubectl`, cria o Secret `oficina-secrets` e aplica o overlay `k8s/overlays/aws`, em que o Service `postgres` aponta para o RDS.

## Como acessar

```bash
kubectl --context oficina-aws -n oficina-aws port-forward svc/oficina 8080:80
```

Para uma URL pública na demo (Load Balancer, ~US$ 0,025/h):

```bash
kubectl --context oficina-aws -n oficina-aws patch svc oficina -p '{"spec":{"type":"LoadBalancer"}}'
kubectl --context oficina-aws -n oficina-aws get svc oficina -w
```

A URL é HTTP e fica aberta à internet com o usuário de demonstração: use só durante a demo.

## Como destruir

```bash
kubectl --context oficina-aws delete namespace oficina-aws
terraform -chdir=infra destroy
```

A ordem importa: o Load Balancer criado pelo Kubernetes não é do Terraform e impede a remoção da VPC. Os dados do RDS são apagados, sem snapshot.

## State

O state fica em um bucket S3 da própria conta, `oficina-tfstate-<id da conta>`, com versionamento, criptografia e trava contra execuções simultâneas. O `init.sh` descobre a conta pelas credenciais em uso, então nada dela vai para o Git; para outro nome, defina `TF_STATE_BUCKET`.

- O state contém a senha do banco: não deixe o bucket público.
- O `terraform destroy` **não** apaga o bucket, que custa centavos e guarda a memória entre as sessões do lab.
- O **Reset** do Learner Lab apaga os recursos da conta, inclusive o bucket.
- Ao trocar de conta AWS, rode o `init.sh` de novo: cada conta tem o próprio state.

A conta é provisoriamente a de um integrante (#125).

## Uso em pipeline

Os comandos são os mesmos, sem interação, com `AWS_ACCESS_KEY_ID`, `AWS_SECRET_ACCESS_KEY` e `AWS_SESSION_TOKEN` no ambiente:

```bash
./infra/init.sh
terraform -chdir=infra apply -input=false -auto-approve
./k8s/deploy-aws.sh <sha do commit>
```

No GitHub Actions, use `hashicorp/setup-terraform` com `terraform_wrapper: false`, porque o wrapper altera a saída lida pelo `deploy-aws.sh`. As credenciais do lab expiram a cada sessão (#128).
