# Crear una historia

Resultado: la carpeta `docs/domain/stories/US-NNN-slug/` con `index.md`, `historia.md`, `qa.md`, `cambios.md` y, si hay interfaz, `NNN.preview.txt`. No se escribe código.

## 1. Contexto

1. Busca la historia en `story_mapping_index.md`: número, título, épica y restricciones comunes (`CT-NN`). El número sale del mapa.
2. Lee solo lo relacionado: sus `RF`/`RNF`, las secciones del SDD y del modelo de dominio que nombran sus entidades, y sus `TRG-*`.
3. Lee la `historia.md` de las historias relacionadas y revisa el código (`Sonus/*/src`, no `bin/`). Anota qué base ya existe y qué falta.

## 2. Una ronda de preguntas

En un solo mensaje:

- El alcance, en pocas líneas: qué entra, qué queda fuera y qué ya existe.
- Los vacíos que solo el usuario puede resolver, máximo 6, cada uno con una respuesta recomendada.
- Si la historia es demasiado grande, una propuesta de partición. Cada parte entrega valor por sí sola; nunca se parte por capa técnica.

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

Despacha un subagente de solo lectura (`Explore`) con las rutas de `historia.md` y `qa.md`, sin tus conclusiones. Pídele contradicciones, casos sin definir, resultados no verificables, reglas sin caso de prueba y si la historia es demasiado grande. Corrige lo que sea cierto. Si algo cambia una decisión de negocio, pregúntalo. Una sola pasada.

## 5. Cerrar

1. Actualiza la ruta y el estado `Borrador (PO)` en `story_mapping_index.md`.
2. Comprueba que no queden marcadores `{{…}}` y que la matriz cubra todos los escenarios y reglas.
3. Pide al usuario que revise la historia y ofrece implementarla.
