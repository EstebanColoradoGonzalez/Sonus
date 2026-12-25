# Historia de Usuario

**Como** El Oyente,
**Quiero** elegir si Sonus se ve claro, oscuro o como mi teléfono,
**Para** usarlo con el aspecto que me resulte más cómodo, sin cambiar el resto del teléfono.

## Descripción

Hoy Sonus siempre sigue el tema del teléfono. Con esta historia, el Oyente elige el tema en una pantalla nueva, "Configuración", que se abre desde la biblioteca. El cambio se ve al momento en toda la aplicación y se conserva al cerrarla.

"Configuración" también da acceso a "Carpetas Fuente", que hasta ahora se abría directamente desde la biblioteca.

En esta historia, **tema elegido** es la opción guardada, y **tema visible** es el que se ve, claro u oscuro.

---

## Criterios de Aceptación

### Escenario 1: Elegir un tema

- **Dado** que el teléfono está en tema claro y el tema elegido es "Según el sistema"
- **Cuando** el Oyente abre "Configuración" y toca "Oscuro"
- **Entonces** toda la pantalla pasa a oscuro en menos de 500 ms, "Oscuro" queda marcada y no aparece ningún aviso

### Escenario 2: Tema visible según la opción

- **Dado** que el Oyente eligió una opción
- **Cuando** mira cualquier pantalla de Sonus
- **Entonces** el tema visible es:

| Tema elegido | Teléfono en claro | Teléfono en oscuro |
|---|---|---|
| Según el sistema | Claro | Oscuro |
| Claro | Claro | Claro |
| Oscuro | Oscuro | Oscuro |

### Escenario 3: El teléfono cambia de tema

- **Dado** que Sonus está abierto
- **Cuando** el teléfono cambia de tema, a mano o por horario
- **Entonces** con "Según el sistema", Sonus cambia también, sin reiniciarlo y en la misma pantalla. Con "Claro" u "Oscuro", no cambia

### Escenario 4: El tema se conserva

- **Dado** que el Oyente eligió "Oscuro" y el teléfono está en claro
- **Cuando** cierra Sonus por completo, o reinicia el teléfono, y lo abre de nuevo
- **Entonces** la primera pantalla de Sonus ya sale en oscuro, sin mostrarse antes en claro, y "Configuración" tiene marcada "Oscuro"

### Escenario 5: Primera vez

- **Dado** que el Oyente nunca ha elegido un tema, porque acaba de instalar Sonus o de actualizarlo
- **Cuando** abre "Configuración"
- **Entonces** está marcada "Según el sistema"

### Escenario 6: No se puede guardar

- **Dado** que el tema elegido es "Claro"
- **Cuando** el Oyente toca "Oscuro" y falla el guardado
- **Entonces** la pantalla sigue en claro, "Claro" sigue marcada y aparece el aviso "No se pudo guardar el tema. Inténtalo de nuevo". Puede volver a tocar "Oscuro"

### Escenario 7: Abrir "Configuración" y volver

- **Dado** que el Oyente está en la biblioteca, dentro de un álbum, con un orden elegido
- **Cuando** pulsa "Configuración" y después "Volver", o vuelve atrás
- **Entonces** regresa a la biblioteca como estaba: el mismo álbum y el mismo orden

### Escenario 8: Llegar a las carpetas

- **Dado** que el Oyente está en "Configuración"
- **Cuando** pulsa "Carpetas Fuente"
- **Entonces** se abre la pantalla de carpetas, que funciona como hasta ahora, y al volver regresa a "Configuración"

### Escenario 9: No afecta a la reproducción

- **Dado** que suena una pista
- **Cuando** el Oyente cambia de tema
- **Entonces** la pista sigue sonando sin cortes, y no cambian la posición, la cola ni los modos

---

## Reglas de Negocio

