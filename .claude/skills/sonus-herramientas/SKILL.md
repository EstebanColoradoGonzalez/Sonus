---
name: sonus-herramientas
description: Scripts de Sonus para los pasos mecánicos de una historia - reunir el contexto, formatear, compilar, probar, revisar estándares, crear el dev-record y cerrar la historia. Úsalo siempre que haya que compilar, ejecutar pruebas, ktlint, detekt o lint, o verificar el proyecto, en lugar de llamar a Gradle a mano, y al planear, implementar o cerrar una historia US-NNN.
---

# Herramientas de Sonus

Ejecútalas desde la raíz del repositorio. Solo necesitan Python 3.10 o posterior; `verificar.py` busca el JDK 17 por su cuenta.

```bash
python .claude/skills/sonus-herramientas/scripts/<script>.py
```

| Momento | Comando | Qué hace |
|---|---|---|
| Entender | `contexto.py US-NNN` | Estado, aprobación y archivos de la historia, y el código de la última implementada. Con `--analoga US-NNN` elige otra |
| Entender | `contexto.py US-NNN --lote 1` | Imprime ese código, sin imports, en lotes que caben en una llamada. Pide todos los lotes que necesites en paralelo |
| Tras planear, y al terminar el código | `revisar.py US-NNN` | Líneas largas, fases de las pruebas, miembros tras el `companion object`, `OperationResult` sin `when`, permiso `INTERNET`, y casos de QA que el plan no menciona. Tarda segundos |
| Durante la implementación | `verificar.py` | Formatea los módulos cambiados, compila la app y prueba lo afectado |
| Antes de cerrar | `verificar.py completo` | `check`, APK y compilación de las pruebas instrumentadas. Si pasa, deja constancia del código exacto que verificó |
| Antes de probar en el emulador | `verificar.py apk` | Genera los APK de la aplicación y de las pruebas instrumentadas, y muestra su fecha. No ejecuta pruebas ni sustituye a `completo` |
| Cerrar | `registro.py US-NNN` | Crea `dev-record.md` con lo que sabe el repositorio. Completa cada `<<…>>` |
| Cerrar | `cerrar.py US-NNN --nota "…"` | Actualiza `index.md`, el mapa, `cambios.md` y `README.md`. Con `--simular` no escribe |

## Reglas

- **Confía en el resultado:** el código de salida es 0 solo si todo pasó. No repitas Gradle a mano, ni filtres la salida con `head` o `grep`, ni releas el registro completo. Si el resumen no basta, busca en el registro que indica.
- **Lanza `verificar.py` en segundo plano.** Mientras corre, no edites código: el resultado no valdría y el script lo rechaza. Sí puedes escribir documentos.
- **Tarda entre 1 y 2 minutos (`rapido`), y entre 2 y 6 (`completo`, según lo que haya que recompilar).** Se detiene solo si pasa de 6 (`rapido`) o 10 (`completo`), y una prueba que no termina falla a los 60 s con su nombre. Si se detiene, busca la causa; no lo repitas ni subas el límite. No lo ejecutes con el emulador encendido: tarda el triple.
- **Antes de lanzarlo, deja `revisar.py` sin hallazgos:** tarda segundos y evita una ejecución perdida.
- **Corrige todos los fallos del resumen antes de repetir.** Una ejecución los muestra juntos.
- **`cerrar.py` se niega** si hay tareas sin marcar, huecos en `dev-record.md` o código sin verificar. Resuelve la causa; no edites los archivos a mano para evitarlo.
- **Lo que no hacen:** no juzgan el diseño, no ejecutan pruebas instrumentadas ni prueban en un dispositivo, y no actualizan `docs/architecture/`.
- Si un script falla por un defecto propio, corrígelo aquí y registra el aprendizaje con `sonus-aprendizajes`.
