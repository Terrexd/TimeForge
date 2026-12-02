# Auditoría de requisitos de TimeForge · 2 de diciembre de 2026

Se revisó íntegramente la versión 1.0 de [Análisis y diseño](requisitos.txt), desde 6.1 hasta 6.16.5, frente a la rama main en el commit `1406e4a`. Esta revisión sustituye a la del 30 de noviembre: ese commit posterior corrigió varias diferencias que la auditoría anterior había señalado. La evidencia de inferencia real está en [Implementación v2](implementacion-v2.md).

## Resultado de las pruebas

`.\mvnw.cmd test` ejecutó 44 pruebas: 42 aprobadas y **2 con error**, `cooperativesRequireConsentAndChargeBothAtomically` y `missingCommonCatalogRollsBackBothWallets`.

**Causa.** El commit `1406e4a` declaró en `Amistad` las relaciones con `Usuario` sobre `sender_id` y `receiver_id`, de modo que Hibernate crea claves foráneas hacia `tf_user`. `ServicioSocial.request` guarda la amistad nueva antes de asignar el emisor y el receptor. El INSERT lleva `receiver_id = 0` y la base lo rechaza. En la aplicación esto impide enviar solicitudes de amistad a cuentas con las que nunca hubo una solicitud anterior. Por tanto, RF-21, RF-22, CU-09 y RN-06 quedan bloqueados para amistades nuevas.

**Segundo fallo, encontrado en el navegador.** La lista de amigos (`GET /api/friends`) devolvía error 500 en cuanto existía una solicitud. Las relaciones LAZY de `Amistad` hacían que `buscarPorId(Usuario)` devolviera un proxy con `id` nulo. Se corrigió el 2 de diciembre pasándolas a EAGER, con una prueba de regresión. Pasan 50 pruebas.

## Requisitos funcionales · 6.4

| RF | Resultado | Evidencia o diferencia |
|---|---|---|
| 01 · Registro | Implementado | Nombre y correo únicos, hash y billetera inicial. El botón de registro se desactiva mientras el formulario sea inválido. |
| 02 · Sesión | Implementado | Spring Security, CSRF, logout y suspensión con pruebas. |
| 03 · Perfil | Implementado | Nombre visible, avatar y biografía. |
| 04 · Tareas | Implementado | Alta, edición y borrado de tareas pendientes sin iniciar. Categoría, prioridad y estimación validadas. |
| 05 · Temporizador | Implementado | Iniciar, pausar, reanudar, cancelar y finalizar. |
| 06 · Recompensa | Implementado | Pruebas de mínimo de cinco minutos, penalización por bloques, suelo del 20 % y límite diario. |
| 07 · Historial | Implementado | Tiempo real y desviación por tarea, además de métricas agregadas. |
| 08 · Alta de obras | Implementado | Alta manual con tipo, título, géneros y sinopsis. |
| 09 · Progreso | Implementado | Horas y plataforma, tomos y capítulos, temporadas y episodios. Nuevos campos de saga. |
| 10 · Estados | Implementado | Pendiente, En curso, En pausa y Completado. |
| 11 · Búsqueda externa | Implementado | Jikan y AniList para anime y manga. IGDB y Steam sustituyen a RAWG. Cinemeta para cine y series. Proveedores reales sin verificar en esta revisión. |
| 12 · Saldo | Implementado | Cabecera y billetera con historial. |
| 13 · Canje | Implementado | 15/80, 30/150 y 60/280 fijos en el servidor. |
| 14 · Ruleta | Implementado | Pondera la inactividad y la proximidad al final. Desde el 2 de diciembre, la ruleta individual incluye manga, cómic y libro en siete sectores. Aplica la misma compatibilidad por duración que la tirada cooperativa. |
| 15 · Saldo insuficiente | Implementado | Bloqueo en la vista y validación transaccional. |
| 16 · Fin de descanso | Implementado | Cuenta atrás, aviso y cierre en el servidor, con pausa y reanudación. |
| 17 · Justificación | Implementado | El texto guardado empieza por «Pausa de N minutos con «obra» tras «tarea»» y añade la frase del modelo. Queda resuelta la omisión de la duración. |
| 18 · Clasificación | Implementado, sin demostrar | El motor local procesa ahora `CLASSIFY` con un esquema JSON: etiquetas y ritmo Lento, Medio o Rápido. Guarda ambos campos y la ficha los muestra al reabrirla. Una prueba de integración con el motor simulado verifica que se guardan las etiquetas y el ritmo, y el respaldo ante un ritmo inválido. Falta una demostración con el modelo real. |
| 19 · Misiones | Implementado | Además de la generación bajo demanda, `CalendarioMisiones` genera retos cada lunes a las 00:00 (Madrid) para las cuentas activas con catálogo. |
| 20 · Logros | Implementado | `SAGA_COMPLETA` exige todas las entregas de una saga, que se identifica por su nombre, entrega y total. `ON_TIME` ordena por fecha de finalización. Ambos tienen prueba de integración. |
| 21 · Amigos | **Roto para solicitudes nuevas** | Búsqueda, perfil público desplegable con biografía e insignias. El alta de una solicitud falla por la clave foránea descrita arriba. |
| 22 · Cooperativo | **Bloqueado** | La lógica de intersección y doble cobro sigue intacta, pero exige una amistad aceptada que no se puede crear. |
| 23 · Administración | Implementado | Suspender, reactivar y dar de baja con anonimización. |
| 24 · Métricas IA | Implementado | Operación, estado, latencia y tokens. |

