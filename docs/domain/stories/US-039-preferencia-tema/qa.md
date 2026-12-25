# Casos de Prueba — Historia #039: Fijar la preferencia de tema visual

**Historia:** [historia.md](./historia.md)

## Datos base

- Teléfono con Android 12 o superior, en tema claro, sin cambio de tema por horario.
- Primera configuración terminada, una carpeta fuente y un álbum con tres pistas de música.
- Tema elegido "Según el sistema", sin sesión de reproducción y sin escaneo, salvo que el caso diga otra cosa.
- **Elegir X:** en la biblioteca, pulsar "Configuración" y tocar la opción X.

## Matriz

| Criterio / Regla | Casos |
|---|---|
| Escenario 1 | QA-01 |
| Escenario 2 | QA-02 |
| Escenario 3 | QA-03 |
| Escenario 4 | QA-04 |
| Escenario 5 | QA-05 |
| Escenario 6 | QA-06 |
| Escenario 7 | QA-07 |
| Escenario 8 | QA-08 |
| Escenario 9 | QA-09 |
| RN-01 | QA-01, QA-05 |
| RN-02 | QA-10 |
| RN-03 | QA-02 |
| RN-04 | QA-06 |
| RN-05 | QA-11 |
| RN-06 | QA-04 |
| RN-07 | QA-12 |
| RN-08 | QA-13 |
| RN-09 | QA-14 |
| RN-10 | QA-15 |
| Interfaz: mini-reproductor, notificación y avisos | QA-16 |
| Interfaz: aviso de escaneo | QA-19 |
| Interfaz: carga | QA-01 |
| Interfaz: lector de pantalla | QA-17 |
| Interfaz: giro de la pantalla | QA-18 |

## Casos

### QA-01: Elegir un tema

- **Tipo:** Positivo
- **Prioridad:** Alta
- **Cubre:** Escenario 1, RN-01, Interfaz (carga)
- **Pasos:** Grabando la pantalla, elegir "Oscuro", tocando el texto de la fila y no el círculo. Medir en la grabación desde cada toque hasta el cambio.
- **Resultado esperado:** "Configuración" se abre en menos de 500 ms, ya con "Según el sistema" marcada. Tras tocar "Oscuro", la pantalla pasa a oscuro en menos de 500 ms. Solo "Oscuro" queda marcada y no hay aviso.

### QA-02: Tema visible y barras del sistema

- **Tipo:** Positivo
- **Prioridad:** Alta
- **Cubre:** Escenario 2, RN-03
- **Pasos:** Probar las seis combinaciones de las tres opciones con el teléfono en claro y en oscuro.
- **Resultado esperado:** El tema visible es el de la tabla del Escenario 2. En las seis, los iconos de las barras de estado y de navegación contrastan con el fondo.

### QA-03: El teléfono cambia de tema

- **Tipo:** Integración
- **Prioridad:** Alta
- **Cubre:** Escenario 3
- **Pasos:** Con cada opción elegida y un álbum abierto, cambiar el tema del teléfono desde los ajustes rápidos, en los dos sentidos. Con "Según el sistema", repetir con un cambio programado por horario mientras Sonus está abierto.
- **Resultado esperado:** Con "Según el sistema", Sonus cambia y sigue en el mismo álbum. Con "Claro" y "Oscuro", no cambia nada, tampoco los iconos de las barras.

### QA-04: El tema se conserva al abrir

- **Tipo:** Integración
- **Prioridad:** Alta
- **Cubre:** Escenario 4, RN-06
- **Pasos:** Elegir "Oscuro", forzar el cierre de Sonus y abrirlo, grabando la pantalla. Repetir tras reiniciar el teléfono. Repetir con "Claro" y el teléfono en oscuro. Repetir con "Según el sistema" y el teléfono en oscuro.
- **Resultado esperado:** En la grabación, la ventana de arranque de Android sigue el tema del teléfono y todas las pantallas de Sonus, incluido el fondo vacío inicial, salen en el tema elegido. "Configuración" tiene marcada la opción correcta.

### QA-05: Primera vez

