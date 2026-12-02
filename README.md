# TimeForge

TimeForge convierte el tiempo dedicado a tus tareas en monedas que puedes gastar en descansos. Durante cada descanso, la ruleta elige una obra de tu biblioteca. Proyecto intermodular de DAM de Javier Valencia Miranda.

## Qué puedes hacer

- **Tareas.** Crear, editar y borrar tareas con una estimación en minutos, y cronometrarlas con inicio, pausa, reanudación y fin.
- **Monedas y billetera.** Cada tarea cronometrada da monedas según su puntualidad. La billetera guarda todos los ingresos y gastos.
- **Biblioteca de ocio.** Videojuegos, anime, series, películas, manga, cómics y libros, con alta manual o búsqueda online y el progreso de cada obra.
- **Descansos y ruleta.** Canjear un descanso de 15, 30 o 60 minutos. La ruleta elige una obra que quepa en ese tiempo, y el descanso se puede pausar y reanudar.
- **Misiones y logros.** Misiones semanales con recompensa e insignias de constancia, puntualidad y sagas completadas.
- **Amigos.** Solicitudes de amistad, perfil público y tiradas cooperativas sobre las obras que tenéis en común.
- **Administración.** Suspender, reactivar y dar de baja cuentas, recargar la billetera de administración y consultar la base de datos.

## Tecnologías

| Capa | Tecnología |
| --- | --- |
| Servidor | Java 21 o superior, Spring Boot 3.5 (web, JPA, Security y Validation) y Maven Wrapper |
| Base de datos | H2 en archivo, en modo de compatibilidad con MySQL, o MySQL con el perfil `mysql` |
| Interfaz | HTML, CSS y JavaScript sin frameworks, servidos por Spring Boot |
| Catálogo externo | IGDB o Steam (videojuegos), AniList y Jikan (anime y manga) y Cinemeta (series y películas) |
| Pruebas | JUnit 5, Spring Boot Test y Mockito |

## Reglas clave

- **Monedas.** Una tarea da 2 monedas por minuto estimado si se han cronometrado al menos cinco minutos. Terminarla a tiempo o antes da el 100 %. Cada 5 % de retraso resta dos puntos porcentuales, con un mínimo del 20 %. Las tareas dan como máximo 1.500 monedas al día.
- **Descansos.** Cuestan 80 monedas (15 min), 150 (30 min) o 280 (60 min). No se puede iniciar un descanso con una tarea en marcha, ni una tarea durante un descanso.
- **Ruleta.** Tiene seis sectores: Anime, Videojuego, Series, Películas, Manga y Cómic. Los libros no entran en la ruleta. Un videojuego solo sale en la pausa de 60 minutos, salvo que marques **Partida rápida** en su editor de progreso: entonces también puede salir en las de 15 y 30 minutos y juegas ese tiempo. Solo participan las obras que caben en la duración del descanso. Pesan más las que llevan tiempo sin tocarse y las que están casi terminadas.

## Ejecutar el proyecto

Necesitas un JDK 21 o superior. Hay dos formas de arrancar TimeForge:

- **Doble clic en `iniciar.bat`.** Arranca el JAR de `target/` y abre el navegador cuando el servidor está listo. Si TimeForge ya está en marcha, solo abre el navegador. Antes hay que generar el JAR con `.\mvnw.cmd clean package`.
- **Desde PowerShell**, en la carpeta del proyecto:

  ```powershell
  .\mvnw.cmd spring-boot:run
  ```

