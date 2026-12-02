# TimeForge · Memoria del proyecto

## Cómo trabajar en cada petición

1. Lee este archivo al empezar cada petición del usuario. Comprueba el estado actual con `git status` y consulta los requisitos o el código que afecten a la tarea.
2. Mantén el MVC sencillo, con nombres en español y explicaciones que permitan seguir el código. Si el usuario señala un fallo, comprueba el recorrido que ya utiliza.
3. Antes de responder, **reescribe este archivo** para reflejar la petición, el resultado, las comprobaciones y lo que quede pendiente. Conserva las decisiones que sigan vigentes y sustituye la información desactualizada. Si la petición es una consulta, recoge su conclusión en el resumen.
4. **Haz un commit cada vez que termines una tarea.** Incluye los cambios de esa tarea y la memoria actualizada. Escribe el título en español y resume el cambio concreto. Usa el cuerpo cuando ayude a explicar el motivo o cómo lo comprobaste. Verifica el commit con `git log -1` y comunica su identificador al usuario.

## Qué hace TimeForge

TimeForge es el proyecto intermodular de DAM de Javier Valencia Miranda. El usuario registra tareas, las cronometra y gana monedas para canjear descansos de 15, 30 o 60 minutos. La ruleta elige una obra de su biblioteca para ese descanso. El proyecto incluye cuentas, billetera, catálogo multimedia, recomendaciones del Oráculo, misiones, logros y funciones entre amigos.

## Dónde trabajar

- **Vista.** El HTML, los estilos y el JavaScript están en `src/main/resources/vista`. Los formularios recogen los datos, los eventos envían las peticiones y las pantallas muestran el resultado.
- **Controladores y modelo.** En `src/main/java/es/timeforge`, cada controlador recibe las peticiones de su módulo. Dentro de `modelo`, las entidades representan los datos, los servicios aplican las reglas, el repositorio guarda y consulta, y las integraciones conectan con servicios externos. La reorganización al español conservó las rutas y los campos usados por la API y la base de datos.
- **Ejecución.** Java 21/27 y Spring Boot con Maven. H2 guarda los datos locales en `.data/` y existe un perfil MySQL. En PowerShell, `.\mvnw.cmd test` ejecuta las pruebas y `.\mvnw.cmd clean package` genera el JAR que abre `iniciar.bat`.
- **Referencias.** El README explica la puesta en marcha y sigue una tarea desde el formulario hasta la base de datos. Las reglas funcionales están en el [documento de requisitos](docs/requisitos.txt).

## Decisiones y comprobaciones vigentes

**Apagado del servidor y la base de datos.** TimeForge utiliza H2 en modo archivo embebido sobre `.data/timeforge.mv.db`. La base de datos no es un servicio externo ni un demonio independiente: se inicia y se apaga automáticamente junto con la aplicación Spring Boot. Para apagarla de forma normal, basta con pulsar `Ctrl + C` o cerrar la ventana de la consola de `iniciar.bat`. A petición del usuario, se terminaron los procesos Java y la consola activa, verificando que el puerto 8080 y el archivo de base de datos quedaron completamente liberados.

**Revisión de misiones de prueba.** Se consultaron las cinco misiones guardadas. La misión 1, «Una historia pendiente», pertenece a la cuenta de prueba de interfaz y coincide con el título usado en su guion. La cuenta de administración tiene las misiones 33, 65, 66 y 67. Queda pendiente confirmar los identificadores que se eliminarán. La inspección no modificó las misiones.

**Arranque desde Windows.** La consola H2 externa mantenía abierto `.data/timeforge.mv.db` y Spring no podía arrancar. Tras cerrar esa conexión, se arrancó con los datos locales. `iniciar.bat` solicita abrir el navegador cuando Spring emite `ApplicationReadyEvent` e indica cómo liberar la base si el arranque falla. Pasaron 43 pruebas, se empaquetó el JAR y se comprobó HTTP 200 en la portada, `/bbdd`, el JavaScript del visor y el punto de acceso CSRF.

**Consulta de la base de datos.** Con TimeForge en marcha, el administrador puede abrir **Administración → Consultar la base de datos** o visitar `/bbdd`. Las 13 vistas SQL ofrecen nombres y columnas en español sobre los registros existentes. El visor muestra 50 filas por página y omite contraseñas y portadas binarias. H2 sigue guardando los datos en `.data/timeforge.mv.db`. El archivo tiene formato binario.

