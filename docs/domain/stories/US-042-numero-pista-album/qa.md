# Casos de Prueba — Historia #042: Elegir el número de pista viendo los que ya usa el álbum

**Historia:** [historia.md](./historia.md)

## Datos base

Artista Pink Floyd, álbum "The Wall". Todas son MP3 y de música, salvo lo indicado:

- P1 "In the Flesh?", número 1. P2 "Hey You", número 2. P3 "Vera", número 4, sin definir. P4 "Mother", sin número.
- P5 "Comfortably Numb", sin número: es la que se edita.
- P6 "The Wall en vivo", álbum "The Wall", artista Roger Waters, número 3.
- P7 "Dogs", álbum "Animals", artista Pink Floyd, número 1.

## Matriz

| Criterio / Regla | Casos |
|---|---|
| Escenario 1 | QA-01, QA-18 |
| Escenario 2 | QA-02 |
| Escenario 3 | QA-03 |
| Escenario 4 | QA-04, QA-17 |
| Escenario 5 | QA-05 |
| Escenario 6 | QA-06 |
| Escenario 7 | QA-07 |
| Escenario 8 | QA-08 |
| RN-01 | QA-01, QA-09 |
| RN-02 | QA-01, QA-10 |
| RN-03 | QA-01 |
| RN-04 | QA-02, QA-11 |
| RN-05 | QA-02, QA-03, QA-04 |
| RN-06 | QA-12 |
| RN-07 | QA-13 |
| RN-08 | QA-14 |
| RN-09 | QA-15 |
| Interfaz: lector y giro | QA-16 |

## Casos

### QA-01: Lista del álbum

- **Tipo:** Positivo
- **Prioridad:** Alta
- **Cubre:** Escenario 1, RN-01, RN-02, RN-03
- **Pasos:** Abrir "Editar información" de P5.
- **Resultado esperado:** Bajo "Otras pistas de «The Wall»": "1 · In the Flesh?", "2 · Hey You", "4 · Vera" y "Sin número · Mother". No están P5, P6 ni P7. El campo dice "Su lugar en el álbum".

### QA-02: Usar el número libre

- **Tipo:** Positivo
- **Prioridad:** Alta
- **Cubre:** Escenario 2, RN-04, RN-05
- **Pasos:** En P5, pulsar "Usar el 3". Volver atrás y descartar. Repetirlo y guardar.
- **Resultado esperado:** El campo pasa a 3 y el botón desaparece. Al descartar, P5 sigue sin número. Al guardar, tiene el 3, y las demás no cambian.

### QA-03: Número repetido

- **Tipo:** Negativo
- **Prioridad:** Alta
- **Cubre:** Escenario 3, RN-05
- **Pasos:** a) En P5, escribir 2. b) Guardar y abrirla otra vez. c) Abrir P1 y escribir 2.
- **Resultado esperado:** a) "Ya lo usa «Hey You»", y "Guardar" está activo. b) El aviso aparece al abrir. c) "Ya lo usan 2 pistas".

### QA-04: Cambiar de álbum

- **Tipo:** Positivo
- **Prioridad:** Alta
- **Cubre:** Escenario 4, RN-05
- **Pasos:** En P5, escribir 1 y cambiar el álbum a "Animals". Volver a "The Wall" y cambiar el artista a "Roger Waters".
- **Resultado esperado:** Con "Animals": "1 · Dogs", "Ya lo usa «Dogs»" y "Usar el 2". Con Roger Waters: "3 · The Wall en vivo", sin aviso. El campo sigue en 1.

### QA-05: Álbum nuevo

- **Tipo:** Positivo
- **Prioridad:** Alta
- **Cubre:** Escenario 5
- **Pasos:** En P5, escribir el álbum "Mis favoritas" y pulsar "Usar el 1". Guardar. Abrir P2 y escribir el mismo álbum.
- **Resultado esperado:** En P5, "Será la primera pista de este álbum." En P2, la lista tiene "1 · Comfortably Numb" y no hay botón, porque el campo ya tiene el 2, que es el libre.

### QA-06: Sin álbum

- **Tipo:** Borde
- **Prioridad:** Media
- **Cubre:** Escenario 6
- **Pasos:** En P5, dejar "Álbum" vacío y después solo con espacios. Escribir 1.
- **Resultado esperado:** No hay texto de apoyo, lista, botón ni aviso, y se puede guardar.

### QA-07: Muchas pistas

- **Tipo:** Borde
- **Prioridad:** Media
- **Cubre:** Escenario 7
- **Datos de prueba:** Un álbum con 5 pistas más la editada, y otro con 12 más la editada, numeradas desde 1. La editada no tiene número.
- **Pasos:** Abrir la editada en cada uno. En el segundo, pulsar "Ver las 12 pistas" y "Ver menos".
- **Resultado esperado:** En el primero se ven las 5, sin "Ver las…". En el segundo, 5, luego 12 y otra vez 5. Se ofrece "Usar el 6" y "Usar el 13".

### QA-08: Formato no editable

