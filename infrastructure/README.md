# Infraestructura

| Carpeta | Contenido |
|---|---|
| `local/` | Ambiente local completo con Docker Engine o Podman: `docker-compose.yml`, Photon y datos (SDD §15). |
| `observability/` | Configuración de Prometheus (SDD §4.11). |
| `server/` | Plantillas de QA, UAT y producción: Caddy y pgBackRest (SDD §3.3, §4.12). |
| `ci/` | Lista de licencias permitidas para la verificación del SBOM (SDD §14.4). |

Ningún archivo real de ambiente ni secreto se versiona; solo plantillas `.example` con marcadores.
