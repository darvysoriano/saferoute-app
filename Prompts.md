

# 🤖 Registro de Prompts — SafeRoute

Este archivo contiene el historial de prompts utilizados durante el desarrollo del proyecto SafeRoute, siguiendo los lineamientos del curso AI4Devs.

## Prompt 1

Contexto: Proyecto SafeRoute en mi repositorio local. Necesito crear la estructura de carpetas para la documentación técnica del proyecto.
Prompt: Crea dentro del proyecto las carpetas /docs, /docs/prd, /docs/sdd y /docs/ai. No generes contenido aún, solo la estructura de directorios.

## Prompt 2

Contexto: Aplicación móvil para validar la ubicación de mi hijo mediante geolocalización, notificaciones de llegada y alertas de movimiento. La documentación debe seguir los estándares de un PRD profesional.
Prompt: Genera el archivo /docs/prd/PRD-SafeRoute.md con un PRD completo que incluya: visión del producto, objetivos, alcance, funcionalidades detalladas, casos de uso, requerimientos funcionales, requerimientos no funcionales, criterios de aceptación, métricas de éxito y riesgos del proyecto. Usa lenguaje técnico claro y estructura profesional.

## Prompt 3

Contexto: Arquitectura móvil + backend + base de datos. La app debe validar llegada a destino y detectar movimiento cada 20 minutos. Necesito un documento técnico para desarrolladores.
Prompt: Genera el archivo /docs/sdd/SDD-SafeRoute.md con un SDD completo que incluya: arquitectura general del sistema, diagramas de componentes, diseño del backend, diseño del frontend móvil, modelo de datos, APIs y endpoints, flujo de validación de llegada, flujo de verificación cada 20 minutos, manejo de notificaciones, decisiones técnicas, dependencias y estándares de desarrollo. Usa formato técnico profesional.

## prompt 4

Contexto: Validación de la arquitectura propuesta y validación para poder poner en ejecución el proyecto con herramientas sin licenciamiento.
Prompt: La arquitectura general debe ser con Java y servicios gratuitos sin licencia para poder llevar acabo su ejecución tanto en frontend movil, backend, base de datos, notificaciones, mapas, realiza estas modificaciones en la documentación y el analisis para realizar la ejecución sin problemas de licenciamiento al momento de ser ejecutados y poder llevar a pruebas en un ambiente local.  continua usando un formato técnico profesional

## Prompt 5

Contexto: Necesito llevar un registro de todos los prompts usados para generar documentación técnica.
Prompt: Crea el archivo /docs/ai/prompts-history.md y registra los prompts utilizados hasta ahora, incluyendo fecha, descripción y el prompt exacto. Este archivo debe actualizarse cada vez que se ejecute un nuevo prompt.

## Prompt 6

Contexto: Necesito un archivo donde Cloud Code registre automáticamente los resultados de cada generación de documentación.
Prompt: Crea el archivo /docs/ai/generation-logs.md y agrega una sección para registrar logs de cada ejecución, incluyendo: fecha, archivo generado, tiempo de ejecución y observaciones.


## Prompt 7

Contexto: Valide la documentación necesaria para este proyecto ocupando la IA para aprovechar el conocimiento y resolviendo algunas dudas de lo que debemos siendo Arquitectos de SW, para lo cual se preparo el siguiente Prompt.

Prompt:
Actúa como un Arquitecto de Software Principal y Technical Lead especializado en sistemas distribuidos, IoT y aplicaciones móviles. Tu tarea es generar la documentación técnica exhaustiva para el proyecto "SafeRoute", siguiendo las mejores prácticas de la industria (IEEE 829, IEEE 29148, arquitectura limpia y Clean Code).

### RESTRICCIONES CRÍTICAS Y LÍMITES DEL PROYECTO:
1. Plataforma Móvil: EXCLUSIVAMENTE Android (arquitectura compatible con Flutter o React Native). Queda terminantemente FUERA DE ALCANCE el desarrollo o soporte para iOS.
2. Presupuesto e Infraestructura: Se debe diseñar y documentar utilizando ÚNICAMENTE herramientas, librerías, servicios y niveles gratuitos (Free Tier / Open Source bajo licencias permisivas tipo MIT/Apache 2.0). No utilizar servicios que requieran tarjeta de crédito con riesgo de facturación imprevista (por ejemplo, priorizar OpenStreetMap / MapLibre / Leaflet frente a Google Maps SDK comercial, Firebase Free Spark Plan, MongoDB Atlas Free M0, y hosting gratuito como Render, Fly.io o similar).
3. Monitoreo en segundo plano: Abordar a fondo las restricciones de Android para servicios en segundo plano (Doze Mode, Foreground Service con notificación permanente y permisos ACCESS_BACKGROUND_LOCATION).

