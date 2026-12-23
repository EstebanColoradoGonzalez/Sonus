# Aprendizajes

Los administra `scripts/aprendizajes.py`. No edites las filas a mano, salvo para corregir una mal formada.

| Código | Área | Error | Regla | Lo detecta | Veces |
|---|---|---|---|---|---|
| A-001 | gradle | Se dio por buena una compilación filtrada con head o grep: el código de salida era el del filtro y check fallaba | Ejecuta Gradle solo con verificar.py, nunca con una tubería | verificar.py | 1 |
| A-002 | entorno | Gradle no arrancó en una llamada nueva: JAVA_HOME había vuelto al JDK 1.7 | Las variables no pasan de una llamada a otra; verificar.py elige el JDK 17 en cada una | verificar.py | 1 |
| A-003 | gradle | Riesgo, no ocurrido: si se edita código mientras corre check, su resultado no corresponde al código final | Mientras corre la verificación, escribe solo documentos | verificar.py, por huella del código | 1 |
| A-004 | dominio | Un subtipo nuevo de DomainError rompió dos when exhaustivos de :feature:settings, que no estaban en el plan | Al agregar un subtipo a un sealed, busca con grep sus when en todos los módulos e inclúyelos en las tareas | verificar.py rapido, si cambia un módulo core | 1 |
| A-005 | dominio | Una función nueva en un puerto obligó a cambiar los fakes de dos módulos | Al ampliar SessionRepository o PlaybackController, actualiza sus fakes en core/domain y en service/playback | verificar.py rapido, si cambia un módulo core | 1 |
| A-006 | gradle | detekt rechazó SkipEngine, SessionRepository y QueueScreen por llegar a 11 funciones | En interfaces y clases que crecen por historia, agrega Suppress TooManyFunctions con su motivo; en pantallas, separa un archivo | verificar.py | 1 |
| A-007 | gradle | detekt rechazó un archivo de funciones que contenía una sola clase con otro nombre | Pon cada clase en un archivo con su nombre, aunque sea internal y solo la usen esas funciones | verificar.py | 1 |
| A-008 | documentos | Varios KDoc pasaron de 120 caracteres; ktlintFormat no los corta | Corta los comentarios a 120 al escribirlos y pasa revisar.py, que avisa sin compilar | revisar.py y detekt | 1 |
| A-009 | pruebas | Se llamó a ayudantes que avanzan el tiempo dentro de Assert | Guarda en Act el resultado de toda acción, también la de los ayudantes, y en Assert solo compara | revisar.py | 1 |
| A-010 | pruebas | Se agregaron pruebas después del companion object | Inserta los miembros antes del companion object, que va al final | revisar.py | 1 |
| A-011 | pruebas | Una prueba armó su orden a partir de un motor ya vaciado y falló por índice | Construye la orden antes de llevar el motor al estado que se prueba | nada | 1 |
| A-012 | motor | Evitado al planear: con el aleatorio desactivado, la ráfaga no habría notado un movimiento: el orden 0, 1, 2 es igual antes y después | No detectes cambios de la cola comparando QueueOrder; cuenta los cambios | TrackReorderCoordinatorTest | 1 |
| A-013 | entorno | La salida de varios archivos superó los 30.000 caracteres, se cortó y hubo que leerlos otra vez | Lee el código análogo con contexto.py --lote, que cabe en una llamada | contexto.py | 1 |
| A-014 | entorno | Varias llamadas en paralelo con cd relativo fallaron porque el directorio había cambiado | Usa rutas absolutas o un cd absoluto al principio de cada llamada | nada | 2 |
| A-015 | gradle | lintAnalyze falló en una compilación en frío al leer una carpeta temporal byRounds de KSP que ya no existía | No es un fallo del código: verificar.py lo reconoce y repite una vez. Si persiste, investiga | verificar.py | 1 |
| A-016 | pantalla | detekt rechazó sonusDestinations por pasar de 60 líneas al agregar código a sus destinos | Al agregar un destino a SonusNavHost, extrae un grupo de destinos a otra función de NavGraphBuilder: sonusDestinations está en el límite de 60 líneas | verificar.py | 1 |
| A-017 | pruebas | Las pruebas instrumentadas nuevas no llevaban las fases Arrange, Act y Assert, y revisar.py solo miraba src/test | Escribe las fases Arrange, Act y Assert también en androidTest | revisar.py | 1 |
| A-018 | entorno | Un comando con un script largo incrustado superó el límite de la línea de comandos de Windows y no se ejecutó | Escribe los scripts y archivos largos con la herramienta Write y ejecútalos después; no los incrustes en un heredoc | nada | 1 |
| A-019 | pruebas | Una prueba con PositionTicker, que es un bucle sin fin, en un CoroutineScope propio sobre testScheduler no terminó nunca: runTest agota las tareas pendientes al acabar. verificar.py esperó más de 40 minutos sin avisar | Lo que se repite mientras suena una pista va en backgroundScope, que se cancela al acabar la prueba | verificar.py corta cada prueba a los 60 s con su nombre, y la ejecución a los 6 o 10 minutos | 1 |
| A-020 | motor | Media3 no mostraba la notificación ni activaba el primer plano, y Android avisaba de que Sonus no respondía unos 30 s después de reproducir | Registra la sesión con addSession y no uses startForegroundService si la orden puede acabar sin sonar | recorrido en el emulador | 1 |
| A-021 | entorno | uiautomator no lee la pantalla mientras algo se anima, y el guion del emulador devolvió la lectura anterior; con 2 GB el emulador se saturó y reinició su sistema | Borra el volcado antes de cada lectura, lee en pausa, espera a que la sesión suene y arranca el emulador con -memory 4096 -cores 6 | nada | 1 |
