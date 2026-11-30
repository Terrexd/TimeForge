# TimeForge · Evidencias de implementación, versión 2

Punto de partida: commit `d29be5a`. Este apartado desarrolla las secciones 3.5, 3.6 y 4 del Proyecto Integral II. Los seis cambios se sitúan en el modelo Java del MVC y mantienen los requisitos, las rutas y el esquema de datos.

## Refactorizaciones

| Caso | Situación inicial y problema | Propuesta de Codex y cambio aplicado | Justificación |
|---|---|---|---|
| R1 · Editar y borrar tareas | ServicioTareas comprobaba el estado pendiente y la marca de cronómetro dos veces, con los operandos en distinto orden. | Extraer el predicado `pendienteSinIniciar` y usarlo en ambas operaciones. | Una futura revisión de la regla tiene un único punto de cambio. Cada operación conserva su mensaje de error. |
| R2 · Umbral de concentración | Recompensa, experiencia, logros y métricas interpretaban el literal 300 por separado. | Expresar los cinco minutos como `MINIMO_SEGUNDOS_FOCO = 5 * 60` en ReglasRecompensa y usar la constante en los tres servicios o clases implicados. | Se puede rastrear el umbral de RF-06 y comprobar que exactamente cinco minutos siguen siendo suficientes. |
| R3 · Finalización | El método completar mezclaba el cierre del cronómetro con el límite diario, el abono y la experiencia. | Extraer el bloque económico a `liquidarRecompensa` en ServicioTareas. | Se distingue cuándo termina la tarea de cómo se liquida. Se mantiene el orden de escritura dentro de la misma transacción. |