### ESTRUCTURA DE LA DOCUMENTACIÓN REQUERIDA:
Genera un documento técnico formal, estructurado en Markdown profesional, que contenga las siguientes secciones completas y detalladas:

1. ESPECIFICACIÓN DE REQUISITOS DE SOFTWARE (SRS)
   - Tabla de Requisitos Funcionales (RF-01 a RF-XX) con ID, Nombre, Descripción, Prioridad (MoSCoW) y Criterio de Aceptación.
   - Requisitos No Funcionales (RNF): Rendimiento de batería, seguridad de datos (menores de edad), latencia de WebSockets y tolerancia a pérdida de red móvil.
   - Definición formal del algoritmo de cálculo de geocercas (especificar la fórmula matemática de Haversine y su implementación en código backend para calcular distancias entre coordenadas).

2. ARQUITECTURA DEL SISTEMA Y DISEÑO DE INFRAESTRUCTURA GRATUITA
   - Diagrama de componentes textual (estilo C4 Model - Nivel Contenedores) que ilustre la relación entre: App Padre (Android), App Hijo (Android), Backend API (Node.js/Express), Servidor WebSocket, Base de Datos (MongoDB Atlas Free M0) y Servicio de Notificaciones (Firebase Cloud Messaging - Plan Gratuito).
   - Manejo de persistencia y tareas en background en Android (explicación técnica de la implementación de Foreground Service y WorkManager para el tracking cada 20 min sin que el sistema operativo elimine el proceso).

3. ESPECIFICACIÓN DE INTERFACES Y CONTRATOS (APIs & WEBSOCKETS)
   - Contratos RESTful en formato OpenAPI/JSON con ejemplos completos de Request y Response para:
     * POST /api/v1/auth/register y login (padre e hijo).
     * POST /api/v1/destinations (creación de geovalla con radio).
     * GET /api/v1/locations/history/:childId (historial de rutas).
   - Protocolo de WebSockets:
     * Especificación de eventos entrantes y salientes (ej. `location:ping`, `geofence:status`, `alert:movement_detected`).
     * Estructura exacta de los JSON payloads.

4. MODELO DE DATOS DETALLADO (MONGODB / MONGOOSE SCHEMAS)
   - Código completo de esquemas en Mongoose para:
     * User (roles: TUTOR, CHILD).
     * Destination (con índice geoespacial `2dsphere`).
     * LocationLog (historial con TTL index para purgar datos automáticamente y no sobrepasar el límite de 512 MB del tier gratuito de MongoDB Atlas).
     * Alert (registro de eventos de llegada y de movimiento indebido).

5. CASOS DE PRUEBA CRÍTICOS Y PLAN DE ASEGURAMIENTO (QA)
   - Matriz de Casos de Prueba (ID, Precondición, Pasos, Resultado Esperado) cubriendo:
     * Precisión GPS fluctuante o baja precisión (evitar falsos positivos de movimiento).
     * Pérdida y recuperación de señal celular en el trayecto.
     * Activación y desactivación del ciclo de 20 minutos.


    Valida los doucmentos ya documentados que son el PRD-SafeRoute.md y SDD-SafeRoute.md que todo la documentación este relacionada con lo ya documentado y validado.



## Prompt 8
### Generación del documento de trazabilidad
Lee completamente:

docs/prd/PRD-SafeRoute.md
docs/sdd/SDD-SafeRoute.md
docs/sdd/ETS-SafeRoute.md

Genera:

docs/analysis/TRAZABILIDAD.md

Incluye:

- RF → Caso de Uso
- RF → Entidades
- RF → Endpoints
- RF → Android
- RF → Tests

No generar código.

## Prompt 9
### Realiza las correcciones de hallazgos en la documentación.
aplica las as correcciones de los hallazgos, empezando por los casos de prueba que faltan para los requerimientos Must.

## Prompt 10
### Preparar el repositorio con toda la estructura de datos

Actúa como Arquitecto Senior.

Lee completamente:

docs/prd/PRD-SafeRoute.md
docs/sdd/SDD-SafeRoute.md
docs/sdd/ETS-SafeRoute.md

Genera una estructura de proyecto completa para SafeRoute siguiendo exactamente la arquitectura definida.

