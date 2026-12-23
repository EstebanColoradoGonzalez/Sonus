# Planear e implementar una historia

Resultado: código y pruebas, `refinamiento.md`, `dev-record.md`, y la historia en `Lista para Revisión`.

Si la historia no existe o el usuario no la ha aprobado (`cambios.md`), dilo y detente: crearla es otra tarea.

## 1. Entender

1. Lee `historia.md` y `qa.md`. Si hay `especificacion.md` con algo más que el texto de ayuda, sus indicaciones prevalecen sobre los estándares.
2. Busca la función parecida más reciente. Lee el `refinamiento.md` y el `dev-record.md` de su historia, y todos sus archivos: código, Room, recursos, inyección y pruebas.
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

Resume el plan en pocas líneas, con las interpretaciones a confirmar, y **espera la aprobación** antes de escribir código. Si solo se pidió planear, termina al aprobarse el plan.

## 3. Implementar

1. Haz todas las tareas, con sus pruebas, y márcalas en `refinamiento.md`. No dejes tareas "manuales" que puedas hacer.
2. No toques código ajeno a la historia.
3. Al terminar el código, despacha en segundo plano un subagente `general-purpose`, sin nombre, que revise los estándares. Dale solo esto:
   - la lista de archivos cambiados (`git status --porcelain -uall`);
   - la ruta de `coding-standards.md`, para leerla completa, y la de `especificacion.md` si tiene indicaciones;
   - la tarea: solo lectura, sin compilar ni probar; reportar únicamente incumplimientos de una regla escrita, en líneas nuevas o cambiadas, con archivo, línea y sección.

   No le pases el plan ni tus conclusiones: su valor es que no comparte tu contexto.
4. Mientras tanto, ejecuta solo las pruebas nuevas y las afectadas. Si una sigue fallando tras dos intentos, explica la causa y pregunta.

## 4. Revisar una vez

Lee el diff completo y busca errores reales, casos límite, seguridad, duplicación y desvíos de la arquitectura. Suma los hallazgos del subagente; no cierres sin ellos, salvo que haya fallado, y en ese caso anótalo.

Corrige lo acotado. No hagas refactorizaciones amplias de código que ya existía. Lo que no se aplique queda en `dev-record.md` con su motivo.

## 5. Verificar

En `Sonus/`, con el JDK 17 (ver `CLAUDE.md`), en segundo plano y esperando a que termine:

```powershell
.\gradlew.bat check :app:assembleDebug
```

Si cambiaron las pruebas instrumentadas de un módulo, compílalas también, por ejemplo `:core:data:compileDebugAndroidTestKotlin`. Con algo en rojo, la historia no se cierra.

## 6. Cerrar

1. **`dev-record.md`:**
   - Completion Notes: qué se construyó, cobertura de QA (`N/total`, y los pendientes con su motivo), resultado de la verificación y **qué quedó sin probar**, sobre todo en dispositivo.
   - Cambios en comportamiento existente y avisos para otras historias, si hay.
   - File List: `Acción | Archivo | Descripción`.
   - Revisión del diff: `Hallazgo | Archivo | Resultado`. Indica qué debe revisar primero una persona: hallazgos sin aplicar, migraciones de datos y contratos modificados.
   - Problemas encontrados, solo si sirven a quien venga después.
2. **`index.md`:** `estado: "Lista para Revisión"`, y las fases Refinamiento y Desarrollo completadas.
3. **`cambios.md`:** una fila.
4. **`story_mapping_index.md`:** estado `Lista para Revisión`.
5. **`docs/architecture/`:** lo que indique "Diferencias con los documentos técnicos" y lo que haya cambiado el diseño.
6. **`README.md`:** el avance.

Resume el resultado y termina. No ofrezcas crear ni implementar otra historia.
