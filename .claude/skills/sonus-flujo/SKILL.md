---
name: sonus-flujo
description: "Flujo corto de Sonus para crear, planear e implementar historias de usuario (US-NNN). Úsalo siempre que se pida crear, escribir, refinar, planear, desarrollar o implementar una historia, también si se pide con el Método Ceiba (/ceiba-crear-historia, /ceiba-dev-rapido, /metodo-ceiba-po con escribir-historia, /metodo-ceiba-developer con dev-rapido). Reemplaza los workflows crear-historia-usuario y dev-rapido, y omite medición, estimación, tablero, sprint y registro de tiempos."
---

# Flujo de historias de Sonus

Este flujo **reemplaza** a los workflows `crear-historia-usuario` y `dev-rapido` del Método Ceiba. Es una decisión del proyecto: prevalece sobre la regla del método de no omitir pasos.

| Se pide | Lee y sigue |
|---|---|
| Crear o escribir una historia | `crear.md`, en esta carpeta |
| Planear o implementar una historia | `implementar.md`, en esta carpeta |

Lee solo el archivo de la fase pedida. Si se activó un agente del método (PO, Developer), conserva su persona y su menú, pero ejecuta este flujo.

## Una historia y una fase por pedido

Haz solo la fase pedida, solo para la historia pedida, y termina ahí. Crear es trabajo del PO; planear e implementar, del Developer, y cada uno se pide por separado.

| Fase | Termina cuando | No incluye |
|---|---|---|
| Crear | El usuario aprueba la historia y queda anotado en `cambios.md` | Plan técnico, `refinamiento.md`, código |
| Planear | El usuario aprueba el plan | Código, si solo se pidió planear |
| Implementar | La historia queda en `Lista para Revisión` | Crear o cambiar el alcance de otra historia |

- **No empieces ni ofrezcas la fase siguiente ni otra historia**, tampoco como pregunta de cierre. Aprobar una historia no es pedir su plan ni su código.
- **No crees ni edites los archivos de otra historia.** Si el trabajo revela algo que le afecta, anótalo en la historia actual y dilo en una línea.
- **Las historias van en el orden del mapa.** Si no se indica cuál, es la primera pendiente de esa fase: en `Todo` para crear, en `Borrador (PO)` para planear o implementar. No propongas adelantar otra: si la actual depende de una posterior, documenta la limitación.

## Qué no se hace

No lo ejecutes, no lo preguntes y no lo anotes como pendiente en ningún documento.

| Se omite | Incluye |
|---|---|
| Medición | COSMIC, PNF, criticidad, verificación cruzada, Measurement Strategy, `docs/cosmic/`, `.medicion/`, registro de decisiones, agentes `ceiba-medidor` y `ceiba-rama-*` |
| Estimación | `estimar-historia`, pivotes DoD |
| Tablero y sprint | `verificar-tracker`, `enlazar-pendientes`, campos `tracker_*` y `sprint` |
| Tiempos | `register-event`, "Métricas de Tiempo", minutos manuales, campos `dev_*` |
| Fases sin uso | Análisis arquitectónico y revisión como filas del `index.md` |
| Preguntas ya resueltas | Modo de entrada (desde cero, salvo que el usuario dé una historia escrita), perfil, número de historia, formato del boceto (siempre ASCII) |

Si el usuario pide una de estas cosas de forma expresa, hazla con el workflow del método.

**No leas** los archivos de `.ceiba-metodo/`: son largos y lo necesario ya está aquí. No los edites tampoco; una actualización del método borraría los cambios.

Las historias hasta US-020 conservan sus campos y secciones de medición. No los completes ni los limpies.

## Qué no se recorta

- La aprobación del usuario: el alcance de la historia y el plan, antes de escribir código.
- Una lectura independiente de la historia, y otra del código contra los estándares.
- Las pruebas de cada regla y `check` en verde antes de cerrar.
- Decir con claridad lo que quedó sin probar.
- La documentación que cambia con la historia.

El recorrido en el emulador sí tiene límite: 10 minutos por historia (`implementar.md`, paso 5). Lo que falte se anota y lo prueba el usuario.

## Reglas comunes

- Dónde está cada documento y qué manda si se contradicen: skill `sonus-docs`.
- Busca por identificador y lee solo la sección. No leas documentos completos de `docs/architecture/` ni el SDD, pero no omitas ninguno de los que pide la fase.
- Agrupa las preguntas en una sola ronda, cada una con tu recomendación. No preguntes lo que responden los documentos o el código.
- Escribe en los archivos y no repitas su contenido en el chat.
- No delegues en un `fork`: hereda este contexto y puede ponerse a implementar en paralelo.
- No hagas commit ni push si no se pide.