- **RN-01 [Tres opciones]:** "Según el sistema", "Claro" y "Oscuro". Siempre hay una elegida, y solo una. La inicial es "Según el sistema".
- **RN-02 [Alcance]:** El tema se aplica a todas las pantallas, menús, diálogos y avisos de Sonus, también a los de la primera configuración. No se aplica a lo que dibuja Android: el selector de carpetas, los permisos, el teclado, la notificación y la pantalla de bloqueo.
- **RN-03 [Barras del sistema]:** Los iconos de la barra de estado y de navegación se leen bien sobre el tema visible, aunque sea distinto al del teléfono.
- **RN-04 [Primero se guarda]:** El tema visible solo cambia cuando la elección queda guardada. No hay botón de guardar.
- **RN-05 [Toques seguidos]:** Si el Oyente toca varias opciones seguidas, queda guardada y visible la última que tocó. Si falla el guardado de alguna, aparece el aviso y queda la última que sí se guardó. Tocar la que ya está elegida no cambia nada ni muestra avisos, salvo en RN-07.
- **RN-06 [Arranque]:** Ninguna pantalla de Sonus se dibuja hasta conocer el tema elegido. La ventana de arranque de Android sigue el tema del teléfono, y puede no coincidir por un instante con el elegido.
- **RN-07 [Si no se puede leer]:** Si falla la lectura del tema guardado, Sonus abre con "Según el sistema", también marcada en "Configuración", sin aviso y sin cambiar lo guardado. En ese caso, tocar cualquier opción la guarda, también la marcada. No cubre un fallo de toda la base de datos, que ya hoy impide abrir Sonus.
- **RN-08 [Teléfonos sin tema oscuro]:** Si el teléfono no ofrece tema oscuro, "Según el sistema" se ve como Android indique, normalmente claro. "Claro" y "Oscuro" funcionan igual.
- **RN-09 [Colores]:** La preferencia solo decide entre claro y oscuro. Desde Android 12, los colores siguen saliendo del fondo de pantalla; antes, son los de Sonus.
- **RN-10 [Sin datos de comportamiento]:** Solo se guarda la opción elegida, no cuándo ni cuántas veces se cambió ([RNF-07] / Invariante 3).

---

## Interfaz

Boceto: [039.preview.txt](./039.preview.txt).

**Biblioteca:** el botón "Carpetas fuente" de la barra superior se reemplaza por "Configuración".

**Pantalla "Configuración":**

| Elemento | Detalle |
|---|---|
| Título | "Configuración", con "Volver" a la izquierda |
| Sección "Tema" | Las opciones "Según el sistema", "Claro" y "Oscuro", en ese orden, con la elegida marcada. Se puede tocar toda la fila |
| "Carpetas Fuente" | Abre la pantalla de carpetas |

- Es una pantalla principal, como la biblioteca y "Carpetas Fuente": muestra el mini-reproductor si hay sesión (US-023) y el aviso de escaneo la cubre (US-009).
- "Configurar carpetas", del aviso de escaneo, sigue abriendo la pantalla de carpetas directamente. Desde ahí, "Volver" regresa a la pantalla en la que se pulsó. Si se pulsó en la propia pantalla de carpetas, se queda en ella, y "Volver" lleva a la anterior.
- El lector de pantalla anuncia cada opción con su nombre y si está seleccionada.

**Estados:**

- **Carga:** la pantalla se abre en menos de 500 ms, ya con la opción marcada.
- **Vacío:** no aplica.
- **Error:** aviso "No se pudo guardar el tema. Inténtalo de nuevo".
- **Éxito:** sin aviso; el cambio se ve.
- **Giro de la pantalla:** conserva la pantalla, el tema y la opción marcada.

---

## Alcance y Continuidad

**Extiende:** el acceso a "Carpetas Fuente" (US-005 y US-006) y las pantallas con mini-reproductor (US-023).

**Fuera de alcance:**

- Elegir colores, negro puro o desactivar los del fondo de pantalla
- Cambiar de tema por horario desde Sonus
- Otros ajustes en "Configuración"
- El aspecto de la notificación y de la pantalla de bloqueo
- Cambiar cómo funciona "Carpetas Fuente"

