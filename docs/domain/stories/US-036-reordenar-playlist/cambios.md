# Registro de Cambios — Historia #036

| Fecha | Fase | Descripción | Autor |
|-------|------|-------------|-------|
| 2026-12-24 | Creación | Historia creada, con casos de prueba y boceto. El PO aprobó no reordenar con una búsqueda activa, que las pistas no encontradas conserven su lugar, no cambiar la cola, no avisar al mover, volver al orden anterior si falla el guardado y cancelar el arrastre si la playlist cambia | Esteban Colorado González (PO) |
| 2026-12-24 | Creación | Lectura independiente: precisado qué pasa al buscar o cambiar "Ordenar" durante el movimiento, y al repetir "Subir" o "Bajar" mientras se guarda. Anotada una diferencia más con el contrato: la orden dice qué pista se movió. Ampliados QA-06, QA-08, QA-09, QA-15, QA-16 y QA-18 | Esteban Colorado González (PO) |
| 2026-12-24 | Creación | El PO aprobó la historia, incluidos los detalles precisados tras la lectura independiente | Esteban Colorado González (PO) |
| 2026-12-24 | Desarrollo | Implementada: arrastre y acciones para reordenar, con el arrastre de la cola llevado al módulo común :core:ui. El usuario aprobó el plan, el módulo y el cambio en los estándares | esteban.colorado (Developer) |
