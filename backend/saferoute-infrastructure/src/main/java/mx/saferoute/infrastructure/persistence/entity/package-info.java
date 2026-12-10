/**
 * Entidades JPA mapeadas al esquema de las migraciones Flyway. Las columnas created_at y updated_at
 * las mantiene la base (valor por defecto y disparador set_updated_at), por eso no se mapean salvo
 * cuando tienen significado de negocio.
 */
@NullMarked
package mx.saferoute.infrastructure.persistence.entity;

import org.jspecify.annotations.NullMarked;
