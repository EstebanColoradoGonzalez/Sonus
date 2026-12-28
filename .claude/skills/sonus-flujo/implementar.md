# Planear e implementar una historia

Resultado: código y pruebas, `refinamiento.md`, `dev-record.md`, y la historia en `Lista para Revisión`.

Si la historia no existe o el usuario no la ha aprobado (`cambios.md`), dilo y detente: crearla es otra tarea.

Los pasos mecánicos los hacen los scripts del skill `sonus-herramientas`: cárgalo al empezar y no los repitas a mano. **Cada vez que algo falle y entiendas la causa, sigue el skill `sonus-aprendizajes`** antes de continuar.

## 1. Entender

1. Ejecuta `contexto.py US-NNN` y `aprendizajes.py ver`. Lee `historia.md` y `qa.md`. Si hay `especificacion.md` con algo más que el texto de ayuda, sus indicaciones prevalecen sobre los estándares.
2. `contexto.py` propone como análoga la última historia implementada; si otra se parece más, indícala con `--analoga`. Lee su `refinamiento.md` y su `dev-record.md`, su código con `--lote`, y las pruebas que vayas a ampliar o imitar.
3. De `docs/architecture/coding-standards.md`, lee §2 (nombres), §4 (arquitectura) y §5 (pruebas), y §3 si vas a crear archivos. **El estándar manda sobre el código existente.**
4. Busca por concepto lo que ya existe y se puede reutilizar. Ignora `Sonus/core/domain/bin/`.

## 2. Planear

Escribe `refinamiento.md`:

- **Función análoga:** ruta e historia.
- **Decisiones de diseño:** solo las que no son evidentes, con su porqué.
- **Interpretaciones a confirmar:** lo que la historia no resuelve.
- **Reutilización:** `Componente | Se reutiliza o se crea | Motivo`. Lo que usen dos tareas se crea una vez.
- **Estándares aplicables:** `Regla | Sección | Aplica a`, solo los de esta historia.
- **Tareas:** `- [ ] T1: qué — ruta (cubre: QA-NN)`, incluidas las pruebas y los documentos de arquitectura.
- **Lo que no se puede automatizar**, con el motivo. Todo caso de prioridad Alta tiene prueba o aparece aquí.

No agregues dependencias salvo que la historia las exija; si hace falta una, dilo en el plan.

Ejecuta `revisar.py US-NNN`, que avisa de los casos de QA que falten en el plan.

Resume el plan en pocas líneas, con las interpretaciones a confirmar, y **espera la aprobación** antes de escribir código. Si solo se pidió planear, termina al aprobarse el plan.

## 3. Implementar

1. Haz todas las tareas, con sus pruebas, y márcalas en `refinamiento.md`. No dejes tareas "manuales" que puedas hacer.
2. No toques código ajeno a la historia.
3. Al terminar el código, ejecuta `revisar.py US-NNN` y `verificar.py`, y corrige lo que encuentren. Si una prueba sigue fallando tras dos intentos, explica la causa y pregunta.
4. Con eso en verde, despacha en segundo plano un subagente `general-purpose`, sin nombre, que revise los estándares. Dale solo esto:
   - la lista de archivos cambiados (`git status --porcelain -uall`, sin `Sonus/core/domain/bin/`);
   - la ruta de `coding-standards.md`, para leerla completa, y la de `especificacion.md` si tiene indicaciones;
   - la tarea: solo lectura, sin compilar ni probar; reportar únicamente incumplimientos de una regla escrita, en líneas nuevas o cambiadas, con archivo, línea y sección.

   No le pases el plan ni tus conclusiones: su valor es que no comparte tu contexto.

## 4. Revisar una vez

Mientras trabaja el subagente, lee el diff completo y busca errores reales, casos límite, seguridad, duplicación y desvíos de la arquitectura. Suma los hallazgos del subagente; no cierres sin ellos, salvo que haya fallado, y en ese caso anótalo.

Corrige lo acotado. No hagas refactorizaciones amplias de código que ya existía. Lo que no se aplique queda en `dev-record.md` con su motivo.

## 5. Probar en el emulador, solo si aporta

**Hazlo una vez, con el código ya corregido, y solo para lo que las pruebas de la JVM no pueden comprobar:** navegación, ciclo de vida, motor real, lo que dibuja Android, y las pruebas instrumentadas si cambió `:core:data`. Sáltalo si la historia no toca nada de eso, y di que lo saltaste.

1. Elige los casos: primero los de prioridad Alta que quedaron en "Lo que no se puede automatizar". No recorras los que ya tienen prueba.
2. `verificar.py apk`, `emulador.py encender`, `emulador.py instrumentadas` y `aprendizajes.py ver emulador`.
3. Escribe un guion corto en el scratchpad con los ayudantes de `movil.py`, y pásalo con `emulador.py recorrer US-NNN guion.py`. No escribas ayudantes propios: si falta uno, agrégalo a `movil.py`.
4. **Tope: 10 minutos por historia**, que cuenta el script. Lo que no quepa queda en `dev-record.md` como pendiente de probar en un teléfono, y eso no impide cerrar.
5. **Si falla el guion y no Sonus,** corrígelo una vez. Si vuelve a fallar, deja el caso como pendiente.
6. **Si falla Sonus,** corrígelo y repite solo los casos afectados.
7. `emulador.py apagar`.

**Tiempos:** mide solo si una regla de la historia pone un límite, con `emulador.py medir`: una vez y, si hay que optimizar, otra al terminar. Compara 6 con 5000 pistas: si tardan parecido, no hay nada que optimizar. El límite absoluto lo confirma el usuario en su teléfono.

## 6. Verificar

`verificar.py completo`, en segundo plano y con el emulador apagado. Es la última comprobación: ejecútala una sola vez, cuando ya no vayas a cambiar código. Mientras corre no edites código; adelanta los documentos de `docs/architecture/`: lo que indique "Diferencias con los documentos técnicos" y lo que haya cambiado el diseño. Con algo en rojo, la historia no se cierra.

## 7. Cerrar

1. **`registro.py US-NNN`** crea `dev-record.md`. Completa sus huecos: qué se construyó, los casos de QA pendientes con su motivo, **qué quedó sin probar**, sobre todo en dispositivo, los cambios en comportamiento existente, la descripción de cada grupo de archivos y los hallazgos de la revisión. Indica qué debe revisar primero una persona: hallazgos sin aplicar, migraciones de datos y contratos modificados.
2. **Aprendizajes:** haz el repaso de cierre del skill `sonus-aprendizajes`. Si cambias código, vuelve a verificar.
3. **`cerrar.py US-NNN --nota "…"`** actualiza `index.md`, `cambios.md`, el mapa y el avance de `README.md`. Revisa a mano el resto del texto de `README.md`, si la historia lo deja desactualizado.

Resume el resultado y termina. No ofrezcas crear ni implementar otra historia.