## Calidad y reglas de negocio · 6.5 y 6.6

| Requisito | Resultado |
|---|---|
| RNF-01 | BCrypt con prueba. |
| RNF-02 | El giro dura ahora 850 ms, por debajo de 1,5 s. La IA es asíncrona. Falta medir la latencia del servidor con un catálogo representativo. |
| RNF-03 | Respaldo inmediato y timeout de cinco segundos en Gemini y en el motor local. Falta simular timeout y error 500. |
| RNF-04 | Saldo visible desde Inicio y acceso al temporizador desde la pantalla principal. |
| RNF-05 | Transacciones y bloqueo por titular con pruebas de concurrencia. La prueba de liquidación cooperativa no llega a ejecutarse por el fallo de amistad. |
| RNF-06 | El motor local busca `llama-server` en Linux y macOS (`~/.timeforge/ia` o `TIMEFORGE_IA_DIR`). Solo se ha comprobado en Edge sobre Windows. |
| RNF-07 | Capas identificables. Algunas lecturas van del controlador al repositorio. |
| RN-01 / RN-08 | Saldo y costes fijos comprobados por pruebas. |
| RN-02 | Cubierta por pruebas. |
| RN-03 / RN-04 | Exclusión entre tareas y descansos. Al iniciar una tarea bloqueada se muestra ahora un modal, como pide 6.9. |
| RN-05 / RN-09 | Duración por unidad y partida rápida para juegos de 15 o 30 minutos. |
| RN-06 | Implementada, pero inalcanzable para amistades nuevas. |
| RN-07 | Caducidad semanal con prueba. |

## Casos de uso y excepciones · 6.7 a 6.9

- **CU-04, E-02.** Resuelto. La cola local guarda el ID y el instante de finalización. El servidor acepta `fin`, no admite fechas futuras ni anteriores al último inicio y liquida con ese instante. La confirmación manual usa la misma cola. Una prueba cubre el fin guardado, el fin futuro y el fin anterior al inicio.
- **CU-07.** Resuelto. La tarjeta muestra portada y progreso, y «Terminar ahora» vuelve a Mis tareas.
- **6.9, validación.** Los formularios de registro, tarea, obra y progreso desactivan el botón mientras son inválidos y marcan en rojo los campos inválidos. La reimportación avisa si la obra ya estaba.
- **6.9, recursos y permisos.** Un 403, o un 404 sobre tarea, obra o descanso, cierra el modal y vuelve a Inicio.
- **Incoherencias del texto.** Corregidas en `requisitos.txt` el 2 de diciembre. CU-04 describe el cronómetro de la tarea. CU-07 y 6.9 usan las tres modalidades fijas. RF-11 y 6.14 nombran los proveedores actuales.