- **Tipo:** Positivo
- **Prioridad:** Media
- **Cubre:** Escenario 5, RN-01
- **Pasos:** Abrir "Configuración" en una instalación nueva. Repetir tras actualizar desde la versión anterior.
- **Resultado esperado:** En los dos casos está marcada "Según el sistema". Al actualizar se conservan la biblioteca y las carpetas.

### QA-06: No se puede guardar

- **Tipo:** Negativo
- **Prioridad:** Alta
- **Cubre:** Escenario 6, RN-04
- **Datos de prueba:** tema elegido "Claro"; fallo de guardado simulado en una prueba automatizada, con un almacenamiento que falla.
- **Pasos:** Tocar "Oscuro". Quitar el fallo y volver a tocar "Oscuro".
- **Resultado esperado:** La primera vez, la pantalla no pasa a oscuro en ningún momento, "Claro" sigue marcada y aparece "No se pudo guardar el tema. Inténtalo de nuevo". La segunda, cambia a oscuro sin aviso.

### QA-07: Volver a la biblioteca

- **Tipo:** Positivo
- **Prioridad:** Media
- **Cubre:** Escenario 7
- **Pasos:** Abrir el álbum, cambiar el orden, pulsar "Configuración" y "Volver". Repetir con el gesto de atrás, y repetir eligiendo otro tema antes de volver.
- **Resultado esperado:** Siempre regresa al mismo álbum, con el mismo orden.

### QA-08: Llegar a las carpetas

- **Tipo:** Positivo
- **Prioridad:** Alta
- **Cubre:** Escenario 8
- **Pasos:** En "Configuración", pulsar "Carpetas Fuente". Agregar una carpeta, quitarla y volver.
- **Resultado esperado:** Las carpetas se agregan y se quitan como antes. Al volver se llega a "Configuración", y otra vez, a la biblioteca. En la biblioteca ya no está el botón "Carpetas fuente".

### QA-09: Cambiar de tema mientras suena

- **Tipo:** Integración
- **Prioridad:** Alta
- **Cubre:** Escenario 9
- **Datos de prueba:** el álbum sonando, con aleatorio y repetición activados.
- **Pasos:** Elegir las tres opciones, una tras otra. Con "Según el sistema", cambiar también el tema del teléfono.
- **Resultado esperado:** El sonido no se corta. No cambian la pista, la cola ni los modos, y la posición sigue avanzando.

### QA-10: Todas las pantallas siguen el tema

- **Tipo:** Estado UI
- **Prioridad:** Alta
- **Cubre:** RN-02
- **Datos de prueba:** "Oscuro" con el teléfono en claro, y "Claro" con el teléfono en oscuro. Para la primera configuración, el tema guardado se fija en la base de datos.
- **Pasos:** Recorrer la primera configuración, la biblioteca, las búsquedas, el menú "⋮", los diálogos de playlist y de eliminar, la edición, el mini-reproductor, el reproductor, "Cola", "Configuración", "Carpetas Fuente", el aviso de escaneo y un aviso breve.
- **Resultado esperado:** Todo sale en el tema elegido y los textos se leen bien. El selector de carpetas, los permisos, el teclado, la notificación y la pantalla de bloqueo siguen a Android.

### QA-11: Toques seguidos y repetidos

- **Tipo:** Borde
- **Prioridad:** Media
- **Cubre:** RN-05
- **Pasos:** Tocar rápido "Oscuro", "Claro" y "Oscuro". Cerrar y abrir Sonus. Tocar "Oscuro" otra vez. Después, en una prueba automatizada y desde "Según el sistema", tocar "Oscuro" y "Claro", con fallo solo en el segundo guardado.
- **Resultado esperado:** Queda "Oscuro" visible y marcada, también al abrir de nuevo. El último toque no cambia nada ni muestra avisos. En la prueba con fallo queda "Oscuro" y aparece "No se pudo guardar el tema. Inténtalo de nuevo".

### QA-12: No se puede leer el tema