**Comprobación del visor.** Una compilación limpia generó el ejecutable `target/timeforge.jar` y superó 43 pruebas. Se verificaron las 13 vistas en H2 y los permisos para visitantes, usuarios y administradores. Se probó el JAR por HTTP con una sesión administrativa y se consultó el rol en español en la vista de usuarios. Node comprobó el JavaScript modificado. El perfil MySQL sigue pendiente de prueba en un servidor real.

**Lectura del código para la defensa.** El README sigue el alta y la edición de tareas, el borrado con confirmación y la incorporación y retirada de obras. En la vista, `guardarTarea` distingue el alta de la edición. Los controladores y servicios usan los mismos nombres para operaciones como `crearTarea`, `eliminarTarea` y `eliminarObra`. En el catálogo se distingue la ficha compartida del progreso personal que se borra. Se ejecutaron las 40 pruebas de Maven y se comprobó la sintaxis de `eventos.js` con Node.

**Monedas.** RF-06 y RN-02 fijan la base en dos monedas por minuto **estimado**. Terminar antes o justo a tiempo da el 100 % si se han cronometrado al menos cinco minutos. Por ejemplo, una tarea estimada en 30 minutos y terminada en 20 da 60 monedas, sujeto al límite diario. Completarla manualmente sin cronómetro o en menos de cinco minutos da cero. Por cada bloque completo de un 5 % de retraso se descuentan dos puntos porcentuales de la recompensa base, con un mínimo del 20 %. El límite por tareas es de 1.500 monedas diarias.

**Biblioteca de videojuegos.** El recorrido es **Biblioteca de ocio → Buscar online → Videojuegos → Añadir**. El buscador también permite filtrar por título. Hay una sola opción de videojuegos. El servidor consulta IGDB cuando dispone de sus credenciales de Twitch y recurre a la tienda pública de Steam si faltan o falla la búsqueda. RAWG se retiró. Las fichas anteriores conservan el progreso y pueden recuperar portadas desde Steam. Las horas jugadas y las horas estimadas de campaña se muestran por separado. Cuando falta una duración en IGDB, se usa la estimación local de HowLongToBeat por título. Los títulos ambiguos o desconocidos muestran «Sin estimación».

## Explorador de ocio

El explorador carga sugerencias al abrirse y al cambiar entre videojuegos, anime, manga, series y películas. El listado se desplaza dentro de la ventana y permite añadir varias obras seguidas. Las filas muestran la portada disponible y la duración correspondiente al medio. Para manga se estima la lectura a diez minutos por capítulo. Se incorporó Cinemeta para cine y series y se integró AniList con GraphQL como respaldo transparente ante caídas o límites de Jikan para importar fichas seleccionadas.

## Editor de progreso

Se rediseñó el editor de progreso de la biblioteca. La cabecera muestra el formato, el título y la portada disponible. Se puede cambiar de estado, sumar o restar una unidad y escribir el progreso exacto. La barra y el porcentaje responden a los cambios antes de guardar. Las series y el anime muestran temporada, y el manga y los cómics muestran tomo. Los detalles secundarios y la sinopsis se despliegan bajo demanda.

## Eliminación y controles directos en biblioteca

Cada tarjeta de la biblioteca tiene una papelera junto al título con confirmación compacta que previene borrados accidentales. Las tarjetas de anime, series, manga, cómics y libros permiten sumar o restar una unidad directamente mediante botones `+` y `-`, sincronizando con el servidor de forma escalonada mientras conservan temporada, tomo y plataforma.

## Pausa y reanudación de descansos

Al pausar, el servidor guarda los segundos restantes, redondeando hacia arriba la fracción en curso. Se puede pausar incluso durante el último segundo. Al reanudar se conserva la fecha de inicio original y se recalcula la fecha de fin. La vista muestra `EN PAUSA`, el temporizador en ámbar y el botón `▷ Reanudar descanso`. El banner superior también permite pausar y reanudar.

## Primera ronda de pruebas funcionales · 26 de noviembre de 2026

Se reprodujeron dos fallos del descanso antes de corregirlos. A 250 ms del final, la API rechazaba la pausa con HTTP 400. Reanudar cambiaba la fecha de inicio del historial. Las pruebas de regresión cubren ambos casos y el vencimiento después de reanudar. Otra prueba autenticada crea, edita, consulta y borra una tarea por la API.

