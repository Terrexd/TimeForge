# TimeForge · Evidencias de implementación, versión 2

Punto de partida: commit `d29be5a`. Este apartado desarrolla las secciones 3.5, 3.6 y 4 del Proyecto Integral II. Los seis cambios se sitúan en el modelo Java del MVC y mantienen los requisitos, las rutas y el esquema de datos.

## Refactorizaciones

| Caso | Situación inicial y problema | Propuesta de Codex y cambio aplicado | Justificación |
|---|---|---|---|
| R1 · Editar y borrar tareas | ServicioTareas comprobaba el estado pendiente y la marca de cronómetro dos veces, con los operandos en distinto orden. | Extraer el predicado `pendienteSinIniciar` y usarlo en ambas operaciones. | Una futura revisión de la regla tiene un único punto de cambio. Cada operación conserva su mensaje de error. |
| R2 · Umbral de concentración | Recompensa, experiencia, logros y métricas interpretaban el literal 300 por separado. | Expresar los cinco minutos como `MINIMO_SEGUNDOS_FOCO = 5 * 60` en ReglasRecompensa y usar la constante en los tres servicios o clases implicados. | Se puede rastrear el umbral de RF-06 y comprobar que exactamente cinco minutos siguen siendo suficientes. |
| R3 · Finalización | El método completar mezclaba el cierre del cronómetro con el límite diario, el abono y la experiencia. | Extraer el bloque económico a `liquidarRecompensa` en ServicioTareas. | Se distingue cuándo termina la tarea de cómo se liquida. Se mantiene el orden de escritura dentro de la misma transacción. |

## Optimizaciones

| Caso | Situación inicial y coste | Propuesta de Codex y cambio aplicado | Mejora verificable |
|---|---|---|---|
| O1 · Tarea en marcha | Iniciar una tarea, iniciar un descanso y reanudarlo cargaban el historial ordenado del usuario para buscar una tarea RUNNING. | Consultar por usuario y estado, seleccionar solo el identificador y limitar el resultado a uno en `Repositorio.hayTareaEnMarcha`. | Cada comprobación recibe como máximo un identificador, incluso con miles de tareas antiguas. Se conserva el bloqueo del usuario en la operación. |
| O2 · Logros de biblioteca | FINISHER y COLLECTOR cargaban por separado todos los progresos con sus fichas. | Ejecutar un único `count(p)` filtrado por usuario y estado en `contarObrasCompletadas`. ServicioLogros usa el resultado para los umbrales de una y tres obras. | Dos consultas de biblioteca se reducen a una, que devuelve un número y evita materializar fichas. |
| O3 · Duración de videojuegos | HistoriasPrincipales usaba String.replaceAll con el mismo patrón al leer cada fila del TSV y en cada búsqueda. | Compilar el patrón de espacios una vez, antes de cargar el mapa de horas. Crear un Matcher local por título. | Para las 46.446 filas del catálogo, la compilación del patrón pasa de una por fila a una al inicializar la clase. Se mantienen las sustituciones y su orden. |

## Registro de uso de IA en la implementación

| Nº | Tarea | Herramienta IA | Objetivo | Resultado y decisión técnica |
|---|---|---|---|---|
| 1 | Refactorización | Codex | Unificar la condición de edición y borrado | R1 aplicada con mensajes independientes. |
| 2 | Refactorización | Codex | Dar nombre al mínimo de cinco minutos | R2 aplicada también a métricas y logros. |
| 3 | Refactorización | Codex | Separar cierre y liquidación | R3 aplicada dentro de la transacción existente. |
| 4 | Optimización | Codex | Evitar cargar el historial | O1 aplicada en los tres puntos de uso. |
| 5 | Optimización | Codex | Reducir lecturas de biblioteca | O2 aplicada con recuento en base de datos. |
| 6 | Optimización | Codex | Evitar compilaciones repetidas | O3 aplicada compartiendo solo el patrón. |

## Comprobación

Maven ejecutó 43 pruebas con cero fallos, errores u omisiones. El JAR de Spring Boot se empaquetó en un directorio temporal con las mismas fuentes porque Windows tenía abierto el JAR habitual. Los costes anteriores describen operaciones y datos transferidos según el código. No se midieron tiempos de respuesta. Para consultar los cambios completos desde el commit que incorpora estas evidencias, ejecutar `git diff d29be5a HEAD -- src/main/java`.
