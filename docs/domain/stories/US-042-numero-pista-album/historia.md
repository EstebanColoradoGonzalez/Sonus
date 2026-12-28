# Historia de Usuario

**Como** El Oyente,
**Quiero** ver qué números de pista ya usa un álbum mientras edito una canción,
**Para** armar mis álbumes sin repetir números ni tener que recordarlos.

## Descripción

"Editar información" pide un número de pista, pero no dice para qué sirve ni cuáles están ocupados. Con esta historia, el formulario explica que es el lugar de la pista en su álbum, muestra las demás pistas de ese álbum con su número, ofrece el siguiente libre y avisa si se repite uno.

La ayuda sigue lo que está escrito en "Artista" y "Álbum", aunque no se haya guardado. Así sirve también para armar un álbum nuevo.

En esta historia, **álbum del formulario** es el que tienen los valores escritos en "Álbum" y "Artista", y **las demás pistas** son las de ese álbum sin contar la que se edita.

---

## Criterios de Aceptación

### Escenario 1: Ver los números del álbum

- **Dado** que el álbum del formulario tiene otras pistas en la biblioteca
- **Cuando** el Oyente abre "Editar información"
- **Entonces** debajo del número y del año ve las demás pistas del álbum, cada una con su número y su título

### Escenario 2: Usar el siguiente número libre

- **Dado** que las demás pistas usan el 1, el 2 y el 4
- **Cuando** el Oyente pulsa "Usar el 3"
- **Entonces** el campo "Número de pista" pasa a 3. El archivo no cambia hasta pulsar "Guardar"

### Escenario 3: Número repetido

- **Dado** que otra pista del álbum usa el número escrito
- **Cuando** el Oyente lo escribe, o abre el formulario con él ya repetido
- **Entonces** ve un aviso que dice qué pista lo usa. El aviso no impide guardar

### Escenario 4: Cambiar el álbum o el artista

- **Dado** que el formulario está abierto
- **Cuando** el Oyente cambia "Álbum" o "Artista"
- **Entonces** la lista, el número libre y el aviso pasan a ser los del álbum escrito, sin cambiar el número que hay en el campo

### Escenario 5: Álbum nuevo

- **Dado** que ninguna otra pista tiene el álbum y el artista escritos
- **Cuando** el Oyente termina de escribirlos
- **Entonces** ve "Será la primera pista de este álbum." y se le ofrece usar el 1

### Escenario 6: Sin álbum

- **Dado** que el campo "Álbum" está vacío
- **Cuando** el Oyente ve el formulario
- **Entonces** no hay texto de apoyo, lista, número libre ni aviso, y el número se puede escribir como hoy

### Escenario 7: Álbum con muchas pistas

- **Dado** que hay más de cinco pistas en la lista
- **Cuando** el Oyente ve el formulario
- **Entonces** se muestran las cinco primeras y "Ver las N pistas", que muestra todas

### Escenario 8: Formato no editable

- **Dado** que el formato del archivo no permite editar las etiquetas
- **Cuando** el Oyente abre "Editar información"
- **Entonces** el formulario se ve como hoy, sin texto de apoyo, lista, número libre ni aviso

---

## Reglas de Negocio

- **RN-01 [Mismo álbum]:** Dos pistas son del mismo álbum si coinciden el álbum **y** el artista, igual que en la biblioteca: con las mismas mayúsculas y tildes. A lo escrito se le quitan antes los espacios del principio y del final, como al guardar; los que traiga otro archivo sí cuentan. Las pistas del mismo álbum con otro artista no salen en la lista. Con el artista vacío, el álbum es el de las pistas sin artista.
- **RN-02 [Pistas que cuentan]:** Todas las del álbum que siguen en la biblioteca, también las no reproducibles y las que están sin definir, porque su archivo ya ocupa ese número.
- **RN-03 [Orden]:** Por número, después las que no tienen, y por título, sin distinguir mayúsculas. A igual número, las que no tienen título van primero, como dentro del álbum.
- **RN-04 [Número libre]:** Es el menor entre 1 y 999 que ninguna de las demás usa. Si faltan números en medio, se ofrece el primero que falta. Si no queda ninguno, no se ofrece.
- **RN-05 [El número lo decide el Oyente]:** Sonus nunca lo escribe por su cuenta: solo lo ofrece. Repetirlo está permitido y no renumera las demás pistas.
- **RN-06 [Qué se compara]:** El número escrito, sin ceros delante: "03" repite el 3. Un número no válido muestra su error de siempre, y no el aviso. El aviso solo existe para los números del 1 al 999, también si el archivo ya traía otro.
- **RN-07 [Al día]:** Si otra pista del álbum cambia o sale de la biblioteca con el formulario abierto, la lista se actualiza sin perder lo escrito.
- **RN-08 [Rapidez]:** La ayuda aparece en menos de 500 ms desde que se deja de escribir, y nunca frena la escritura.
- **RN-09 [Al guardar]:** No cambian las reglas para guardar (US-031, RN-05 y RN-12). Mientras se guarda, el botón del número libre y "Ver las N pistas" no responden.

