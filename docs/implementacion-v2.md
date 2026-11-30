# TimeForge · Análisis y diseño, versión 2

**Proyecto intermodular de DAM · Javier Valencia Miranda · 30 de noviembre de 2026**

## Finalidad y alcance

TimeForge conecta el tiempo de concentración con el ocio. El usuario estima cuánto durará una tarea, la cronometra y gana monedas al completarla. Puede canjear su saldo por un descanso de 15, 30 o 60 minutos. La ruleta elige una obra de su biblioteca para ese descanso.

La cuenta reúne las tareas, los movimientos de monedas y el progreso de lectura, visionado o juego. Las misiones y los logros reconocen la actividad acumulada. Los amigos pueden compartir descansos y el administrador dispone de un visor de datos. Este borrador desarrolla el recorrido de tareas y las decisiones de implementación que afectan a sus recompensas y al catálogo. [Requisitos funcionales](requisitos.txt)

## Diseño de la aplicación

| Componente | Responsabilidad en el alta de una tarea |
|---|---|
| Vista HTML, CSS y JavaScript | El formulario recoge el título, la estimación y los demás campos. La función `guardarTarea` elige la petición de alta o edición. |
| Controlador HTTP | `ControladorTareas` obtiene la identidad de la sesión, valida los datos de entrada y pasa la operación al servicio. |
| Servicio del modelo | `ServicioTareas` asocia la tarea a su propietario, registra la fecha de creación y comprueba que el título tenga contenido. |
| Repositorio y persistencia | `Repositorio` guarda la entidad mediante JPA. La configuración local utiliza H2 en archivo para conservar los datos entre arranques. |

Una cuenta puede tener varias tareas. Cada tarea conserva su propietario, estimación, estado, segundos acumulados y monedas concedidas. En la biblioteca, la ficha de la obra es compartida y cada usuario tiene su propio progreso. Así, retirar una obra de una biblioteca personal conserva la ficha utilizada por otras cuentas.

## Caso de uso · Completar una tarea de estudio

1. El usuario crea «Repasar bases de datos» con una estimación de 30 minutos. La vista envía `POST /api/tasks` y el servidor guarda la tarea pendiente para esa cuenta (RF-04).
2. Al pulsar iniciar, la vista envía `POST /api/tasks/{id}/start`. El servicio comprueba si hay otra tarea en marcha o un descanso activo. Si puede empezar, registra el instante de inicio (RF-05).
3. Si el usuario termina a los 20 minutos, la acción `complete` acumula los segundos y marca la tarea como completada. Con el límite diario disponible, recibe 60 monedas, dos por cada minuto estimado. Si hubiera registrado menos de cinco minutos, recibiría cero (RF-06 y RN-02).
4. Si se repite la petición de completar, el servicio devuelve la tarea ya terminada y evita un segundo abono.

El ejemplo ilustra la regla de negocio. Las instrucciones de arranque y el recorrido de alta y edición están en el [README](../README.md).

## Evolución del código

Las seis intervenciones siguientes mantienen las rutas y el esquema de datos. Se pueden revisar por separado con `git show 34e9122` para las refactorizaciones y `git show ac51a53` para las optimizaciones.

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

Maven ejecutó 43 pruebas con cero fallos, errores u omisiones. El JAR de Spring Boot se empaquetó en un directorio temporal con las mismas fuentes porque Windows tenía abierto el JAR habitual. Los costes anteriores describen operaciones y datos transferidos según el código. No se midieron tiempos de respuesta. Para consultar los cambios completos desde el commit que incorpora estas evidencias, ejecutar `git diff d29be5a ac51a53 -- src/main/java`.

## RF-17 · Recomendación generada en el equipo

Al crear un descanso, el servidor publica un evento. El Oráculo recibe la obra elegida, la duración y la última tarea completada, genera la explicación en segundo plano y la guarda con la fuente `IA_LOCAL`. Administración registra la operación `ORACLE`, la duración y los tokens de entrada y salida. Si la generación falla o supera cinco segundos, el descanso conserva su texto de respaldo.

En Windows, TimeForge arranca llama.cpp como proceso hijo en un puerto de bucle local y lo cierra al apagarse. Para reproducir esta instalación, extraer la distribución CPU x64 de [llama.cpp b12858](https://github.com/ggml-org/llama.cpp/releases/tag/b12858) en `%LOCALAPPDATA%\TimeForge\ia\motor` y guardar el archivo Q4_K_M de [Qwen2.5-0.5B-Instruct](https://huggingface.co/Qwen/Qwen2.5-0.5B-Instruct-GGUF) como `%LOCALAPPDATA%\TimeForge\ia\oraculo.gguf`. Los títulos se procesan en el equipo. Esta integración cubre la explicación del descanso; la clasificación de sinopsis (RF-18) conserva su integración anterior.
