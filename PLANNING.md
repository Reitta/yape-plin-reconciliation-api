# Plan de desarrollo

## Bloque 1 — Fundamentos e ingesta

| Sprint | Objetivo | Entregables |
| --- | --- | --- |
| 0 | Inicializar el proyecto | Maven, Spring Boot, Java 21, estructura de paquetes, perfiles H2 y PostgreSQL, Git y planificación. |
| 1 | Definir el modelo de conciliación | Modelo de movimientos, fuentes Yape y Plin, estados de conciliación y persistencia con migraciones versionadas. |
| 2 | Incorporar movimientos | Contrato de importación, validación, normalización, deduplicación y reporte de registros rechazados. |

## Bloque 2 — Conciliación y operación

| Sprint | Objetivo | Entregables |
| --- | --- | --- |
| 3 | Conciliar movimientos | Reglas de coincidencia, tratamiento de diferencias y coincidencias ambiguas, persistencia de resultados y pruebas de reglas. |
| 4 | Preparar la operación de la API | Consultas de resultados, autenticación y autorización, documentación OpenAPI y pruebas de integración con PostgreSQL. |
