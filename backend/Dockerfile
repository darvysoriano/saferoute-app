# syntax=docker/dockerfile:1
# Imagen de un punto de entrada del backend. Uso:
#   docker build -f backend/Dockerfile --build-arg MODULE=saferoute-api    -t saferoute-api:0.1.0-SNAPSHOT backend
#   docker build -f backend/Dockerfile --build-arg MODULE=saferoute-worker -t saferoute-worker:0.1.0-SNAPSHOT backend

FROM maven:3.9.16-eclipse-temurin-25 AS build
ARG MODULE
WORKDIR /build
COPY . .
RUN --mount=type=cache,target=/root/.m2 \
    mvn -B -ntp -pl ${MODULE} -am package -DskipTests \
 && cp ${MODULE}/target/${MODULE}-*.jar /build/app.jar \
 && java -Djarmode=tools -jar /build/app.jar extract --layers --launcher --destination /build/extracted

FROM eclipse-temurin:25.0.5_8-jre
RUN apt-get update \
 && apt-get install -y --no-install-recommends curl \
 && rm -rf /var/lib/apt/lists/* \
 && groupadd --system saferoute \
 && useradd --system --gid saferoute --no-create-home saferoute
WORKDIR /app
# Capas de Spring Boot de la que menos cambia a la que más, para aprovechar la caché de Docker.
COPY --from=build /build/extracted/dependencies/ ./
COPY --from=build /build/extracted/spring-boot-loader/ ./
COPY --from=build /build/extracted/snapshot-dependencies/ ./
COPY --from=build /build/extracted/application/ ./
USER saferoute
EXPOSE 8080
HEALTHCHECK --interval=15s --timeout=3s --start-period=60s --retries=3 \
    CMD curl -fsS http://localhost:8080/actuator/health/liveness || exit 1
ENTRYPOINT ["java", "-XX:MaxRAMPercentage=75", "org.springframework.boot.loader.launch.JarLauncher"]
