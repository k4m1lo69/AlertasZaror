-- Idempotencia de POST /api/alertas (Alertas Zaror).
-- Ejecutar UNA vez en Database Actions > SQL, con ALERTAS_APP o con ADMIN.
-- No borra ni modifica datos: agrega una columna opcional. Las alertas existentes quedan con NULL.
-- Reversion (si hiciera falta): DROP de la restriccion y de la columna, ver el final del archivo.

ALTER SESSION SET CURRENT_SCHEMA = ALERTAS_APP;

-- 1. Respaldo previo de la tabla (copia de seguridad antes de modificar).
CREATE TABLE ALERTAS_RESPALDO_PREVIO AS SELECT * FROM ALERTAS;

-- 2. Columna para la clave de idempotencia (la genera la app, un UUID por alerta nueva).
ALTER TABLE ALERTAS ADD (CLAVE_IDEMPOTENCIA VARCHAR2(64));

-- 3. Una clave solo puede existir una vez. Oracle no indexa los NULL, por eso las alertas antiguas no chocan.
ALTER TABLE ALERTAS ADD CONSTRAINT UQ_ALERTAS_CLAVE UNIQUE (CLAVE_IDEMPOTENCIA);

-- Reversion:
-- ALTER TABLE ALERTAS DROP CONSTRAINT UQ_ALERTAS_CLAVE;
-- ALTER TABLE ALERTAS DROP COLUMN CLAVE_IDEMPOTENCIA;
-- DROP TABLE ALERTAS_RESPALDO_PREVIO;