Maven empaquetó el JAR con 42 pruebas aprobadas, sin errores ni omisiones. Node comprobó la sintaxis de los cuatro archivos JavaScript. Se arrancó el JAR con H2 en memoria y Edge renderizó el formulario de acceso. La portada y sus seis recursos devolvieron HTTP 200. Quedan por probar los recorridos autenticados completos en navegador, el perfil MySQL y los proveedores externos reales.

## Migración de esquema en descansos

Tras incorporar los campos de pausa, la tabla `rest_session` de la base de datos local H2 requirió la migración explícita de las columnas `paused` (booleano con valor por defecto false) y `remaining_seconds` (entero con valor por defecto 0). Se agregaron las anotaciones `@Column(columnDefinition = ...)` en `Descanso.java` y se validó con una prueba automatizada autenticada que todos los endpoints del sistema (`/me`, `/tasks`, `/catalog`, `/rests`, `/missions`, `/friends`, `/wallet`) responden correctamente con código 200 OK.

## Comprobación de RF-06 y RF-13 a RF-24

Javier indicó que todavía no había visto estos recorridos. Se revisaron las pantallas, los servicios y los casos automatizados. Maven ejecutó 43 pruebas sin fallos, errores ni omisiones. Cubren, entre otros casos, el cálculo de monedas, los pesos de la ruleta, el bloqueo por saldo, la caducidad, la reclamación única de misiones y el cobro cooperativo. Falta la demostración personal en navegador y una respuesta real de Gemini. RF-18 requiere pulsar «Sugerir etiquetas con IA». RF-20 cuenta obras completadas sin comprobar que formen una saga. Se retira la valoración global del 100 %.

## Recarga de monedas para pruebas

A petición del usuario para probar los descansos y la ruleta, se abonaron 2.000 monedas en la cuenta `admin` (contraseña `admin`), registrando la transacción en el historial de movimientos de su billetera. Saldo verificado en la base de datos local H2.

## Intervenciones del Proyecto Integral II · 30 de noviembre de 2026

Se leyó el enunciado y se documentaron tres refactorizaciones y tres optimizaciones con el registro de uso de IA en [Evidencias de implementación](docs/implementacion-v2.md). Las comprobaciones de tareas y logros consultan menos datos y el catálogo de duraciones reutiliza su patrón de espacios. Pasaron 43 pruebas. El proceso de TimeForge tenía abierto el JAR habitual e impidió el reempaquetado en esa ruta. Se generó el ejecutable con las mismas fuentes en un directorio temporal y se dejó una copia en `target/timeforge-verificado.jar`. Tras cerrar la aplicación se puede regenerar el JAR habitual con Maven.

## Inicio del documento de análisis y diseño v2

Se amplió docs/implementacion-v2.md con la finalidad del proyecto, las responsabilidades del MVC, la persistencia y un caso de estudio que enlaza RF-04, RF-05, RF-06 y RN-02 con las rutas de ControladorTareas. Se conservaron las seis evidencias y su registro de IA. El recorrido descrito se contrastó con el código y los requisitos. Queda por desarrollar el resto de los módulos en el documento.

## Reparación del JAR de arranque

El empaquetado interrumpido había dejado el JAR habitual sin clase principal. Maven completó el reempaquetado de Spring Boot en target/timeforge.jar con 43 pruebas aprobadas. Se arrancó mediante iniciar.bat y la portada respondió HTTP 200 en el puerto 8080. El ejecutable habitual vuelve a estar disponible.

## Giro visible del Oráculo

El formulario de tirada refrescaba la vista en cuanto respondía el servidor. Ahora espera en paralelo la respuesta y el fin de un giro CSS de 1,4 segundos. En Edge, con una respuesta simulada inmediata, se comprobó la transformación durante el giro y una sola petición. Con movimiento reducido se mostró el resultado directamente. Se empaquetó el JAR, se reinició TimeForge y se comprobó el JavaScript servido por HTTP.

## Consulta sobre el apagado manual

Para detener TimeForge desde iniciar.bat se pulsa Ctrl+C en su consola. H2 se cierra con el servidor. Si la consola no está accesible, se puede identificar el proceso Java de TimeForge por su PID antes de finalizarlo desde el Administrador de tareas. Durante la consulta el servidor seguía escuchando en el puerto 8080.

## Reapertura con TimeForge en marcha

