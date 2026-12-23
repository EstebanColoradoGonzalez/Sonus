# Crear una historia

Resultado: la carpeta `docs/domain/stories/US-NNN-slug/` con `index.md`, `historia.md`, `qa.md`, `cambios.md` y, si hay interfaz, `NNN.preview.txt`. No se escribe código ni plan técnico, y no se crea ninguna otra historia.

## 1. Contexto

Son tres fuentes, y todas son obligatorias aunque el usuario solo diga "escribir-historia". Si además da contexto, documentos o una historia ya escrita, eso va primero: conserva su intención y complétala con lo demás.

**1. El mapa.** Busca la historia en `docs/domain/stories/story_mapping_index.md`: número, título, épica, release y restricciones comunes (`CT-NN`). El número sale del mapa.

**2. Los cinco documentos base**, en `docs/`. Consúltalos todos, buscando por identificador **y por concepto** (por ejemplo, `TRG-QUEUE-03`, "cola" y "reordenar"), y lee completas las secciones que aparezcan, no solo la línea encontrada:

| Documento | Qué buscar |
|---|---|
| `domain/definition/system_definition_document.md` | Entidades, reglas e invariantes que afectan a la historia. Manda en negocio |
| `domain/definition/requirements_specification.md` | `RF`, `RNF` y glosario. Es corto: léelo entero |
| `architecture/domain_and_state_model.md` | Entidades, reglas `[F-n]` y transiciones de estado (§5) |
| `architecture/interfaces_contract.md` | `TRG-*`, errores `ERR_*` y tiempos |
| `architecture/architecture_blueprint.md` | Componentes, trazabilidad del `RF` y ADR |

Lo que la historia cambie o contradiga de cualquiera de ellos va en "Diferencias con los documentos técnicos".

**3. Lo ya construido.** Una historia anterior puede haber dejado la base hecha, entera o en parte:

- Lee la `historia.md` y el `dev-record.md` de las historias implementadas relacionadas, sobre todo los avisos para otras historias.
- Compruébalo en el código (`Sonus/*/src`, no `bin/`): dominio, datos, motor, pantallas y pruebas. Lo que diga un documento no prueba que exista.
- Anota qué existe, qué está a medias y qué falta, con el nombre de la clase.

## 2. Una ronda de preguntas

En un solo mensaje:

- Qué historia vas a escribir y con qué base: "desde cero, a partir del mapa, los documentos base y el código" o a partir de lo que dio el usuario. Invita en una línea a añadir contexto o una historia ya escrita, sin hacer de ello una pregunta aparte.
- El alcance, en pocas líneas: qué entra, qué queda fuera y qué ya existe en el código, según lo comprobado.
- Las contradicciones encontradas entre documentos, o entre documentos y código, si hay.
- Los vacíos que solo el usuario puede resolver, máximo 6, cada uno con una respuesta recomendada.
- Si la historia es demasiado grande, una propuesta de partición. Cada parte entrega valor por sí sola; nunca se parte por capa técnica. Si el usuario la acepta, escribe solo la parte que conserva el número pedido; las demás se anotan en "Alcance y Continuidad" y se crean cuando las pida.

Espera la respuesta. Solo vuelve a preguntar si una respuesta abre un vacío nuevo.

## 3. Escribir

**`index.md`**: usa `index.template.md`, en esta carpeta.

**`historia.md`**, con estas secciones:

1. Como / Quiero / Para, y Descripción.
2. Criterios de Aceptación: `### Escenario N: título`, con Dado / Cuando / Entonces verificables.
3. Reglas de Negocio: `RN-NN`.
4. Interfaz: dónde está, controles, textos exactos, y estados vacío, carga, error y éxito. Referencia al boceto.
5. Alcance y Continuidad: qué extiende, qué queda fuera, historias relacionadas.
6. Qué existe hoy en el código.
7. Diferencias con los documentos técnicos: qué documento y sección hay que cambiar al implementar.

No incluyas "Disparadores", "Entidades del Dominio" ni una definición de terminado genérica: solo servían a la medición o repetían los escenarios.

**`NNN.preview.txt`**: boceto ASCII de las pantallas y estados que cambian, con datos realistas. Indica que es un prototipo.

**`qa.md`**: datos base, matriz `Criterio / Regla | Casos` y los casos:

```markdown
### QA-NN: {comportamiento}

- **Tipo:** Positivo | Negativo | Borde | Integración | Estado UI
- **Prioridad:** Alta | Media | Baja
- **Cubre:** {Escenario N, RN-NN}
- **Datos de prueba:** {valores concretos, solo si no bastan los datos base}
- **Pasos:** …
- **Resultado esperado:** {observable; texto exacto si la historia lo define}
```

Cada escenario y cada regla tiene al menos un caso. Un caso es un comportamiento distinto: las variantes de datos van en el mismo caso. Prueba límites, combinaciones de condiciones, cambios de estado y acciones repetidas. Si falta el resultado esperado, no lo inventes: pregúntalo.

**`cambios.md`**: tabla `Fecha | Fase | Descripción | Autor`, con una fila de creación.

**`especificacion.md`**: créalo solo si el usuario da indicaciones técnicas.

## 4. Lectura independiente

Despacha un subagente de solo lectura (`Explore`) con las rutas de `historia.md`, `qa.md` y los cinco documentos base, sin tus conclusiones. Pídele contradicciones internas y con esos documentos, diferencias sin anotar, casos sin definir, resultados no verificables, reglas sin caso de prueba y si la historia es demasiado grande. Corrige lo que sea cierto. Si algo cambia una decisión de negocio, pregúntalo. Una sola pasada.

## 5. Cerrar

1. Actualiza la ruta y el estado `Borrador (PO)` en `story_mapping_index.md`.
2. Comprueba que no queden marcadores `{{…}}` y que la matriz cubra todos los escenarios y reglas.
3. Pide al usuario que revise y apruebe la historia. Pregunta solo eso.
4. Si pide cambios, aplícalos y vuelve a pedir la aprobación. Cuando apruebe, añade una fila en `cambios.md`, confírmalo en una línea y termina. El estado sigue en `Borrador (PO)`.

No ofrezcas planearla, implementarla ni seguir con otra historia.
