# Notas de versión — SafeRoute 1.0.0

| Campo | Valor |
|---|---|
| Versión | 1.0.0 (`versionCode` 10000) |
| Fecha | 2026-11-24 |
| Paquete | `mx.saferoute.app` |
| Android compatible | 10 a 17 (API 29–37). Verificada en Android 17 (emulador) y en Android 14, 15 y 16 con pruebas automatizadas; falta la prueba en dispositivos reales de 14 a 16 |
| Tamaño | APK 4.9 MB · AAB 5.4 MB |
| Detalle técnico | [CHANGELOG](../../CHANGELOG.md) · [Guía de despliegue](DEPLOYMENT_GUIDE.md) |

## Qué es SafeRoute

SafeRoute avisa a los tutores cuando sus hijos llegan a la escuela u otro destino y cuando salen de él, dentro de los horarios que la familia configura. El teléfono del menor no comparte su ubicación todo el tiempo: solo detecta la llegada y la salida de los destinos, y responde verificaciones puntuales durante esos horarios.

## Qué incluye esta versión

**Para el tutor**

- Cuenta con correo o con Google, y aviso de privacidad que se acepta al registrarse.
- Grupo familiar compartido con otros tutores: se invita por enlace y el tutor principal puede revocar acceso y cambiar el nombre del grupo.
- Alta de menores y vinculación de su teléfono con un código o QR.
- Destinos con horario, hora esperada de llegada y tolerancia; se pueden pausar.
- Avisos de llegada, salida, regreso, no llegada, permiso retirado, batería baja y teléfono sin conexión. Se pueden elegir cuáles recibir y cuáles son prioritarios.
- Pantalla **Eventos** con los avisos recibidos y cuáles faltan por leer. Tocar una notificación lleva directo a ella.
- Inicio con lo que pasó hoy y estadísticas de los últimos 30 días; historial con filtros por tipo, menor, destino y fechas.

**Para el menor**

- Vinculación con el QR o el código que da el tutor.
- Un asistente explica y pide los cuatro permisos necesarios: ubicación precisa, ubicación todo el tiempo, notificaciones y sin optimización de batería.
- Aviso permanente de que la familia puede ver su ubicación en los horarios de sus destinos.
- Funciona sin conexión: los eventos se guardan y se envían al recuperar la red.

## Corregido respecto a las versiones de prueba

- **Avisos del tutor:** no aparecían en Android 13 o posterior; ahora la app pide el permiso de notificaciones al entrar.
- **Notificación push:** al tocarla no se abría la app.
- **Versión de release:** no podía comunicarse con el servidor.
- **Destinos del tutor:** se mostraban como sincronizados en el teléfono del menor aunque todavía no lo estaban.

## Limitaciones conocidas

| Tema | Detalle |
|---|---|
| Mapa | Los destinos se capturan con coordenadas; el mapa con búsqueda de dirección llega en una versión posterior. |
| Actualización en vivo | Inicio se actualiza al abrirlo o con «Actualizar», no en tiempo real (RF-045). |
| Ubicación puntual del historial | Todavía no se muestra (RF-046). |
| Pantalla de licencias | Las licencias de código abierto aún no se muestran en Ajustes (RNF-LIC-04). |
| Batería en el teléfono del menor | Medición pendiente en el piloto con 20 familias, en marcas que cierran apps en segundo plano (Xiaomi, Samsung, Motorola). |
| Push e inicio con Google | Requieren la configuración de Firebase y de Google del ambiente de producción. Sin ella, los avisos se ven en Eventos al abrir la app y el botón de Google no aparece. |

## Texto para la tienda (borrador)

> **SafeRoute: avisos de llegada y salida para tu familia.** Recibe un aviso cuando tus hijos llegan a la escuela o a otro destino y cuando salen, en los horarios que tú defines. Comparte el grupo con otros tutores, revisa el historial de los últimos 30 días y elige qué avisos son prioritarios. El teléfono del menor muestra siempre que su ubicación se usa y solo la comparte en esos horarios.

**Novedades de 1.0.0:** primera versión.