El registro mostraba el error H2 90020 al lanzar una segunda instancia mientras el servidor original atendía en el puerto 8080. Ahora iniciar.bat consulta la portada local en el puerto configurado y, si reconoce TimeForge, abre el navegador y sale. Se probó el segundo arranque con el servidor activo y se verificó que mantuvo su PID.

## Compatibilidad antes de girar el Oráculo

La biblioteca expone las pausas compatibles de cada progreso usando la misma regla que la tirada. El formulario muestra cuántas obras caben en cada duración y desactiva la tirada vacía con acceso a la biblioteca. En Edge, la cuenta admin tenía 0, 1 y 5 obras para 15, 30 y 60 minutos respectivamente. Se comprobaron los tres botones de opción sin gastar monedas. Pasaron 43 pruebas, se verificó la sintaxis JavaScript y se arrancó el JAR actualizado.

## Flecha fija y resultado de la ruleta

La ruleta individual tiene seis sectores fijos: Anime, Videojuego, Series, Películas, Manga y Cómic. El 2 de diciembre de 2026, Javier decidió incluir las lecturas para cumplir RF-14 y después retirar Libro porque solo usa manga. `Progreso.admitePausa` excluye los libros, que siguen pudiendo guardarse en la biblioteca, y la prueba `losLibrosNoEntranEnLaRuleta` lo cubre. Pasan 52 pruebas. La flecha pertenece al marco. El disco termina en el sector del tipo recomendado, y el título de la obra aparece en la tarjeta de resultado. La tirada individual y la cooperativa aplican la misma compatibilidad (`Progreso.admitePausa`). El CSS fija los giros según `data-sector`, y la animación usa `data-angulo`. Una prueba de integración comprueba que un manga de 10 minutos por capítulo sale en una pausa de 15 minutos.

## Recarga desde Administración

El administrador puede abonar una cantidad entera positiva a su propia billetera desde el panel. La identidad procede de la sesión y cada abono queda registrado como Recarga administrativa. Se mantiene el límite técnico del saldo entero. Una prueba de integración verifica permisos, saldo, movimiento y rechazo de importes no válidos. Pasaron 44 pruebas. En Edge se comprobó el formulario de la instancia local sin abonar monedas reales.

## Consulta sobre peticiones IA

El panel administrativo registraba cero peticiones externas, errores y tokens. Las tres entradas más recientes eran ORACLE con estado DISABLED. El contador excluye las operaciones sin clave de Gemini. Crear un descanso genera la explicación del Oráculo y el botón de etiquetas solicita la clasificación de la sinopsis.

## Ubicación de la configuración de Gemini

application.properties lee GEMINI_API_KEY del entorno. Al consultarlo, la variable estaba vacía o ausente en el proceso actual, el usuario y el sistema de Windows.

Se revisó de nuevo la configuración local sin imprimir valores. La propiedad de Gemini tiene una edición local y GEMINI_API_KEY sigue sin valor en los tres ámbitos de Windows. Se excluyó el archivo de configuración del commit.

Se confirmó que la propiedad local incluía un valor alternativo para la clave de Gemini. Spring emplea ese valor cuando falta la variable de entorno. La credencial se compartió en el chat y debe revocarse. La comprobación no hizo peticiones a Gemini ni incluyó el archivo de propiedades en el commit.

La siguiente comprobación encontró un valor de clave en el commit local vigente. Se retiró el valor del archivo versionado, conservando la referencia a la variable de entorno. El historial anterior conserva el valor. No se verificó la revocación ni se envió una petición externa.

## Sincronización de main

Tras actualizar las referencias, origin/main tenía cero commits exclusivos y main tenía siete. Se excluyó de la secuencia saliente el commit local que introdujo una clave y se conservó el contenido final del proyecto. Los cinco commits anteriores se mantuvieron intactos. La clave compartida debe revocarse.

## Uso de Gemini en la entrega

La configuración del repositorio conserva la referencia a la variable de entorno. Para la demostración se puede usar el Oráculo local e identificar la respuesta como local. La revocación de la clave expuesta se gestiona en Google AI Studio y queda sin verificar.

## Revisión de requisitos de IA

RF-17 pide justificar el descanso según la tarea previa y su duración. RF-18 pide inferir etiquetas y ritmo desde la sinopsis. RF-24 pide monitorizar peticiones, tiempos y errores. RNF-02 y RNF-03 exigen respuesta asíncrona del Oráculo y respaldo ante fallo. La demostración local solo acredita el respaldo. Quedan pendientes evidencias reales de generación y clasificación mediante un servicio autorizado.

