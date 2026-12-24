# Registro de Cambios — Historia #028

| Fecha | Fase | Descripción | Autor |
|-------|------|-------------|-------|
| 2026-12-23 | Creación | Historia creada, con casos de prueba y boceto. El PO aprobó el alcance, dejar en pausa la pista que se prepara, obedecer "Reproducir" si un dispositivo lo envía al conectarse y no avisar del motivo de la pausa | Esteban Colorado González (PO) |
| 2026-12-23 | Creación | Lectura independiente: definidos una pista que falla tras la desconexión y la notificación que aún no existía, con las reglas de US-027; anotada la diferencia de RN-04 con RF-11 y el SDD; ampliados los casos de prueba | Esteban Colorado González (PO) |
| 2026-12-23 | Creación | El PO aprobó la historia, incluidas las reglas para una pista que falla tras la desconexión (RN-05) y para la notificación que aún no existía (RN-08) | Esteban Colorado González (PO) |
| 2026-12-23 | Refinamiento | El plan se aprobó con tres decisiones: soltar el audio solo en la desconexión, no al pausar el Oyente (RN-07 y QA-15 corregidos); "Siguiente" y "Anterior" suenan aunque se haya pausado antes en la misma ráfaga; y aceptar como limitación una desconexión anterior a que el servicio reciba la orden | esteban.colorado (Developer) |
| 2026-12-23 | Desarrollo | Implementación: al desconectarse la salida, Sonus se pausa, suelta el audio y guarda la sesión; las órdenes en curso quedan en pausa | esteban.colorado (Developer) |
