# Auditoría de requisitos de TimeForge · 30 de noviembre de 2026

Se revisó íntegramente la versión 1.0 de [Análisis y diseño](requisitos.txt), desde 6.1 hasta 6.16.5, frente al código de la rama main. Se ejecutó `.\mvnw.cmd test` con H2 en memoria: 44 pruebas aprobadas, cero errores, fallos u omisiones. En Edge con una sesión administrativa se abrieron Inicio, Mis tareas, Temporizador, Biblioteca, Oráculo, Misiones, Perfil y amigos y Administración. Abrir una pantalla acredita su disponibilidad; las acciones verificadas por pruebas se indican aparte. La evidencia anterior de inferencia real está en [Implementación v2](implementacion-v2.md).

## Requisitos funcionales · 6.4

| RF | Resultado | Evidencia o diferencia |
|---|---|---|
| 01 · Registro | Implementado | ServicioUsuarios registra nombre y correo y crea la billetera. La prueba de registro verifica el hash y el saldo inicial. |
| 02 · Sesión | Implementado | Spring Security autentica, protege por sesión y procesa la salida. Hay pruebas de login, logout, CSRF y suspensión. |
| 03 · Perfil | Implementado | Formulario de perfil y ServicioUsuarios.profile para nombre visible, avatar y biografía. |
| 04 · Tareas | Implementado | Alta, consulta, edición y borrado comprobados por API. Solo se editan o borran tareas pendientes sin iniciar para conservar el historial. |
| 05 · Temporizador | Implementado en línea | Inicio, pausa, reanudación, cancelación y finalización en ServicioTareas. Incidencia al perder conexión detallada en CU-04. |
| 06 · Recompensa | Implementado | ReglasRecompensaTest comprueba cinco minutos mínimos, adelanto, penalización por bloques, suelo y límite diario. |
| 07 · Historial y desviación | Implementado | La tarjeta completada muestra tiempo real y diferencia en minutos respecto al estimado. También hay métricas agregadas. |
| 08 · Alta de obras | Implementado | Alta manual por tipo, título, géneros y sinopsis; ficha compartida y progreso personal. |
| 09 · Progreso | Implementado | Horas y plataforma, tomos y capítulos, temporadas y episodios. Pruebas de límites y conservación de detalles. |
| 10 · Estados | Implementado | Editor de progreso con los cuatro estados; el servidor valida progreso y finalización. |
| 11 · Búsqueda y portadas | Proveedor cambiado | Filtros y búsqueda externa implementados. Jikan y AniList para manga/anime; IGDB y Steam sustituyen a RAWG para juegos. Pruebas de importación y portada con respuestas controladas. Pendiente comprobar proveedores reales en esta revisión. |
| 12 · Saldo | Implementado | Cabecera con saldo en las pantallas autenticadas y billetera con historial. |
| 13 · Canje | Implementado | Tres modalidades fijas, descuento y creación del descanso en ServicioDescansos. |
| 14 · Ruleta | Diferencia de alcance | ReglasRuleta pondera inactividad y proximidad al final. La tirada individual permite anime, videojuegos, series y películas; excluye libros, mangas y cómics incluso cuando caben. Responde al cambio solicitado para los cuatro sectores, pero el alcance original incluye leer durante un descanso. |
| 15 · Saldo insuficiente | Implementado | Bloqueo en la vista y validación transaccional en servidor; la prueba comprueba que no se cobre un intento inválido. |
| 16 · Fin de descanso | Implementado | Cuenta atrás, aviso visual en tick y cierre en servidor. Hay pruebas del vencimiento y de la pausa/reanudación. |
| 17 · Justificación | Implementada con limitación de contenido | RestCreated dispara la generación asíncrona con tarea, obra y duración. La prueba real previa obtuvo IA_LOCAL y tokens; la frase generada omitió los 15 minutos. La tarjeta sí muestra la duración. |
| 18 · Clasificación | Parcial en la instalación local | El editor permite solicitar etiquetas. Oraculo.classify analiza la sinopsis y guarda etiquetas y ritmo si responde Gemini. El motor local solo procesa ORACLE. Falta demostrar CLASSIFY correcto y mostrar con claridad las etiquetas y el ritmo guardados al reabrir la ficha. La redacción exige inferencia sin tecleo manual; el botón por sí mismo no incumple ese punto. |
| 19 · Misiones | Implementado bajo demanda | ServicioMisiones genera hasta tres retos por usuario y semana a partir de su catálogo, prioriza inactividad y admite obras pausadas. Se generan al acceder o incorporar obras; no consta un trabajo semanal en segundo plano para cuentas inactivas. |
| 20 · Logros | Parcial | Existen estudio, racha y obras completadas. COLLECTOR cuenta tres obras cualesquiera; falta modelar y reconocer una saga completa. ON_TIME toma las tres primeras tareas válidas de una consulta ordenada por ID descendente: crear y completar tareas en distinto orden puede dar una racha incorrecta. |
| 21 · Amigos | Implementado en versión resumida | Búsqueda, solicitud, aceptación, rechazo y resumen público. La tarjeta compara nivel, racha y número de logros. La API devuelve insignias; la vista del contacto muestra el recuento. |
| 22 · Cooperativo | Implementado | Solicitud y aceptación, comprobación de amistad, intersección de catálogos elegibles y cargo a ambos en una transacción. Pruebas de consentimiento y catálogo sin coincidencias. |
| 23 · Administración | Implementado | Suspender, reactivar y dar de baja. La baja anonimiza datos y mantiene historial. La suspensión corta el acceso; hay controles de rol. |
| 24 · Métricas de IA | Implementado | Operación, estado, latencia y tokens. DISABLED se registra, pero no suma una petición ejecutada. La prueba real de RF-17 dejó ORACLE con éxito en la base de prueba. |