Crear:

backend/
android/
infrastructure/
docs/

backend:
- saferoute-domain
- saferoute-application
- saferoute-infrastructure
- saferoute-api
- saferoute-worker

android:
- app
- core
- shared
- feature

Genera únicamente carpetas y archivos base.

No implementar lógica.

Crear TREE.md mostrando la estructura.

## Prompt 11
### Realizar la base para el backend bootstrap

Implementa el bootstrap de backend.

Tecnologías:

Java 25
Spring Boot 4
PostgreSQL
Flyway

Generar:

pom.xml

application.yml

profiles:

dev
qa
uat
prod

Dockerfile

docker-compose.yml

HealthCheck

Spring Actuator

No generar negocio.

## Promtp 12
### Crear toda la estructura de BD.
Actua como un DBA y realiza el analisis para generar la BD correspondiente a la documentación del proyecto considerando lo siguiente: Genera todas las migraciones Flyway.

Entidades:

Guardian
FamilyGroup
Child
Device
Destination
DestinationSchedule
WatchSession
SafetyEvent
Notification

Usar:

UUIDv7

Índices

Foreign Keys

Constraints

Generar:

V1__initial_schema.sql

V2__indexes.sql

V3__constraints.sql

V4__audit.sql

## Prompt 13
###  implementación de domio. Nace el sistema

Implementa el modelo de dominio completo.

Generar:

Entities
ValueObjects
Aggregates
DomainEvents
DomainServices

Aplicar:

DDD
SOLID
Clean Architecture

No generar REST Controllers.

## Prompt 14
### Generar estructura de autenticación (del req RF001 al RF006)

Lee completamente para la validación de los RF existentes en la documentación:

docs/prd/PRD-SafeRoute.md
docs/sdd/SDD-SafeRoute.md
docs/sdd/ETS-SafeRoute.md

Implementa AccountService.

RF001
RF002
RF003
RF004
RF005
RF006

Generar:

JWT

Argon2

Google Login

Password Reset

Email Verification

Tests completos.

## Prompt 15
### Implementar el grupo familiar (del req RF010 al RF014)

Implementa FamilyService.

RF010
RF011
RF012
RF013
RF014

Generar:

REST API

DTOs

Repositories

Tests

## Prompt 16
### Generar el perfil del menor (del req RF014 al RF019)

Implementa ChildService.

Alta menor

Editar menor

Eliminar menor

Crear código vinculación

Generar QR

Control dispositivo único

## Prompt 17
## Generar los destinos  (del req RF020 al RF028)

Implementa DestinationService.

CRUD destinos

Ventanas vigilancia

Recurrencias

Timezones

Límite 10 destinos

Sincronización destino-dispositivo

Generar OpenAPI.

## Prompt 18
## Generar los eventos  (del req RF030 al RF038)

Implementa SafetyEventService.

Arrival

Departure

ReEntry

NoArrival

Utilizar:

WatchSessionStateMachine

Generar pruebas completas.

## Prompt 19
### Generar las sesiones de vigilancia (RF029)

Actúa como Arquitecto Senior Java y experto en DDD.

Lee completamente:

docs/prd/PRD-SafeRoute.md
docs/sdd/SDD-SafeRoute.md
docs/sdd/ETS-SafeRoute.md

Objetivo:

Implementar RF029.

Crear WatchSessionService.

Generar:

WatchSession
WatchSessionStateMachine

Estados:

SCHEDULED
ACTIVE
ARRIVED
MISSED
COMPLETED
CANCELLED

Implementar transiciones válidas.

Crear:

WatchSessionRepository
WatchSessionApplicationService

Persistir:

inicio
fin
estado
destino
menor

Generar:

DTOs
Mappers
REST API
Validaciones

Aplicar:

DDD
SOLID
Clean Architecture

Generar:

Unit Tests
Integration Tests

Cobertura mínima: 80%

No avanzar a RF030+.


## Prompt 20
### Implementar notificaciones y alertas (RF039-RF042)

Actúa como Arquitecto Senior Android + Backend.

Lee toda la documentación.

Implementa completamente RF039-RF042.

Objetivo:

Transformar eventos de SafetyEventService en alertas.

Implementar:

NotificationService

Tipos:

ArrivalNotification
DepartureNotification
ReEntryNotification
NoArrivalNotification
BatteryLowNotification
ConnectivityLostNotification

Backend:

NotificationAggregate
NotificationRepository
NotificationController

Android:

FirebaseMessagingService

Configurar:

Firebase Cloud Messaging

Implementar:

token registration
token refresh
topic subscriptions
retry mechanism

Crear notification channels:

CRITICAL
WARNING
INFO

Generar OpenAPI.

Generar:

Unit Tests
Integration Tests
Contract Tests

Cobertura mínima: 80%

NOTAS: Tuve corrección de mi prompt por parte de la IA referente a los RF ya que valido con la documentación y me dio su recomendación para atención de este, al intentar realizar pruebas y no tener implementado android estudio, me dio opciones para generar estas validaciones para cubrir la cobertura de 80%.

## Prompt 21
### Dashboard e historial (RF043-RF045)

Actúa como Senior Full Stack Engineer.

Valida que RF son los que trabajan sobre el dashboard e historial ( RF043-RF045) e implementalos

Crear:

DashboardService
HistoryService

Generar:

DashboardController
HistoryController

Funcionalidades:

Consultar historial

Filtros:

fecha
menor
evento
destino

Dashboard:

Eventos hoy
Llegadas
Salidas
NoArrival
ReEntry

Estadísticas:

Por día
Por semana
Por mes

Backend:

Queries optimizadas
Paginación
Ordenamiento

Android:

DashboardActivity
HistoryActivity

Persistencia:

Room
API REST

Generar:

DTOs
Mappers
OpenAPI

Tests completos.

## Prompt 22
### Validación de conexión con android estudio para pruebas

Valida si puedes conectarte con android estudio y realizar pruebas de la aplicación. si es posible realizamos una prueba para revisar las apps que se han generado.

NOta: Realizo la validación para poder probar la app, ya que al leer las recomendaciones por parte de claude, mencionaba la falta de android studio para realizar las pruebas al 100% por lo que lo intanstale e intento realizar pruebas de lo que hemos construido.

## Prompt 23

Actua como Senior Full Stack Engineer Android expert
Lee completamente:

docs/prd/PRD-SafeRoute.md
docs/sdd/SDD-SafeRoute.md
docs/sdd/ETS-SafeRoute.md

 y relaiza un analisis completo del app, valida que req faltan y realiza el desarrollo necesario para completar los requerimientos documentados, para realizar una prueba en android studio mino al 80% de cobertura


## Prompt 22
### Testing End-to-End


Actúa como QA Lead.

Genera validación completa SafeRoute.

Casos:

RF001-RF046

Validar:

Registro
Login
Recuperación contraseña
Grupo familiar
Menor
Dispositivos
Destinos
Watch Sessions
Eventos
Notificaciones
Dashboard
Configuraciones

Generar:

Test Plan

Test Strategy

Matriz trazabilidad.

Implementar:

JUnit
Mockito
Testcontainers
RestAssured
Espresso

Generar:

Reporte E2E completo.

## Prompt 24
### Hardening y estabilización

Actúa como Principal Engineer.

Objetivo: Preparar SafeRoute para producción. Valida los Tres requerimientos Must no están implementados (RF-017, RF-018 y RF-044)  y aplicalos.
Analizar: 
Memory Leaks

ANR

Deadlocks

N+1 Queries

Conexiones a BD

Concurrencia

Optimizar:

GPS

Red

Batería

Aplicar:

Caching

Retry Pattern

Circuit Breaker

Rate Limiting

Auditar:

OWASP Top 10

JWT Security

Role Security

Responsabilidad:

entregar hallazgos
implementar correcciones

Generar reporte técnico.

## Prompt 25
### Completar aplicación Android

Actúa como Android Lead Engineer.

Objetivo:

Conectar todos los servicios backend.

Implementar aplicación Android completa.

Generar:

Login
Registro
Dashboard
Destinos
Menores
Eventos
Historial
Configuración

Implementar:

Retrofit
Room
WorkManager
Firebase

Patrón:

MVVM

Navigation Component

Material Design 3

Generar:

Pantallas
ViewModels
Repositories
Mappers
Adapters

Aplicación compilable.

Resolver errores de compilación.

# Prompt 26
### Generación Release APK y AAB

Actúa como Android Release Manager.

Objetivo:

Generar versión final instalable.

Configurar:

release build

versionado

signing config

keystore

Proguard

R8

Generar:

APK Release

Android App Bundle (AAB)

Verificar:

Android 14
Android 15
Android 16
Android 17

Eliminar:

logs innecesarios
debug code

Generar:

CHANGELOG.md
RELEASE_NOTES.md
DEPLOYMENT_GUIDE.md