## Modelo, arquitectura y tecnologías · 6.10 a 6.16

- **6.10.** Las entidades y el progreso por usuario y obra existen. Amistad declara ya las FK a Usuario. El tipo de movimiento se deduce del signo del importe y no hay columna `recompensa_estimada`. El TXT no contiene la imagen del diagrama ER.
- **6.11–6.12.** El MVC con repositorio JPA es reconocible. El TXT no incluye el diagrama de clases.
- **6.13.** Las pantallas equivalentes al prototipo de Figma existen. No se ha verificado la fidelidad visual pantalla por pantalla.
- **6.14.** Java, Maven, Spring Boot, HTML/CSS/JS, Git y JUnit están presentes. Se usa H2 por defecto. El perfil MySQL no se ha probado en un servidor real.

## Recorrido en navegador · 2 de diciembre de 2026

Se probó en Edge headless, controlado por CDP, con un JAR nuevo, H2 en memoria y el motor IA local activo. Se usaron dos cuentas, una de ellas la administrativa.

| Comprobación | Resultado |
|---|---|
| Registro y acceso | El botón está desactivado con el formulario vacío y se activa al completarlo. |
| RF-05 / RF-06 | Una tarea de 120 minutos estimados, cronometrada 5 min 5 s, da 240 monedas. |
| RF-14 / RNF-02 | La pausa de 15 minutos con un manga termina en el sector «Manga» bajo la flecha. Del clic al resultado pasan 953 ms. |
| RF-17 / RF-24 | Respuesta IA_LOCAL con la duración y la obra. ORACLE queda con estado OK, 1.018 ms y 92/47 tokens. |
| CU-07 FA-01 | «Terminar ahora» vuelve a Mis tareas. |
| RF-18 | La clasificación local guarda etiquetas y ritmo, y la ficha los muestra al reabrirla. CLASSIFY queda con estado OK en 739 ms. **La calidad es baja con Qwen 0,5B**: para una sinopsis de misterio devolvió «Poco, Sinopsis». |
| RF-21 / RF-22 / RN-06 | Solicitud, aceptación, perfil desplegable y tirada conjunta sobre la obra común. Se cobran 80 monedas a cada cuenta. |
| Consola del navegador | Sin errores. |

El primer intento encontró el error 500 de la lista de amigos, corregido en `98f17e8`. Si TimeForge se lanza desde Git Bash, el proceso llama-server termina y el Oráculo responde con el respaldo. Desde PowerShell o `iniciar.bat` funciona.

## IA desactivada para esta entrega

A petición del autor, RF-17, RF-18 y RF-24 quedan desactivados hasta el siguiente apartado, con la propiedad `timeforge.ia=false`. El descanso sigue funcionando con el mensaje predeterminado de RNF-03. El código y sus pruebas se conservan. El recorrido anterior se hizo con la IA activada.

## Decisiones pendientes

1. ~~Corregir el alta de amistades~~ Resuelto el 2 de diciembre: se asignan emisor y receptor antes de guardar y pasan las 44 pruebas.
2. ~~Lecturas en la ruleta individual~~ Resuelto: se incluyen en siete sectores y una prueba de integración lo comprueba.
3. ~~Pruebas de `fin`, `SAGA_COMPLETA`, `ON_TIME` y `CLASSIFY`~~ Resuelto: cuatro pruebas de integración y 49 pruebas aprobadas.
4. ~~Incoherencias de CU-04, CU-07, 6.9 y RAWG~~ Resuelto en `requisitos.txt`. Falta trasladarlo al documento original.
5. Mejorar la calidad de RF-18 con un modelo mayor o un prompt con ejemplos.
6. Validar MySQL, los proveedores reales, Linux y macOS, y la latencia.
