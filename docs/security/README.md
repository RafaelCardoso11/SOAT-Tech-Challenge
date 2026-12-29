# Análise de Vulnerabilidades

A análise de dependências usa o **Trivy**, que varre a imagem Docker (pacotes do sistema) e as dependências
dentro do fat jar, incluindo as transitivas, contra a base de vulnerabilidades.

## Situação atual

Sem vulnerabilidades HIGH ou CRITICAL abertas na imagem nem no `app.jar`. Ficam só os riscos aceitos abaixo.
O relatório versionado é [`trivy-report.txt`](trivy-report.txt).

Algumas bibliotecas usam versão acima da que o Spring Boot fixa, porque o patch de segurança saiu depois. As versões
ficam em `gradle/libs.versions.toml` e valem para todos os módulos (`build.gradle.kts` raiz):

| Biblioteca (propriedade do BOM) | Motivo |
|---|---|
| Tomcat (`tomcat.version`) | CVE-2026-65182, CVE-2026-65637, CVE-2026-65905, CVE-2026-68525, CVE-2026-118028 |
| Jackson (`jackson-bom.version`) | CVE-2026-89407, CVE-2026-89425, CVE-2026-68497, CVE-2026-91776, CVE-2026-91777 |
| Driver PostgreSQL (`postgresql.version`) | CVE-2026-54291 |

Ao subir o Spring Boot, confira se o BOM novo já traz versões iguais ou maiores; se sim, remova a sobrescrita.

Os pacotes do Ubuntu da imagem base são atualizados no `docker/Dockerfile` (`apt-get upgrade`), porque a
`eclipse-temurin` pode demorar a ser republicada com as correções (caso da CVE-2026-136270, na `glibc`). No CD, esse
estágio é montado sem cache (`no-cache-filters`), para cada publicação buscar as correções disponíveis.

O `Dockerfile` também remove o `/usr/bin/pebble`, gerenciador de serviços que vem na imagem base e não é usado pela
aplicação. Ele não pertence a um pacote do Ubuntu, então o `apt-get upgrade` não corrige as CVEs da stdlib do Go nele.

## Riscos aceitos

As CVEs do Spring Framework estão na 6.2.19, a última versão aberta da linha 6.2. A correção só existe na 7.0.9, que
exige migrar para Spring Boot 4. As do Spring Boot 3.5.16 e do JJWT (até a 0.13.0) ainda não têm versão corrigida
indicada pelo Trivy. Nenhuma é explorável nesta aplicação:

| CVE | Condição para explorar | Por que não se aplica |
|-----|------------------------|-----------------------|
| CVE-2026-47884 (SSRF/RCE) | Uso de `XsltView` com mapeamento `/**` que renderiza view sem nome explícito | A API é REST e só devolve JSON; não há `XsltView`, `ViewResolver` nem `ModelAndView` no código |
| CVE-2026-47890 (corrupção de stream) | Server-Sent Events com fragmentos de view | Não há SSE (`SseEmitter`) nem fragmentos de view |
| CVE-2026-59313 (corrupção de stream) | Server-Sent Events no framework web funcional | Não há SSE nem rotas funcionais (`RouterFunction`); a API usa só `@RestController` |
| CVE-2026-59282 (DoS no data binding) | Caminhos de propriedade enviados pelo usuário e aplicados a um objeto | Os controllers recebem objetos só por `@RequestBody` (Jackson); parâmetros de URL e cabeçalho são valores simples, sem `@ModelAttribute` nem `DataBinder` |
| CVE-2026-47889 (cookie sem `SameSite`) | WebFlux no adaptador reativo do Jetty 12 | A aplicação usa Spring MVC no Tomcat |
| CVE-2026-59414 (desvio de autorização) | Regras de segurança com `EndpointRequest` ou `PathRequest` | O `SecurityConfig` usa só caminhos em texto, e o que não está liberado exige autenticação |
| CVE-2026-142242 (DoS no JJWT) | Descompactação de JWE, com chave de decifragem configurada no parser | O `JwtTokenProvider` só valida tokens assinados (`verifyWith` + `parseSignedClaims`), sem chave de decifragem |

Ficam no [`.trivyignore`](../../.trivyignore) e devem ser revistas na migração para Spring Boot 4 e quando saírem correções do Spring Boot 3.5 e do JJWT. O relatório as lista na seção *Suppressed Vulnerabilities*, para ficarem visíveis.

## Rodar localmente

```bash
./gradlew :bootstrap:bootJar
trivy rootfs --scanners vuln --severity HIGH,CRITICAL bootstrap/build/libs
```

Use `rootfs`: o `trivy fs` não abre arquivos `.jar` e mostra zero vulnerabilidades sem ter analisado nada. Rodado
na raiz do projeto, o Trivy aplica o `.trivyignore`. Instale com `brew install trivy` (ou veja https://trivy.dev).

## CI

O workflow `.github/workflows/security.yml` roda o Trivy na imagem Docker em push para `main`, semanalmente e sob
demanda (`workflow_dispatch`), e publica o resultado como artefato `trivy-report` do run. Não precisa de
chave/segredo.

A `main` é protegida (só recebe PR), então o workflow não commita. Para atualizar a evidência versionada em
`docs/security/trivy-report.txt`, baixe o artefato do último run e abra um PR:

```bash
gh run download --name trivy-report --dir docs/security $(gh run list --workflow Security --limit 1 --json databaseId -q '.[0].databaseId')
```

> A action é pinada no commit SHA da v0.36.0 — as tags 0.0.1–0.34.2 do `trivy-action` foram comprometidas
> num ataque de supply-chain (mar/2026).

## Política

A verificação é **bloqueante** (`exit-code: 1`): o workflow falha se aparecer uma vulnerabilidade HIGH ou CRITICAL
fora do `.trivyignore`. Para aceitar um risco novo, registre a CVE no `.trivyignore` e a justificativa na tabela de
riscos aceitos acima.