Después abre [TimeForge en tu navegador](http://localhost:8080). La primera ejecución descarga las dependencias de Maven. Los datos se guardan en `.data/` con H2.

Para detener el servidor, pulsa `Ctrl + C` o cierra la ventana de la consola. H2 se cierra con él.

### Cuenta de administración

En el primer arranque no existe ninguna cuenta de administración. Para crearla, define `ADMIN_USER` y `ADMIN_PASSWORD` antes de arrancar. La contraseña necesita al menos 10 caracteres. Si ese usuario ya existe, no se modifica.

```powershell
$env:ADMIN_USER = "admin"; $env:ADMIN_PASSWORD = "una-clave-larga"; .\mvnw.cmd spring-boot:run
```

### Variables de entorno

Puedes definirlas en la consola o en un archivo `.env` en la raíz del proyecto, que no se sube a Git.

| Variable | Para qué sirve | Valor por defecto |
| --- | --- | --- |
| `PORT` | Puerto del servidor | `8080` |
| `ADMIN_USER`, `ADMIN_PASSWORD` | Crear la cuenta de administración inicial | `admin` y vacía (no se crea) |
| `DB_URL`, `DB_USER`, `DB_PASSWORD` | Conexión a la base de datos | H2 en `.data/timeforge` |
| `TIMEFORGE_IA` | Activar el Oráculo y la clasificación con IA | `false` |
| `GEMINI_API_KEY`, `GEMINI_MODEL` | Usar Gemini como modelo de IA | vacía y `gemini-2.5-flash` |
| `IGDB_CLIENT_ID`, `IGDB_CLIENT_SECRET` | Buscar videojuegos en IGDB en lugar de Steam | vacías |

### Usar MySQL

Crea la base de datos `timeforge` y un usuario con permisos para crear tablas y vistas. Después arranca con el perfil `mysql`:

```powershell
$env:DB_PASSWORD = "tu-clave"; .\mvnw.cmd spring-boot:run "-Dspring-boot.run.profiles=mysql"
```

Por defecto se conecta a `localhost:3306` con el usuario `timeforge`. Los ajustes están en `application-mysql.properties`.

## Inteligencia artificial

La IA está desactivada en esta entrega y se incorporará en el siguiente apartado. Mientras tanto, el Oráculo muestra un mensaje predeterminado en cada descanso. Se ocultan el botón **Sugerir etiquetas con IA** y las métricas de IA de Administración, y no se arranca el motor local. Para reactivarla, define `TIMEFORGE_IA=true` antes de arrancar. Si el modelo local está instalado, también se puede indicar una clave con `GEMINI_API_KEY`.

## Consultar la base de datos

Con TimeForge en marcha, inicia sesión con una cuenta de administración y abre **Administración → Consultar la base de datos**. También puedes abrir el [visor de la base de datos](http://localhost:8080/bbdd) directamente. Elige una tabla para ver sus filas en páginas de 50 registros.

El visor lee vistas SQL con nombres y columnas en español. Puedes consultar esas mismas vistas desde un cliente SQL, por ejemplo con `SELECT * FROM misiones`. Las tablas de origen conservan sus nombres para que las instalaciones existentes puedan seguir usándolas. En MySQL, el usuario que arranca la aplicación necesita permisos para crear y reemplazar vistas.

## Explorar el catálogo de ocio

En **Biblioteca de ocio → Buscar online** aparecen sugerencias al abrir el catálogo y al cambiar entre videojuegos, anime, manga, series y películas. Desplázate por la lista o busca por título. Puedes añadir varias obras seguidas. Las filas guardadas muestran **Añadida**.

Las fichas indican la campaña de un juego, los minutos por episodio de anime o serie, o la duración de una película cuando el proveedor la conoce. Para manga se estima la lectura a diez minutos por capítulo. Las series y películas proceden de Cinemeta. Anime y manga se consultan en AniList con Jikan como respaldo.

## Añadir videojuegos

Abre **Biblioteca de ocio → Buscar online**, escribe el título en **Videojuegos** y pulsa **Añadir**. Funciona con la tienda pública de Steam desde el primer arranque. La biblioteca guarda la portada disponible y muestra la estimación de la historia principal. Las horas jugadas se registran por separado.

Como opción de servidor, puedes registrar una aplicación en la [consola de Twitch](https://dev.twitch.tv/console/apps) y definir `IGDB_CLIENT_ID` e `IGDB_CLIENT_SECRET` en el archivo local `.env`. Al reiniciar, el mismo buscador consulta IGDB y obtiene la duración por identificador. Si faltan credenciales o falla la consulta a IGDB, busca en Steam.

Para juegos de Steam y fichas sin duración en IGDB, TimeForge consulta una copia local del [catálogo de HowLongToBeat recopilado para LaunchBox](https://github.com/johagan94/hltb-dataset-plugin/tree/main/dataset). Si falta una estimación fiable, muestra «Sin estimación».

## Dónde está cada cosa

| Parte | Carpeta | Qué encontrarás |
| --- | --- | --- |
| Vista | [resources/vista](src/main/resources/vista) | La página de entrada, los estilos y el JavaScript que dibuja las pantallas y recoge los clics. |
| Controlador | [controlador](src/main/java/es/timeforge/controlador) | Un controlador por tema. Recibe una petición como «crear tarea» y devuelve la respuesta a la vista. |
| Modelo | [modelo](src/main/java/es/timeforge/modelo) | Los datos y las reglas de TimeForge. En `entidades` están las clases como Tarea y Usuario. En `servicios` se calcula la recompensa y se decide cuándo se puede iniciar un descanso. |
| Persistencia e integraciones | Dentro del modelo | `repositorio` lee y guarda datos. `integraciones` conecta con el catálogo externo y el Oráculo. |

[AplicacionTimeForge.java](src/main/java/es/timeforge/AplicacionTimeForge.java) arranca el servidor. La carpeta [configuracion](src/main/java/es/timeforge/configuracion) contiene la seguridad y la creación del administrador inicial.

## Sigue una tarea desde el formulario hasta la base de datos

1. Abre [formularios.js](src/main/resources/vista/formularios.js) y busca `formularioTarea`. Ahí se muestran los campos que rellenas al crear una tarea.
2. Al pulsar **Crear tarea**, [eventos.js](src/main/resources/vista/eventos.js) recoge el envío de `task-form`. Busca `guardarTarea` para ver las dos posibilidades del formulario. Al crear envía `POST /api/tasks`. Al editar recibe el identificador de la tarea y envía `PUT /api/tasks/{id}`.
3. En [ControladorTareas.java](src/main/java/es/timeforge/controlador/ControladorTareas.java), `crearTarea` recibe los datos validados, identifica al usuario y llama al servicio.
4. En [ServicioTareas.java](src/main/java/es/timeforge/modelo/servicios/ServicioTareas.java), `crearTarea` construye una [Tarea](src/main/java/es/timeforge/modelo/entidades/Tarea.java), le asigna el usuario y pide al [Repositorio](src/main/java/es/timeforge/modelo/repositorio/Repositorio.java) que la guarde.
5. La vista vuelve a cargar las tareas. [pantallas.js](src/main/resources/vista/pantallas.js) dibuja la lista actualizada.

Si quieres cambiar **qué se ve**, empieza por la vista. Si quieres cambiar **cuántas monedas se ganan**, abre [ReglasRecompensa.java](src/main/java/es/timeforge/modelo/servicios/ReglasRecompensa.java). Las rutas y los campos que intercambian el navegador y el servidor conservan sus nombres originales, como `/api/tasks` y `estimatedMinutes`.

## Preguntas para recorrer el código en el IDE

| Si te preguntan… | Por dónde empezar | Qué seguir en el código |
| --- | --- | --- |
| ¿Dónde añadirías un campo a una tarea? | Busca `estimatedMinutes` como ejemplo en `formularioTarea`. | Sigue el campo por `guardarTarea`, el registro `DatosTarea`, el método `ServicioTareas.asignarDatos` y la entidad `Tarea`. Para mostrarlo en la lista, abre `tarjetaTarea`. |
| ¿Qué pasa al borrar una tarea? | En `tarjetaTarea`, el botón **Borrar** lleva la acción `delete-task`. | En `eventos.js`, `confirm-delete-task` envía el borrado tras confirmarlo. Busca `eliminarTarea` en el controlador y en el servicio. El servicio comprueba el propietario y exige que esté pendiente y sin cronometraje antes de llamar a `repositorio.eliminar`. |
| ¿Dónde se añade una obra a la biblioteca? | En `eventos.js`, busca `work-form` para el alta manual o `import-work` para **Buscar online**. | En `ControladorCatalogo` entran por `agregarObra` e `importarObra`. Ambos recorridos llegan a `ServicioCatalogo.guardarObraEnBiblioteca`, donde se busca o crea la ficha y se registra el progreso del usuario. |
| ¿Qué elimina la papelera de la biblioteca? | En `tarjetaObra`, fíjate en el identificador que lleva `delete-work`. | `confirm-delete-work` envía el identificador del progreso a `DELETE /api/catalog/{id}`. Sigue `eliminarObra` hasta el servicio. Allí se comprueba si hay un descanso activo con esa obra y se elimina la entrada personal. La ficha compartida sigue disponible para los demás usuarios. |

Para localizar otra función, abre el [directorio de controladores](src/main/java/es/timeforge/controlador) y elige el tema, por ejemplo `ControladorDescansos`, `ControladorSocial` o `ControladorAdministracion`. Dentro del método, usa **Ir a la definición** sobre la llamada al servicio para saltar a la regla que se aplica. Si partes de un botón, busca su `data-action` en [eventos.js](src/main/resources/vista/eventos.js) para localizar la petición que lo conecta con el controlador.

## Pruebas y requisitos

Para ejecutar las [pruebas](src/test/java/es/timeforge) usa `.\mvnw.cmd test`. Para generar el archivo que utiliza `iniciar.bat`, ejecuta `.\mvnw.cmd clean package`.

## Documentación

| Documento | Contenido |
| --- | --- |
| [Proyecto Integral II](docs/TimeForge-Proyecto-Integral-II.docx) | Documento de análisis y diseño v2: entorno, estructura, funcionalidades, refactorizaciones, optimizaciones y registro de uso de IA. |
| [Requisitos](docs/requisitos.txt) | Documento de análisis y requisitos de la versión 1, con las correcciones posteriores. |
| [Auditoría de requisitos](docs/auditoria-requisitos.md) | Comprobación de cada requisito frente a la aplicación y lo que queda pendiente. |
| [Evidencias de implementación](docs/implementacion-v2.md) | Detalle de las refactorizaciones y optimizaciones con su código. |
| [Prototipo de la interfaz](https://clink-epic-93348728.figma.site) | Diseño original en Figma. |