## Oráculo con inferencia local

**IA desactivada desde el 2 de diciembre de 2026.** Javier pidió desactivar las peticiones de IA porque corresponden al siguiente apartado. El interruptor `timeforge.ia` (variable `TIMEFORGE_IA`) vale false por defecto. Con él apagado, ModeloLocal no arranca llama.cpp y Oraculo.ask devuelve el texto predeterminado sin registrar LlamadaIA. Además, classify responde 400, `/api/admin/ai` responde 404 y `/api/me` expone `ia: false` para que la vista oculte el botón de etiquetas y las métricas. Las pruebas de integración activan `timeforge.ia=true`, y OraculoDesactivadoTest cubre el modo apagado. Pasan 51 pruebas. El JAR no se reempaquetó porque el servidor de prueba del puerto 8081 lo mantenía abierto; Javier lo cerrará y después hay que ejecutar `.\mvnw.cmd package`. Lo que sigue describe la integración que se reactivará con `TIMEFORGE_IA=true`.

Se instaló llama.cpp con Qwen2.5-0.5B-Instruct en el perfil local de Windows. Spring arranca y cierra el motor con TimeForge. Una tirada autenticada con H2 en memoria devolvió una explicación IA_LOCAL para Luna azul tras Repasar Java. Administración registró ORACLE, 865 ms, 98 tokens de entrada, 38 de salida y cero errores. El modelo recibió la duración de 15 minutos y no la repitió en esta respuesta. Pasaron 44 pruebas. Se actualizó el JAR habitual. RF-18 sigue pendiente de una demostración con modelo real.

Al arrancar el JAR final se detectó que el valor por defecto de ADMIN_PASSWORD era demasiado corto para el inicializador. Se dejó vacío el valor por defecto de alta inicial. Las cuentas ya existentes conservan sus credenciales. Se reempaquetó el JAR, se verificó HTTP 200 en 8080 y se comprobó la presencia del motor local.

## Comprobación manual del Oráculo

El usuario puede probar RF-17 haciendo una tirada compatible y observando la fuente de la justificación. En Administración, una nueva fila ORACLE con estado OK, duración y tokens acredita la llamada. Una tirada normal cobra el coste indicado. En esta consulta se comprobó la portada por HTTP sin generar un descanso.

## Limpieza de dos tareas de prueba

Se eliminaron de H2 las tareas 33 y 65 identificadas en la captura. Se conservaron las dos recomendaciones que apuntaban a la tarea 65, vaciando su referencia opcional en la misma transacción. Se comprobaron cinco tareas restantes, cero filas con los dos identificadores y el reinicio de TimeForge.

## Auditoría integral del documento de requisitos · 2 de diciembre de 2026

Javier pidió leer de nuevo los requisitos y los documentos y comprobar la aplicación. Se revisaron 6.1 a 6.16.5 frente al commit 1406e4a. Ese commit había corregido la finalización sin conexión, las sagas, el orden de ON_TIME, la generación semanal de misiones, la clasificación local, las FK de Amistad, la portada y el progreso en el descanso, y la validación y redirección de 6.9. La matriz actualizada está en docs/auditoria-requisitos.md.

Maven ejecutó 44 pruebas: 42 aprobadas y 2 con error en las cooperativas. ServicioSocial.request guardaba la amistad antes de asignar sender y receiver, y la nueva FK rechazaba receiver_id = 0.

Javier decidió corregir el alta de amistades, incluir las lecturas en la ruleta individual, añadir pruebas para fin, SAGA_COMPLETA, ON_TIME y CLASSIFY, corregir las incoherencias de requisitos.txt y probar en el navegador. Cada tarea lleva su commit.

**Alta de amistades.** Se corrigió: ahora request asigna emisor, receptor, fecha y estado antes de guardar. Pasan las 44 pruebas.

**Lecturas en la ruleta.** Se incluyeron manga, cómic y libro (siete sectores); más tarde se retiró Libro y quedan seis. Pasan 45 pruebas. Falta comprobar la rueda en el navegador.

**Pruebas de regresión.** Cuatro pruebas de integración nuevas cubren tres casos de fin: el guardado sin conexión, uno futuro (se limita al reloj del servidor) y uno anterior al inicio (se rechaza). También cubren ON_TIME por orden de finalización, SAGA_COMPLETA con entregas incompletas y la clasificación local de etiquetas y ritmo, con un ritmo inválido que activa el respaldo. Un `@MockitoBean` de ModeloLocal sustituye a llama.cpp y, sin configurar, se comporta como un motor ausente. Pasan 49 pruebas. Siguen sin verificar MySQL, los proveedores reales, Linux y macOS. No se modificó código.

