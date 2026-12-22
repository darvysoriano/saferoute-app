# Tickets del MVP

| Campo | Valor |
|---|---|
| Versión | 1.0 |
| Fecha | 2026-12-21 |
| Origen | Prompt #33 ([`docs/ai/prompts-history.md`](../ai/prompts-history.md)) |

Tickets accionables para cerrar las brechas del MVP. Cada uno parte del estado real del repositorio y de lo que exigen el PRD, el SDD y la ETS.

La migración del modelo base (V1–V8) y el endpoint `POST /api/v1/device/events` ya existen. Estos tickets **no los repiten**: atienden lo que falta.

| ID | Título | Requisitos | Capas | Prioridad | Estado |
|---|---|---|---|---|---|
| [T-001](T-001-retencion-30-dias.md) | Migración V9 y tarea `retention-purge`: purga de 30 días con agregado anónimo | RNF-PRI-03, PRD F-10, RF-052 | Base de datos, infraestructura, Worker | P0 | Por hacer |
| [T-002](T-002-rf035-ubicacion-fresca-no-llegada.md) | Ubicación fresca por FCM antes de la alerta de no llegada | RF-034, RF-035 (CU-06, CA-05) | Dominio, aplicación, infraestructura, API, Worker | P0 | Por hacer |
| [T-003](T-003-editor-destino-mapa.md) | Editor de destino sobre mapa MapLibre con búsqueda de direcciones | RF-020, RF-021 (CU-03, CA-02) | API (proxy Photon), Android | P0 | Por hacer |

**Orden sugerido.** Los tres tickets son independientes.

- **T-002 primero:** RF-035 está «Implementado (parcial)» en la [matriz](../analysis/TRAZABILIDAD.md) y afecta directamente a una alerta de seguridad.
- **T-001 antes de producción:** hoy los datos de ubicación crecen sin límite y eso incumple RNF-PRI-03.
- **T-003** mejora la experiencia del tutor. El flujo actual, con coordenadas escritas a mano, funciona.

## Convenciones

- **ID y archivo:** `T-NNN-titulo-corto.md`. El sistema de tickets definitivo y el formato del commit con el ID del RF están `[PENDIENTE DE CONFIRMAR]` ([CLAUDE.md](../../CLAUDE.md) §5).
- **Secciones de cada ticket:**
  1. Contexto con evidencia del código
  2. Alcance y fuera de alcance
  3. Criterios de aceptación en formato Dado/Cuando/Entonces
  4. Pruebas que se escriben primero
  5. Implementación por capas
  6. Documentación por actualizar
  7. Definición de terminado
- **Estados:** `Por hacer`, `En curso`, `En revisión` o `Hecho`. Al cerrar un ticket, actualiza su estado aquí y en la matriz de trazabilidad.

## Historial de cambios

| Versión | Fecha | Cambio |
|---|---|---|
| 1.0 | 2026-12-21 | Creación con T-001, T-002 y T-003 (prompt #33). |