- **Tipo:** Negativo
- **Prioridad:** Media
- **Cubre:** Escenario 8
- **Datos de prueba:** Solo para este caso, una pista Opus en "The Wall" de Pink Floyd.
- **Pasos:** Abrirla.
- **Resultado esperado:** Se ve el mensaje de formato no editable de US-031, y no hay texto de apoyo, lista, botón ni aviso.

### QA-09: Qué es el mismo álbum

- **Tipo:** Borde
- **Prioridad:** Media
- **Cubre:** RN-01
- **Pasos:** En P5, escribir el álbum "  The Wall  ", luego "the wall", y luego "The Wall" con el artista vacío. Repetir el último con una pista P8 "Demo", número 5, de "The Wall" y sin artista. Añadir una P9 de Pink Floyd cuyo archivo dice "The Wall " con un espacio al final, y abrir P5.
- **Resultado esperado:** Con espacios se ve la lista de QA-01. En los otros dos casos, "Será la primera pista de este álbum." Con P8, la lista tiene "5 · Demo". P9 no está en la lista de P5.

### QA-10: Pistas no reproducibles y ausentes

- **Tipo:** Borde
- **Prioridad:** Media
- **Cubre:** RN-02
- **Pasos:** Marcar P2 como no reproducible y P1 como ausente. Abrir P5.
- **Resultado esperado:** P2 está en la lista y P1 no. Se ofrece "Usar el 1".

### QA-11: Límites del número libre

- **Tipo:** Borde
- **Prioridad:** Baja
- **Cubre:** RN-04
- **Datos de prueba:** a) Las demás usan 0 y 1000, y la que se edita trae 0. b) Usan del 1 al 999.
- **Pasos:** Abrir la pista que se edita.
- **Resultado esperado:** a) "Usar el 1", sin aviso. b) No hay botón.

### QA-12: Formas de escribir el número

- **Tipo:** Borde
- **Prioridad:** Media
- **Cubre:** RN-06
- **Pasos:** En P5, escribir "02", "0" y "1000".
- **Resultado esperado:** "02": "Ya lo usa «Hey You»". Los otros dos: "Escribe un número del 1 al 999", sin aviso.

### QA-13: La biblioteca cambia

- **Tipo:** Integración
- **Prioridad:** Baja
- **Cubre:** RN-07
- **Pasos:** Prueba automática: con P5 abierta y un título a medio escribir, cambiar en la base de datos el número de P3 a 3, y después quitar P2.
- **Resultado esperado:** Primero, "3 · Vera" y "Usar el 4". Después, P2 sale de la lista y se ofrece "Usar el 2". El título sigue como se dejó.

### QA-14: Rapidez

- **Tipo:** Borde
- **Prioridad:** Media
- **Cubre:** RN-08
- **Datos de prueba:** Biblioteca de 5000 pistas, en un teléfono real.
- **Pasos:** Grabar la pantalla y escribir deprisa un álbum que existe, y después su artista. Contar los fotogramas.
- **Resultado esperado:** Cada letra aparece en menos de 100 ms, y la lista, en menos de 500 ms desde la última.

### QA-15: Mientras se guarda

- **Tipo:** Estado UI
- **Prioridad:** Baja
- **Cubre:** RN-09
- **Pasos:** Con el álbum de 12 pistas de QA-07 y un archivo grande, cambiar el título, guardar y tocar "Usar el 13" y "Ver las 12 pistas" antes de que termine.
- **Resultado esperado:** No hacen nada, y se guarda lo que había al pulsar "Guardar".

### QA-16: Lector de pantalla y giro

- **Tipo:** Estado UI
- **Prioridad:** Baja
- **Cubre:** Interfaz
- **Pasos:** Con el lector activo, escribir 2 en P5. Con la lista de 12 pistas de QA-07 desplegada, girar el teléfono y después cambiar el álbum.
- **Resultado esperado:** El lector anuncia "Ya lo usa «Hey You»". La lista sigue desplegada al girar, y empieza plegada al cambiar el álbum.

### QA-17: Mientras llega la lista nueva

- **Tipo:** Estado UI
- **Prioridad:** Media
- **Cubre:** Escenario 4, Interfaz
- **Pasos:** Prueba automática: con P5 y el número 2, cambiar el álbum a "Animals" con la consulta retenida, y soltarla.
- **Resultado esperado:** Con la consulta retenida se ve la lista anterior, sin aviso y con el botón desactivado. Al soltarla, "1 · Dogs", con el botón oculto porque el campo ya tiene el 2.

### QA-18: Filas y fallo de lectura

- **Tipo:** Borde
- **Prioridad:** Baja
- **Cubre:** Escenario 1, Interfaz
- **Datos de prueba:** a) Una pista más en "The Wall", con número 5 y sin título. b) La consulta de la biblioteca falla.
- **Pasos:** Abrir P5. En a), tocar una fila.
- **Resultado esperado:** a) "5 · Sin título", y tocar la fila no hace nada. b) No hay ayuda, y se puede editar y guardar.
