# Validação na AWS (EKS + RDS)

Teste de ponta a ponta feito em **2026-12-13**, em uma conta do AWS Academy Learner Lab (`us-east-1`), com o Terraform de
[`infra/`](../../infra/README.md) e o overlay [`k8s/overlays/aws`](../../k8s/README.md#deploy-na-aws-eks--rds). O ambiente foi destruído ao final, para não consumir o
crédito do lab. O registro original está no [PR #159](https://github.com/RafaelCardoso11/SOAT-Tech-Challenge/pull/159).

Ferramentas: Terraform 1.17.2, AWS CLI 2.43.7 e kubectl 1.37.4, em uma máquina Windows com Git Bash.

## Provisionamento

```bash
./infra/init.sh
terraform -chdir=infra plan -out=<arquivo>
terraform -chdir=infra apply <arquivo>
```

| Etapa | Resultado |
|---|---|
| `plan` | 17 recursos a criar, 0 a alterar, 0 a destruir |
| `apply` | 17 recursos criados em 11min31s |
| RDS | 5min20s, PostgreSQL 16.13, sem acesso público |
| Cluster EKS | 8min21s, Kubernetes 1.37 |
| Node group | 2min, 2 nós `t3.medium` `Ready` |
| `plan` repetido após os testes | `No changes` |

## Deploy e APIs

Deploy com `./k8s/deploy-aws.sh`, imagem publicada no GHCR pela pipeline e acesso por `kubectl port-forward`.

| Teste | Resultado |
|---|---|
| Rollout | 2 pods `Ready` em cerca de 1 min |
| Migrations | Banco novo no RDS, com os 2 pods subindo juntos: schema na versão 16, sem erro |
| `GET /actuator/health` | 200, banco e e-mail `UP` |
| `GET /api/admin/ordens` sem token | 401 |
| Login e `POST /api/admin/ordens` | Token emitido e OS criada (201) |
| `GET /api/public/ordens/{id}` | 200, com o documento mascarado |
| Mesma consulta depois de `kubectl rollout restart` | 200, dado preservado no RDS |

## Escala automática (HPA)

Carga do k6 de [`k8s/carga`](../../k8s/carga/README.md): até 60 usuários virtuais por 5 min.

| Momento | CPU (meta de 70%) | Réplicas |
|---|---|---|
| Antes da carga | 14% | 2 |
| Cerca de 45 s | 374% | 4 |
| Cerca de 1 min | 332% | 6, o máximo do overlay (todas prontas cerca de 1 min depois) |
| Cerca de 8 min após a carga | – | 2 |

- 54.505 requisições (181/s), sem nenhuma falha.
- Latência média de 197 ms e p95 de 636 ms.
- No pico, a CPU ficou acima da meta mesmo com 6 réplicas: para uma carga maior, seria preciso elevar o máximo do HPA e o número de nós.

## Destruição

`kubectl delete namespace oficina-aws` e `terraform destroy` removeram os 17 recursos em cerca de 10 min. Uma varredura com a
AWS CLI nas duas regiões do lab não encontrou cluster, banco, volume, load balancer ou VPC do projeto.

## O que não foi testado

- URL pública por Load Balancer: o usuário de demonstração tem a senha no README, então a API não foi exposta à internet.
- Escala dos nós: o node group ficou com 2 nós, sem autoscaler de nós.
- Execução do deploy na AWS pelo GitHub Actions, porque as credenciais do lab expiram a cada sessão.
