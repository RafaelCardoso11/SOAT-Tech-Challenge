# ---------- Stage 1: build ----------
FROM gradle:8.10-jdk17 AS build
WORKDIR /app

COPY settings.gradle.kts build.gradle.kts ./
COPY gradle ./gradle
COPY buildSrc ./buildSrc
COPY shared-kernel/build.gradle.kts ./shared-kernel/
COPY bootstrap/build.gradle.kts ./bootstrap/
COPY modules/autenticacao/build.gradle.kts ./modules/autenticacao/
COPY modules/cadastro/build.gradle.kts ./modules/cadastro/
COPY modules/estoque/build.gradle.kts ./modules/estoque/
COPY modules/ordemservico/build.gradle.kts ./modules/ordemservico/
RUN gradle :bootstrap:dependencies --no-daemon -q > /dev/null

COPY . .
RUN gradle :bootstrap:bootJar --no-daemon

# ---------- Stage 2: runtime ----------
FROM eclipse-temurin:17-jre AS runtime

# A imagem base demora a receber as correções de segurança que o Ubuntu já publicou.
RUN apt-get update \
    && DEBIAN_FRONTEND=noninteractive apt-get upgrade -y \
    && rm -rf /var/lib/apt/lists/*

# Gerenciador de serviços da imagem base, sem uso aqui e com CVEs na stdlib do Go.
RUN rm -f /usr/bin/pebble

LABEL org.opencontainers.image.title="oficina" \
      org.opencontainers.image.source="https://github.com/RafaelCardoso11/SOAT-Tech-Challenge"

WORKDIR /app
RUN useradd -r -u 1001 appuser
COPY --from=build /app/bootstrap/build/libs/*.jar /app/app.jar
USER 1001

ENV JAVA_TOOL_OPTIONS="-XX:MaxRAMPercentage=75 -XX:+ExitOnOutOfMemoryError"
EXPOSE 8080

HEALTHCHECK --interval=10s --timeout=3s --start-period=60s --retries=5 \
  CMD bash -c 'exec 3<>/dev/tcp/127.0.0.1/8080 && printf "GET /actuator/health/readiness HTTP/1.0\r\n\r\n" >&3 && grep -q "\"UP\"" <&3'

ENTRYPOINT ["java", "-jar", "/app/app.jar"]