- **Tipo:** Negativo
- **Prioridad:** Media
- **Cubre:** RN-07
- **Datos de prueba:** "Oscuro" guardado, teléfono en claro y fallo solo al leer el tema, simulado en una prueba automatizada.
- **Pasos:** Abrir Sonus y "Configuración". Cerrarlo, quitar el fallo y abrirlo de nuevo. Repetir, tocando "Según el sistema" antes de cerrarlo.
- **Resultado esperado:** Con el fallo se abre en claro, con "Según el sistema" marcada, sin aviso ni cierre inesperado. Al abrirlo de nuevo sale en oscuro. En la repetición, sale en claro, con "Según el sistema" guardada.

### QA-13: Teléfono sin tema oscuro

- **Tipo:** Borde
- **Prioridad:** Media
- **Cubre:** RN-08
- **Datos de prueba:** Android 8.
- **Pasos:** Elegir las tres opciones.
- **Resultado esperado:** "Según el sistema" y "Claro" se ven claras; "Oscuro", oscura. Los iconos de las barras se leen bien en las tres.

### QA-14: Colores

- **Tipo:** Estado UI
- **Prioridad:** Baja
- **Cubre:** RN-09
- **Pasos:** En Android 12 o superior, cambiar el fondo de pantalla por uno de otro color y ver Sonus en "Claro" y en "Oscuro". Repetir en Android 11.
- **Resultado esperado:** En Android 12 o superior, los dos temas toman los colores del fondo de pantalla. En Android 11 usan los de Sonus.

### QA-15: Qué se guarda

- **Tipo:** Negativo
- **Prioridad:** Media
- **Cubre:** RN-10
- **Pasos:** Cambiar de tema cinco veces y revisar la base de datos.
- **Resultado esperado:** Solo cambia la opción guardada en la configuración. No hay fechas, conteos ni historial.

### QA-16: Mini-reproductor, notificación y avisos

- **Tipo:** Integración
- **Prioridad:** Media
- **Cubre:** Interfaz (pantalla principal)
- **Datos de prueba:** el álbum sonando, con el archivo de la segunda pista dañado.
- **Pasos:** Abrir "Configuración", tocar el mini-reproductor y volver. Tocar la notificación de reproducción y volver. Pulsar siguiente en el mini-reproductor.
- **Resultado esperado:** El mini-reproductor se ve en "Configuración". Él y la notificación abren el reproductor, y al volver se llega a "Configuración". Al saltar la pista dañada, el aviso de pista omitida (US-029) se ve en "Configuración", sobre el mini-reproductor.

### QA-17: Lector de pantalla

- **Tipo:** Estado UI
- **Prioridad:** Media
- **Cubre:** Interfaz (accesibilidad)
- **Pasos:** Con TalkBack, recorrer "Configuración" y elegir "Claro" con doble toque.
- **Resultado esperado:** Cada fila se anuncia una sola vez, con su nombre y si está seleccionada. "Claro" pasa a anunciarse como seleccionada.

### QA-18: Giro de la pantalla

- **Tipo:** Borde
- **Prioridad:** Baja
- **Cubre:** Interfaz (giro)
- **Pasos:** Elegir "Oscuro" y girar el teléfono en "Configuración".
- **Resultado esperado:** Sigue en "Configuración", en oscuro y con "Oscuro" marcada. En horizontal se llega a todas las opciones, desplazando si hace falta.

### QA-19: Aviso de escaneo

- **Tipo:** Integración
- **Prioridad:** Media
- **Cubre:** Interfaz (aviso de escaneo)
- **Datos de prueba:** permiso de la carpeta fuente revocado.
- **Pasos:** En "Configuración" > "Carpetas Fuente", pulsar "Re-escanear biblioteca". En el aviso, pulsar "Configurar carpetas" y después "Volver". Repetir el escaneo y, con el aviso a la vista, usar el gesto de atrás de Android para llegar a "Configuración"; ahí, pulsar "Configurar carpetas" y "Volver".
- **Resultado esperado:** La primera vez se queda en "Carpetas Fuente", y "Volver" lleva a "Configuración". La segunda, el aviso cubre "Configuración", el botón abre las carpetas y "Volver" regresa a "Configuración".