---

## Interfaz

Boceto: [042.preview.txt](./042.preview.txt).

| Elemento | Detalle |
|---|---|
| Campo "Número de pista" | Debajo, si hay un álbum escrito, el texto "Su lugar en el álbum". Lo sustituye el error o el aviso, si lo hay |
| Aviso de número repetido | "Ya lo usa «{título}»". Si son varias, "Ya lo usan {N} pistas". No tiene aspecto de error: no impide guardar |
| Título de la lista | "Otras pistas de «{álbum}»" |
| Fila | "{número} · {título}". Sin número: "Sin número · {título}". Sin título: "Sin título" |
| Botón | "Usar el {N}". No se muestra si el campo ya tiene ese número |
| Ver todas | "Ver las {N} pistas", y después "Ver menos" |
| Álbum sin otras pistas | "Será la primera pista de este álbum." |

- **Lugar:** entre la fila de "Número de pista" y "Año", y "Tipo". Las filas solo informan: tocarlas no hace nada.
- **Carga:** al cambiar el álbum o el artista, la lista anterior sigue hasta que llega la nueva, pero sin aviso y con el botón desactivado, para no ofrecer un número equivocado. La lista nueva empieza plegada.
- **Error:** si no se puede leer la biblioteca, la ayuda no se muestra y el formulario funciona como hoy.
- **Lector de pantalla:** el aviso se anuncia al aparecer.
- **Giro:** se conserva si la lista estaba desplegada.

---

## Alcance y Continuidad

**Extiende:** "Editar información" (US-031).

**Fuera de alcance:**

- Etiquetas nuevas, como el disco, el compositor o el artista del álbum. Decisión del PO: bastan las actuales
- Renumerar o reordenar un álbum completo, o editar varias pistas a la vez
- Sugerir nombres de álbum o de artista al escribir
- Cambiar la agrupación de los álbumes: sigue siendo por nombre y artista

**Historias relacionadas:** US-010 y US-031, ya implementadas. US-041, pendiente, define la pestaña "Sin definir"; esta historia no depende de ella.

**Referencias:** EPIC-08, Release 1.2 | [RF-04] | [RNF-01] | CT-03, CT-07 | Invariantes 3 y 4 | `TRG-META-01`

---

## Qué existe hoy en el código

Revisión del 2026-12-28, sin ejecutar la aplicación.

| Capacidad | Estado | Trabajo en esta historia |
|---|---|---|
| Formulario (`EditTrackFields`, `EditTrackViewModel`) | Existe | Extender |
| Validar y normalizar el número (`TagRules`) | Existe | Reutilizar |
| Pistas de un álbum (`CatalogBrowseDao.browseAlbumTracks`) | Existe, por identificador del álbum. US-041 excluirá de ella las pistas sin definir | Construir una consulta propia por nombre y artista, que las incluya (RN-02) |
| Elegir el número libre y detectar repetidos | No existe | Construir, en el dominio |

**Avisos para el desarrollo:**

- El formulario lee las etiquetas del archivo, y la lista sale de la biblioteca. Pueden diferir si el archivo cambió y no se ha escaneado.
- La pista que se edita se excluye por su identificador, no por su título.

---

## Diferencias con los documentos técnicos

Hay que actualizar estos documentos al implementar:

| Documento | Qué dice | Qué fija esta historia |
|---|---|---|
| `interfaces_contract.md`, `TRG-META-01` | El formulario se llena con `MetadataEditor.load` | También observa las pistas del álbum escrito |
| `interfaces_contract.md`, `TRG-NAV-01` | Un álbum se consulta por su identificador y, desde US-041, sin las pistas sin definir | Esta consulta va aparte: por nombre y artista, y las incluye |
| `interfaces_contract.md` §4.1 | La espera al escribir solo se define para la búsqueda | También para esta consulta. Cuenta dentro de los 500 ms de la RN-08 |
| `architecture_blueprint.md`, casos de uso de edición y trazabilidad de [RF-04] | No recogen esta consulta | Añadirla |
| US-031, Interfaz y Alcance | "Número de pista" no lleva explicación, y no se sugieren valores | Lleva texto de apoyo, aviso y lista, y se ofrece el número libre. No se edita aquella historia |
| `README.md`, avance | — | Actualizarlo |
