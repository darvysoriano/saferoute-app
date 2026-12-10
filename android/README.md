# App Android

App única en Java con modo Tutor y modo Menor (SDD §5). Un solo módulo `:app`; `core`, `shared` y `feature`
son paquetes dentro de él, y ArchUnit verifica que un feature no importe de otro.

Requisitos: Android Studio y JDK 17 o superior. El wrapper de Gradle (`gradlew` y su JAR) se genera con
`gradle wrapper` la primera vez; la versión está fijada en `gradle/wrapper/gradle-wrapper.properties`.

Variante local: `localDebug`, apunta a `http://10.0.2.2:8080` (SDD §15.3).