Resultado: Proyecto listo para distribución.

# Prompt 26
### Generación de documento CLAUDE.md

Actúa como un ingeniero de software senior y arquitecto de sistemas. Voy a crear el archivo `CLAUDE.md` en la raíz del repositorio de SafeRoute (`darvysoriano/saferoute-app`).

Lee únicamente los documentos vigentes de `docs/` (PRD, SDD, especificación técnica, estándares de desarrollo y `docs/analysis/TRAZABILIDAD.md`) y NO uses información obsoleta del README anterior (ignora Flutter, React Native, Node/Express, Firestore o MongoDB).

Genera un borrador de `CLAUDE.md` en español que incluya estas secciones exactas:
1. **Resumen del producto y alcance MVP**: enfocado en un tutor, un menor, un destino (radio y ventana horaria) y alertas de llegada, salida y (si aplica) no llegada, respetando los principios de "eventos, no vigilancia" y "pocas alertas, pero confiables".
2. **Stack tecnológico oficial**: Android nativo en Java con vistas XML, backend en Spring Boot, base de datos PostgreSQL (incluyendo uso de PostgreSQL como cola de tareas y migraciones con Flyway), FCM y geocercas en dispositivo.
3. **Arquitectura y convenciones**: monolito modular con arquitectura hexagonal en backend, estructura de módulos Android, reglas de nomenclatura, manejo de errores y restricciones de licencias sin costo.
4. **Fuentes de verdad**: rutas exactas de documentación, modelo de datos único, contrato OpenAPI y matriz de trazabilidad; indica qué hacer si hay discrepancias entre archivos.
5. **Flujo de trabajo con tickets y pruebas**: cómo abordar cada ticket del MVP, cómo simular eventos de geocerca/ubicación para pruebas sin salir a la calle y qué tests unitarios/de integración ejecutar antes de dar una tarea por cerrada.

Sé directo, imperativo ("Usa...", "Evita...", "Verifica...") y evita párrafos largos de relleno. Si falta algún dato en los documentos, marca `[PENDIENTE DE CONFIRMAR]` en vez de inventarlo.

Resultado: generación del documento CLAUDE.md, a apartir de la primera revisión relaizada al proyecto en la entrega 1.

# Prompt 27
### Alinear README.md y ficha del proyecto

Actualiza README.md siguiendo la plantilla oficial del curso para SafeRoute (darvysoriano/saferoute-app), autor: Darvy Josue Soriano. Elimina toda referencia a Flutter, React Native, Node/Express, Firestore o MongoDB. Corrige el bloque de código sin cerrar, resume el stack real (Android nativo Java + XML, Spring Boot, PostgreSQL + Flyway, arquitectura hexagonal, FCM) y enlaza a los archivos vigentes en docs/.

Resultado: Actualización del documento Readme.md y eliminación de referencias erroneas.

# Prompt 28
### Unificar el modelo ER y consolidar OpenAPI

Audita los DER del SDD y la especificación técnica frente al DDL de Flyway y entidades JPA. Genera un único diagrama entidad-relación (Mermaid) con PK, FK y cardinalidades del MVP (1 tutor, 1 menor, vínculo, destino, eventos, notificaciones, cola) y consolida los fragmentos OpenAPI 3.1 en docs/api/openapi.yaml con ejemplos válidos. Señala discrepancias detectadas.

Resultado: 

# Prompt 29
### Convertir casos de uso a historias de usuario (MVP acotado)

Convierte los casos de uso del flujo principal de SafeRoute (vincular dispositivo, registrar destino, recibir llegada, recibir salida) al formato «Como tutor, quiero..., para...» con criterios de aceptación basados en el PRD. Marca grupos familiares, Google Sign-In, WebSocket en vivo, mapas/geocodificador autoalojados y réplica/observabilidad como Fase 2.

Resultado: 

# Prompt 30
### Crear los tickets iniciales del flujo principal

Crea en docs/tickets/ tres tickets accionables para el MVP de SafeRoute: (1) migración Flyway de tablas de menor, destino y evento; (2) endpoint en Spring Boot que reciba eventos del dispositivo y decida notificaciones; (3) pantalla en Android (Java/XML) para crear el destino sobre el mapa.


Resultado: 

# Prompt 31
### Probar el núcleo sin depender de salir a la calle

Genera un script (curl o Python) que simule eventos de entrada y salida de geocerca contra el endpoint de SafeRoute, incluyendo cola offline/reintentos y validación de ventana horaria y margen de histéresis.

Resultado: 