-- =====================================================================================================
-- V6 — Unicidad de pairing_code.code_hash solo entre códigos vigentes
--
-- El código de vinculación tiene 6 dígitos (un millón de valores, ETS §3.2.3). Con la restricción
-- única de V3 sobre todas las filas, un código nuevo chocaría con cualquiera ya usado o vencido que
-- conserve la retención, y los choques se vuelven probables con unos pocos miles de códigos emitidos.
-- La unicidad que importa es la de los códigos canjeables: el canje busca por hash entre ellos.
-- Un menor tiene como máximo un código activo, así que el espacio ocupado es como mucho el número de
-- menores.
-- =====================================================================================================

ALTER TABLE pairing_code DROP CONSTRAINT uq_pairing_code_code_hash;

CREATE UNIQUE INDEX uq_pairing_code_code_hash_active
    ON pairing_code (code_hash) WHERE is_active AND redeemed_at IS NULL;
