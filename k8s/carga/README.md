# Teste de carga e escala automática

Job do [k6](https://k6.io) que roda dentro do cluster contra o Service `oficina`: abre OS, lista e consulta o status.
A carga sobe a 30 usuários virtuais em 1 min, a 60 em 3 min e cai a zero em 1 min. Com o alvo de 70% de CPU
do HPA, os pods da aplicação passam do mínimo do ambiente para mais réplicas.

No ensaio de 2026-12-29 (overlay `dev`, kind em um runner do GitHub), o HPA foi de 1 para 4 pods em cerca de 45 s, sem
erros em 101.959 requisições. Depois da carga, desceu para 3 pods em cerca de 2 min e ficou ali pelos 3 min seguintes
observados: a CPU volta a zero, mas a JVM não devolve a memória que ocupou, e o HPA também considera a memória (85%).

```bash
./k8s/carga/demonstrar-hpa.sh                         # dispara o Job e acompanha o HPA (namespace oficina-dev)
NAMESPACE=oficina-prod ./k8s/carga/demonstrar-hpa.sh  # em outro ambiente
```

Para acompanhar em outro terminal:

```bash
kubectl -n oficina-dev get hpa oficina -w
kubectl -n oficina-dev top pods
```