## Calidad y reglas de negocio · 6.5 y 6.6

| Requisito | Resultado |
|---|---|
| RNF-01 | BCrypt y prueba que comprueba el almacenamiento de contraseña mediante hash. |
| RNF-02 | La IA es asíncrona. La vista espera una animación de 2.600 ms antes de revelar la obra cuando el movimiento está habilitado. Supera los 1.500 ms si se mide hasta el resultado visible. Falta medir por separado la latencia del servicio y de búsqueda local con un catálogo representativo. |
| RNF-03 | El descanso nace con explicación de respaldo; el cliente de IA establece cinco segundos de timeout. Hay prueba del respaldo inmediato. Queda por simular el timeout y el error 500 hasta la presentación final. |
| RNF-04 | Saldo visible desde Inicio. Existe acceso al temporizador; conviene medir los clics para una tarea preseleccionada y para otra elegida por el usuario. |
| RNF-05 | Transacciones y bloqueo por titular. Pruebas de finalización y canje concurrentes, y de liquidación cooperativa atómica. |
| RNF-06 | Interfaz web comprobada en Edge/Windows. Falta evidencia de Linux y macOS. El arranque automático del motor de IA local usa un ejecutable de Windows. |
| RNF-07 | Vista, controladores, servicios, entidades y repositorio identificables. La vista también anticipa validaciones como el bloqueo por saldo. |
| RN-01 / RN-08 | El servidor comprueba el saldo y fija 15/80, 30/150 y 60/280. Hay pruebas de precio y saldo. |
| RN-02 | Base sobre minutos estimados, bloques completos de retraso, mínimo del 20 %, mínimo de foco y tope diario cubiertos por pruebas. |
| RN-03 / RN-04 | Comprobaciones de exclusión entre tareas y descansos en los servicios. Pruebas de exclusión, pausa y vencimiento. |
| RN-05 / RN-09 | Elegibilidad por duración de unidad y partida rápida para juegos de 15/30 minutos. Los narrativos pueden optar a 60 si su sesión cabe. |
| RN-06 | Intersección por ID de obra y estado elegible de ambos amigos. |
| RN-07 | Caducidad al inicio del lunes en Europe/Madrid. Hay prueba del límite semanal y de reclamación única. |

## Casos de uso y excepciones · 6.7 a 6.9

CU-01/02 corresponden a registro y sesión; CU-03/04/05 a tareas, cronómetro y liquidación; CU-06 a biblioteca; CU-07/08 a ruleta y explicación; CU-09 a cooperación; CU-10 a misiones; CU-11/12 a administración y métricas. Todos tienen un recorrido identificable. Al comparar los pasos concretos aparecen estas diferencias:

- **CU-04, E-02.** Al perder la red al completar una tarea cronometrada, eventos.js guarda en localStorage el ID y reintenta. No guarda el instante de finalización ni el tiempo acumulado. ServicioTareas calcula hasta la recepción del reintento; si el reloj estaba corriendo, los minutos sin red pueden alterar tiempo y monedas. El flujo de confirmación manual tampoco usa esa cola.
- **CU-07, paso 6 y FA-01.** La tarjeta presenta título, formato, duración y cuenta atrás. Faltan portada y avance personal en ese resultado. Terminar antes cancela sin devolución, pero refresca la pantalla actual en vez de volver a Mis tareas.
- **Validación.** Hay campos obligatorios, límites cliente/servidor, restricciones de unicidad y control de progreso superior al total. El formulario de registro usa validación HTML al enviar; no deshabilita siempre el botón mientras esté incompleto como pide 6.9. En altas manuales se avisa del duplicado; una reimportación externa puede devolver el progreso existente sin aviso de duplicado.
- **Errores y permisos.** Se controla la propiedad de los recursos, las sesiones incompatibles y el rol de administrador. La API devuelve errores y la vista habitual muestra avisos. No hay una redirección general a Inicio para cada recurso desaparecido o cada 403, ni un modal para cada conflicto como describe 6.9. El visor administrativo tiene su propio tratamiento.
- **Incoherencias del texto.** El flujo principal de CU-04 describe comprar un descanso aunque su objetivo y alternativas son de tareas. CU-07 y 6.9 aún citan 45 minutos o 3 monedas. RF-13, RN-08 y 6.16 fijan las tres modalidades que aplica el código.

## Alcance, modelo, arquitectura y diseño · resto del documento

- **6.1–6.3.** El recorrido principal y los roles usuario/administrador existen. Las excepciones de alcance son las lecturas en la ruleta individual y la clasificación de la instalación local. La recarga administrativa es una ampliación para pruebas. OCR, pagos reales, chat y bloqueo del sistema operativo están expresamente fuera de alcance.
- **6.10.** Las entidades principales y el progreso por pareja usuario/obra existen. El tipo de movimiento se deduce del signo del importe; la tarea guarda estimación temporal y monedas liquidadas, sin columna propia de recompensa estimada. El total de unidades pertenece a la obra, de acuerdo con 6.16. Las amistades guardan IDs numéricos y unicidad del par; el mapeo JPA no declara las dos FK a Usuario dibujadas en el esquema. La recomendación referencia la última tarea completada, aunque haya generado cero monedas; no rastrea qué tarea financió el gasto. El TXT contiene el título del diagrama ER sin su imagen.
- **6.11–6.12.** Arquitectura MVC y repositorio JPA reconocibles. Hay consultas de lectura que pasan directamente del controlador al repositorio. El TXT deja el encabezado del diseño de clases sin diagrama; para contrastar sus atributos y métodos hace falta el original gráfico.
- **6.13.** Se abrió en Edge el [prototipo de Figma](https://clink-epic-93348728.figma.site) y se reconoció la navegación principal de Inicio, tareas, temporizador, biblioteca, Oráculo y misiones. Se comprobaron las pantallas equivalentes en la app. Queda sin verificar la fidelidad visual pantalla por pantalla.
- **6.14.** Java, Maven/Spring Boot, HTML/CSS/JS, Git y JUnit están presentes. La ejecución habitual usa H2; existe perfil MySQL sin verificación en servidor real en esta auditoría. Los proveedores de videojuegos cambiaron, y llama.cpp/Qwen se incorporó para RF-17. VS Code, Figma y Postman son herramientas del proceso, no funciones para el usuario.
- **6.15–6.16.** Son el registro histórico y la evaluación del uso de IA en diseño. La versión 2 recoge intervenciones de implementación. La corrección de los ejemplos de tarifas anunciada en 6.16 quedó incompleta en el texto.

## Decisiones pendientes

Primero conviene acordar cómo conservar el instante de fin sin conexión y qué identifica una saga. Después, decidir si RF-18 debe funcionar con el modelo local y si la entrega mantiene la ruleta individual de cuatro categorías. Para cerrar la validación quedan las pruebas de latencia, MySQL, navegadores de otros sistemas y proveedores reales. Esta auditoría documenta los resultados y deja las decisiones funcionales al autor.