**Historias relacionadas:** US-004, US-005, US-006, US-009 y US-023, ya implementadas.

**Referencias:** EPIC-07, Release 1.1 | Sin RF asociado | [RNF-01], [RNF-07] | CT-01, CT-02, CT-07, CT-08, CT-10 | SDD §3 (Configuración del Sistema), Invariante 3 | `TRG-CFG-01`

---

## Qué existe hoy en el código

Revisión del 2026-12-24, sin ejecutar la aplicación.

| Capacidad | Estado | Trabajo en esta historia |
|---|---|---|
| Opciones de tema (`ThemePreference`) | Existe | Reutilizar |
| Campo `AppSettings.themePreference`, con `SYSTEM` como valor inicial | Existe desde US-004, pero nadie lo lee ni lo cambia | Reutilizar: no hace falta migración |
| Leer, observar y guardar el tema (`SettingsDao`, `SettingsRepository`) | No existe. Solo gestionan la primera configuración | Construir |
| Orden `SettingsCommand.SetTheme` y `SetThemeUseCase` | Solo en los documentos | Construir |
| Error al guardar (`SettingsPersistenceFailed`) | Existe | Reutilizar |
| Temas claro y oscuro (`SonusTheme`) | Existen. Siempre siguen al teléfono | Pasarles el tema elegido |
| Iconos de las barras (`enableEdgeToEdge` en `MainActivity`) | Siguen al teléfono | Que sigan el tema visible |
| Ventana de arranque (`Theme.Sonus`) | Siempre clara | Que siga al teléfono |
| Espera en el arranque (`SonusAppViewModel`, `StartDestinationUiState.Loading`) | Existe. Mientras tanto se ve un fondo vacío, ya con tema | Esperar también el tema antes de dibujar ese fondo |
| Lectura de la configuración (`isOnboardingCompleted`) | No captura los fallos, y usa la misma fila que el tema | No cambia. El fallo al leer el tema se trata aparte (RN-07) |
| Pantalla "Configuración" | No existe. `:feature:settings` solo tiene la primera configuración y `SettingsSourceFoldersScreen` | Construir |
| Pantallas principales (`SonusRoute.isMain`) | Biblioteca y carpetas | Añadir "Configuración" |

**Aviso para el desarrollo:** en `:app`, `:core:ui` y los `:feature` no se encontraron colores fijos fuera de `ui/theme`, así que las pantallas deberían seguir el tema sin cambios. Falta comprobarlo a la vista.

---

## Diferencias con los documentos técnicos

Decisiones del PO del 2026-12-24. Hay que actualizar estos documentos al implementar:

| Documento | Qué dice | Qué fija esta historia |
|---|---|---|
| `interfaces_contract.md`, `TRG-CFG-01` | No prevé que falle el guardado | Si falla, no cambia el tema y se informa (Escenario 6) |
| `interfaces_contract.md` §3.2 | No incluye `ERR_SETTINGS_PERSISTENCE_FAILED`, que el código ya usa en `TRG-CFG-02` | Se añade. Al fijar el tema se informa al primer fallo |
| `architecture_blueprint.md`, `MiniPlayerBar` | Se ve en la biblioteca y en "Carpetas fuente" | También en "Configuración" |
| US-005 y US-006, Interfaz | "Carpetas Fuente" es una sección de "Configuración", con otro acceso desde la biblioteca | Es una pantalla propia a la que se llega desde "Configuración". La biblioteca ya no la abre directamente. No se editan aquellas historias |
| US-023 (RN-01), US-025 (RN-05), US-027 (RN-07) y US-029 (RN-08) | Enumeran las pantallas con mini-reproductor, el destino al tocar la notificación y dónde salen los avisos de reproducción, sin "Configuración" | "Configuración" se comporta como "Carpetas fuente" en esas reglas. No se editan aquellas historias |