## Documento del Proyecto Integral II · 2 de diciembre de 2026

Javier pidió documentar el trabajo con el formato de la primera entrega y responder al enunciado del Proyecto Integral II. El resultado es [docs/TimeForge-Proyecto-Integral-II.docx](docs/TimeForge-Proyecto-Integral-II.docx), de nueve páginas. Sigue los apartados 3.1 a 3.6, 4, 5 y 6 del enunciado. Incluye los cambios respecto a la versión 1, las fichas de R1–R3 y O1–O3 con sus cinco puntos y el registro de doce usos de IA (Codex y Claude Code). LibreOffice lo convirtió a PDF y se revisaron todas las páginas y la numeración del índice. La fila 1 del registro, en la que Codex genera la estructura MVC, procede de la memoria del proyecto y Javier debe confirmarla.

Después se subió el mismo .docx a Google Drive de Javier convertido a Google Docs, con el título «TimeForge · Proyecto Integral II · Documento de Análisis y Diseño v2». Se leyó la copia y conserva todas las secciones, tablas y fragmentos de código. Los números del índice se calcularon para el Word y pueden variar en Google Docs. El Word de docs/ sigue siendo la fuente; si cambia, hay que volver a subirlo.

## Mejora del README · 2 de diciembre de 2026

Javier eligió ampliar el README para quien lo abre por primera vez. Se añadieron las funciones, las tecnologías y las reglas clave (monedas, precios de los descansos y ruleta). También se explica el arranque con iniciar.bat o Maven, la cuenta de administración (`ADMIN_USER` y `ADMIN_PASSWORD`, al menos 10 caracteres), el apagado, la tabla de variables de entorno, el perfil MySQL y una tabla con los documentos de docs/. Las variables y valores por defecto se contrastaron con application.properties, application-mysql.properties, AdministradorInicial e iniciar.bat. No se modificó código.

El documento del Proyecto Integral II todavía describe la ruleta con siete sectores (apartados 5 y 6 y fila 11 del registro). Hay que actualizarlo si Javier lo confirma.

## Partida rápida en videojuegos · 2 de diciembre de 2026

La pausa de 15 minutos mostraba 0 obras compatibles. Los juegos importados se guardan con sesiones de 60 minutos, y la casilla de partida rápida solo existía en el alta manual. El editor de progreso de cada videojuego tiene ahora la casilla «Partida rápida», que se guarda por usuario en `Progreso.partidaRapida` (columna `partida_rapida`, false por defecto). Según RN-09, un juego marcado entra en las pausas de 15 y 30 minutos sin depender de su duración de sesión; sin marca, solo entra en la de 60. Si la petición no trae el campo, se conserva el valor guardado. La prueba `partidaRapidaPermiteJugarEnPausasCortas` lo cubre. Pasan 53 pruebas. No se comprobó en el navegador y el JAR sigue pendiente de reempaquetar.

Javier no veía la casilla porque los servidores de los puertos 8080 y 8081 seguían ejecutando el JAR de las 9:18, anterior a los cambios. La herramienta no tuvo permiso para detenerlos, así que Javier debe cerrarlos, ejecutar `.\mvnw.cmd clean package` y volver a abrir `iniciar.bat`. El botón «Sugerir etiquetas con IA» visible en su captura confirma que la versión era antigua.

A las 12:35 Javier reinició el servidor del puerto 8080, pero con el mismo JAR de las 9:18: el servidor de pruebas del 8081 (PID 11408) seguía bloqueando el archivo y no se reempaquetó. El formularios.js servido no contenía `partidaRapida`. Hay que cerrar los dos procesos antes de ejecutar `.\mvnw.cmd clean package`.

Con permiso de Javier se cerraron los servidores de 8080 y 8081 y se regeneró el JAR con `clean package` (pasan 53 pruebas). Al lanzar iniciar.bat en segundo plano desde la herramienta no llegó a escuchar, así que se arrancó el JAR directamente sin ventana. El 8080 sirve un formularios.js con `partidaRapida`. Para detener ese servidor hay que finalizar su proceso java.exe en el Administrador de tareas.
