---
name: sonus-aprendizajes
description: Registro de errores ya cometidos al implementar Sonus y de la regla que los evita. Úsalo antes de planear o implementar una historia para consultar los aprendizajes, y cada vez que algo falle y se entienda la causa - una compilación, una prueba, detekt, un comando, un hallazgo de revisión o una corrección del usuario - para registrarlo y que no se repita.
---

# Aprendizajes de Sonus

Los datos están en `aprendizajes.md`. Úsalos con el script, desde la raíz del repositorio:

```bash
A=.claude/skills/sonus-aprendizajes/scripts/aprendizajes.py
python $A ver                      # lo que ningún script detecta, sin el emulador; o por área: ver pruebas motor
python $A ver --todo               # todos, con su error y lo que los detecta
python $A buscar "companion"
python $A agregar --area pruebas --error "qué pasó" --regla "qué hacer" --control "qué lo detecta"
python $A repetir A-009            # el mismo error volvió a ocurrir
python $A quitar A-009 --motivo "ya lo hace movil.py"
```

Áreas: `entorno`, `emulador`, `gradle`, `dominio`, `datos`, `motor`, `pantalla`, `pruebas`, `documentos`.

## Antes de planear

Ejecuta `ver` y aplica las reglas al plan y al código: solo muestra las que dependen de que alguien las recuerde. Antes de probar en el emulador, ejecuta `ver emulador`.

## Cuando algo falla

1. Corrige el error y entiende su causa. Sin causa confirmada no hay aprendizaje.
2. Decide si se registra. **Sí**, si otra historia podría repetirlo. **No**, si fue un descuido puntual, si ya lo dice `coding-standards.md` y no volvió a ocurrir, o si solo interesa a esta historia (va en su `dev-record.md`).
3. **Conviértelo en una comprobación si se puede.** Lo que detecta un script no depende de que alguien lo recuerde: agrégalo a `revisar.py` o `verificar.py` de `sonus-herramientas`, o a `movil.py` si es del emulador, pruébalo con el error y sin él, y nómbralo en `--control`.
4. Regístralo en el momento, no al final. Si el script avisa de uno parecido, usa `repetir`.

La regla dice qué hacer, en una o dos frases y sin nombrar la historia. No registres datos personales ni secretos.

## Al cerrar una historia

- Repasa los fallos de la sesión, los hallazgos del revisor y las correcciones del usuario: ¿falta alguno?
- **Un error repetido no se arregla con otra nota.** `repetir` se niega si nada lo detecta: conviértelo antes en una comprobación o en un ayudante, y nómbralo en `--control`.
- Quita con `quitar` los que ya no apliquen o ya resuelva un script, y dilo en el resumen.
- Si la regla es un estándar del proyecto, propón al usuario llevarla a `coding-standards.md`; no lo cambies por tu cuenta.
