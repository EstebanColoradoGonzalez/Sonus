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
| Tras planear, y al terminar el código | `revisar.py US-NNN` | Líneas largas, clases con demasiadas funciones, funciones con demasiados parámetros, fases de las pruebas, miembros tras el `companion object`, `OperationResult` sin `when`, permiso `INTERNET`, y casos de QA que el plan no menciona. Tarda segundos |
| Durante la implementación | `verificar.py` | Formatea los módulos cambiados, compila la app y prueba lo afectado |
| Antes de cerrar | `verificar.py completo` | `check`, APK y compilación de las pruebas instrumentadas. Si pasa, deja constancia del código exacto que verificó |
| Antes de probar en el emulador | `verificar.py apk` | Genera los APK de la aplicación y de las pruebas instrumentadas. No ejecuta pruebas ni sustituye a `completo` |
| En el emulador | `emulador.py encender` | Lo arranca, espera, instala los APK del código actual y deja Sonus con datos vacíos |
| En el emulador | `emulador.py instrumentadas [ClaseTest …]` | Ejecuta las pruebas instrumentadas y separa los fallos ya conocidos |
| En el emulador | `emulador.py recorrer US-NNN guion.py` | Recorre los casos del guion, cada uno con la biblioteca recién sembrada. Sigue tras un fallo, y da la pantalla y una captura |
| En el emulador | `emulador.py medir US-NNN tocar` (o `genero`, `artista`, `recuperar`) | Tiempo hasta que suena, desde "Todo" o desde un género o un artista con todas las pistas, o hasta recuperar la sesión, con 6 y con 5000 pistas |
| En el emulador | `emulador.py apagar` | Apaga solo el que inició el script |
| Cerrar | `registro.py US-NNN` | Crea `dev-record.md` con lo que sabe el repositorio. Completa cada `<<…>>` |
| Cerrar | `cerrar.py US-NNN --nota "…"` | Actualiza `index.md`, el mapa, `cambios.md` y `README.md`. Con `--simular` no escribe |

## Reglas

- **Confía en el resultado:** el código de salida es 0 solo si todo pasó. No repitas Gradle a mano, ni filtres la salida con `head` o `grep`, ni releas el registro completo. Si el resumen no basta, busca en el registro que indica.
- **Lanza `verificar.py` en segundo plano.** Mientras corre, no edites código: el resultado no valdría y el script lo rechaza. Sí puedes escribir documentos.
- **Tarda entre 1 y 2 minutos (`rapido`), y entre 2 y 5 (`completo`, según lo que haya que recompilar).** Se detiene solo si pasa de 6 (`rapido`) o 10 (`completo`), y una prueba que no termina falla a los 60 s con su nombre. Si se detiene, busca la causa; no lo repitas ni subas el límite. Se niega con un emulador encendido, porque tarda el triple.
- **Antes de lanzarlo, deja `revisar.py` sin hallazgos:** tarda segundos y evita una ejecución perdida.
- **Corrige todos los fallos del resumen antes de repetir.** Una ejecución los muestra juntos.
- **`cerrar.py` se niega** si hay tareas sin marcar, huecos en `dev-record.md` o código sin verificar. Resuelve la causa; no edites los archivos a mano para evitarlo.
- **Lo que no hacen:** no juzgan el diseño, no prueban en un teléfono y no actualizan `docs/architecture/`.
- Si un script falla por un defecto propio, corrígelo aquí y registra el aprendizaje con `sonus-aprendizajes`.

## Guiones del emulador

Los ayudantes están en `scripts/movil.py`: `tap`, `tab`, `see`, `write`, `back`, `rotate`, `drag`, `playing`, `pause`, `saved`, `query`, `restart`, `screenshot`. La biblioteca pequeña está descrita en `SMALL`. Un guion solo declara casos:

```python
from movil import *

@case("QA-06 suena desde Todo")
def _():
    tap("Eco")
    expect(playing(), "no suena")
    expect(saved()["queue"] == [1, 2, 3, 4, 5, 6], saved())
```

- **No uses `sleep` ni ayudantes propios:** espera con `see` o `wait`. Si falta un ayudante, agrégalo a `movil.py`, para que sirva en la próxima historia.
- **`recorrer` y `medir` comparten 10 minutos por historia.** `--ampliar "motivo"` es solo para un fallo de Sonus a medio resolver, no para un guion que no funciona.
- Si cambia el esquema de la base, actualiza `fill_small`, `fill_large` e `insert_track`.
