# Backend

Monolito modular en Clean Architecture con dos puntos de entrada (SDD §4).

| Módulo | Responsabilidad |
|---|---|
| `saferoute-domain` | Entidades, reglas puras y catálogo de errores. Java puro. |
| `saferoute-application` | Casos de uso, puertos y DTOs. |
| `saferoute-infrastructure` | Persistencia, tareas, push, geocodificación, identidad y correo. |
| `saferoute-api` | REST `/api/v1` y WebSocket `/ws/v1`. |
| `saferoute-worker` | Ejecución de tareas de db-scheduler. |
| `saferoute-architecture-tests` | Reglas de dependencias con ArchUnit. |

Requisitos: Eclipse Temurin 25 y Maven 3.9 (o solo Docker).

| Tarea | Comando |
|---|---|
| Compilar y probar | `mvn -f backend/pom.xml verify` (la prueba de arranque usa Testcontainers y se omite si no hay Docker) |
| Imagen del API | `docker build -f backend/Dockerfile --build-arg MODULE=saferoute-api -t saferoute-api:0.1.0-SNAPSHOT backend` |
| Imagen del Worker | `docker build -f backend/Dockerfile --build-arg MODULE=saferoute-worker -t saferoute-worker:0.1.0-SNAPSHOT backend` |
| Ambiente local completo | `docker compose -f infrastructure/local/docker-compose.yml up -d --build` |

Perfiles de Spring: `dev`, `qa`, `uat` y `prod`, elegidos con `SPRING_PROFILES_ACTIVE`. La configuración base está en
`application.yml`; cada perfil tiene su plantilla `application-<perfil>.yml.example`, y el archivo real no se versiona.

Salud y métricas: `/actuator/health/liveness`, `/actuator/health/readiness`, `/actuator/info` y `/actuator/prometheus`.

El wrapper de Maven se agrega con `mvn wrapper:wrapper`.
