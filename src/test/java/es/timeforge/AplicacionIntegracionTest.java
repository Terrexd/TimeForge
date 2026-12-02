package es.timeforge;

import com.fasterxml.jackson.databind.*;
import es.timeforge.modelo.entidades.*;
import es.timeforge.modelo.integraciones.ClienteJson;
import es.timeforge.modelo.integraciones.ModeloLocal;
import es.timeforge.modelo.integraciones.Oraculo;
import es.timeforge.modelo.repositorio.Repositorio;
import es.timeforge.modelo.servicios.*;
import es.timeforge.modelo.DatosEntrada.*;
import java.time.*;
import java.util.*;
import java.util.concurrent.*;
import org.junit.jupiter.api.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.*;
import org.springframework.context.annotation.*;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.*;
import org.springframework.transaction.support.TransactionTemplate;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest(properties = {
        "spring.datasource.url=jdbc:h2:mem:timeforge_test;MODE=MySQL;DB_CLOSE_DELAY=-1",
        "spring.jpa.hibernate.ddl-auto=create-drop", "timeforge.gemini-key=", "timeforge.ia=true", "timeforge.ia-local=false", "timeforge.admin-user=",
        "timeforge.admin-password=",
        "IGDB_CLIENT_ID=cliente-prueba", "IGDB_CLIENT_SECRET=secreto-prueba" })
@AutoConfigureMockMvc
@Import(AplicacionIntegracionTest.TestTime.class)
class AplicacionIntegracionTest {
    static class MutableClock extends Clock {
        volatile Instant instant = Instant.parse("2026-11-16T09:00:00Z");

        @Override
        public Instant instant() {
            return instant;
        }

        @Override
        public ZoneId getZone() {
            return ZoneOffset.UTC;
        }

        @Override
        public Clock withZone(ZoneId z) {
            return Clock.fixed(instant, z);
        }

        void advance(long seconds) {
            instant = instant.plusSeconds(seconds);
        }
    }

    @TestConfiguration
    static class TestTime {
        @Bean
        @Primary
        ClienteJson catalogoSimulado(ObjectMapper json) {
            return new ClienteJson(json) {
                @Override
                public JsonNode tokenTwitch(String id, String secreto) throws Exception {
                    assertEquals("cliente-prueba", id);
                    assertEquals("secreto-prueba", secreto);
                    return json.readTree("{\"access_token\":\"token-prueba\",\"expires_in\":3600}");
                }

                @Override
                public JsonNode consultaIgdb(String recurso, String id, String token, String consulta) throws Exception {
                    assertEquals("token-prueba", token);
                    if (recurso.equals("game_time_to_beats")) {
                        assertTrue(consulta.contains("game_id = (101"));
                        return json.readTree("[{\"game_id\":101,\"hastily\":45000}]");
                    }
                    assertEquals("games", recurso);
                    String juego = "{\"id\":101,\"name\":\"Juego sin coincidencia local\",\"cover\":{\"image_id\":\"portada101\"}}";
                    if (consulta.contains("where id = 101;")) return json.readTree("[" + juego + "]");
                    if (consulta.contains("Cyberpunk")) throw new java.io.IOException("IGDB fuera de servicio");
                    assertTrue(consulta.contains("search \"Juego\";"));
                    return json.readTree("[" + juego + ",{\"id\":102,\"name\":\"Juego sin campaña\"}]");
                }

                @Override
                public JsonNode get(String url) throws Exception {
                    return switch (url) {
                    case "https://cinemeta-catalogs.strem.io/top/catalog/series/top.json" ->
                        json.readTree("""
                            {"metas":[{"id":"tt0012345","name":"Serie de ejemplo","year":"2024","runtime":"42 min"}]}
                            """);
                    case "https://v3-cinemeta.strem.io/meta/series/tt0012345.json" ->
                        json.readTree("""
                            {"meta":{"id":"tt0012345","name":"Serie de ejemplo","runtime":"42 min",
                                     "videos":[{"season":0,"episode":1},{"season":1,"episode":1},{"season":1,"episode":2}]}}
                            """);
                    case "https://store.steampowered.com/api/storesearch/?term=Cyberpunk+2077&l=english&cc=US" ->
                        json.readTree("""
                            {"items":[{"id":1091500,"name":"Cyberpunk 2077"}]}
                            """);
                    case "https://store.steampowered.com/api/storesearch/?term=Assassin%27s+Creed+Unity&l=english&cc=US" ->
                        json.readTree("""
                            {"items":[{"id":324331,"name":"Assassin’s Creed Unity Revolutionary Armaments Pack"},
                                      {"id":289650,"name":"Assassin's Creed® Unity"}]}
                            """);
                    case "https://store.steampowered.com/api/appdetails?appids=1091500&l=english&cc=US" ->
                        json.readTree("""
                            {"1091500":{"success":true,"data":{"name":"Cyberpunk 2077","genres":[{"description":"RPG"}]}}}
                            """);
                    default -> throw new AssertionError("Petición inesperada al catálogo de prueba");
                    };
                }

                @Override
                public byte[] cover(String url) {
                    assertTrue(url.equals("https://cdn.akamai.steamstatic.com/steam/apps/1091500/header.jpg")
                            || url.equals("https://cdn.akamai.steamstatic.com/steam/apps/289650/header.jpg")
                            || url.equals("https://images.igdb.com/igdb/image/upload/t_cover_big/portada101.jpg"));
                    return new byte[]{(byte) 0xff, (byte) 0xd8, (byte) 0xff};
                }
            };
        }

        @Bean
        @Primary
        MutableClock testClock() {
            return new MutableClock();
        }
    }

    @Autowired
    MockMvc mvc;

    @Test
    void recargaAdministrativaProtegeSaldoYRegistraMovimiento() throws Exception {
        var cuenta = account();
        int inicial = balance(cuenta.id);
        var identidad = org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user(cuenta.username);
        String ruta = "/api/admin/billetera/recargas";
        mvc.perform(post(ruta).with(identidad).with(csrf()).contentType("application/json")
                .content("{\"cantidad\":2000}")).andExpect(status().isForbidden());
        var admin = identidad.roles("ADMIN");
        mvc.perform(post(ruta).with(admin).with(csrf()).contentType("application/json")
                .content("{\"cantidad\":2000}")).andExpect(status().isOk());
        for (String cantidad : List.of("0", "-1", "1.5", "2147483647"))
            mvc.perform(post(ruta).with(admin).with(csrf()).contentType("application/json")
                    .content("{\"cantidad\":" + cantidad + "}")).andExpect(status().isBadRequest());
        assertEquals(inicial + 2000, balance(cuenta.id));
        mvc.perform(get("/api/wallet").with(admin)).andExpect(jsonPath("$.movements[0].amount").value(2000))
                .andExpect(jsonPath("$.movements[0].concept").value("Recarga administrativa"));
    }

    @Test
    void visorDeDatosRestringeElAccesoYConsultaTodasLasVistas() throws Exception {
        var cuenta = account();
        task(cuenta.id, 30);
        var admin = org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user(cuenta.username).roles("ADMIN");
        var usuario = org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user("usuario");
        mvc.perform(get("/bbdd")).andExpect(forwardedUrl("/bbdd.html"));
        mvc.perform(get("/api/admin/bbdd/tareas")).andExpect(status().isUnauthorized());
        mvc.perform(get("/api/admin/bbdd/tareas").with(usuario)).andExpect(status().isForbidden());
        var lista = mvc.perform(get("/api/admin/bbdd").with(admin)).andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        for (var vista : new ObjectMapper().readTree(lista)) {
            mvc.perform(get("/api/admin/bbdd/" + vista.asText()).with(admin)).andExpect(status().isOk())
                    .andExpect(jsonPath("$.columnas[0]").exists());
        }
        mvc.perform(get("/api/admin/bbdd/tf_user").with(admin)).andExpect(status().isNotFound());
    }
    @Autowired
    ObjectMapper json;
    @Autowired
    ServicioUsuarios accounts;
    @Autowired
    ServicioTareas tasks;
    @Autowired
    ServicioCatalogo catalog;
    @Autowired
    ServicioMisiones missions;
    @Autowired
    ServicioDescansos rests;
    @Autowired
    ServicioSocial social;
    @Autowired
    ServicioCooperativo coop;
    @Autowired
    Repositorio repositorio;
    @Autowired
    TransactionTemplate tx;
    @Autowired
    MutableClock clock;

    @BeforeEach
    void resetClock() {
        clock.instant = Instant.parse("2026-11-16T09:00:00Z");
    }

    /** Sustituye a llama.cpp: sin configurar responde como si el motor local no existiera. */
    @MockitoBean
    ModeloLocal modeloLocal;
    @Autowired
    Oraculo oraculo;

    private void cronometrar(long user, Tarea tarea, long segundos) {
        tasks.aplicarAccion(user, tarea.id, "start");
        clock.advance(segundos);
        tasks.aplicarAccion(user, tarea.id, "complete");
    }

    private List<String> logros(long user) {
        return tx.execute(s -> repositorio.insignias(user).stream().map(i -> i.code).toList());
    }

    @Test
    void finalizacionSinConexionLiquidaConElInstanteGuardado() {
        var a = account();
        var tarea = task(a.id, 30);
        tasks.aplicarAccion(a.id, tarea.id, "start");
        Instant inicio = clock.instant();
        // El cliente terminó a los 20 minutos, pero la red volvió una hora después.
        clock.advance(3600);
        var hecha = tasks.aplicarAccion(a.id, tarea.id, "complete", inicio.plusSeconds(1200));
        assertEquals(1200, hecha.elapsedSeconds);
        assertEquals(inicio.plusSeconds(1200), hecha.completedAt);
        assertEquals(60, hecha.coins);

        // Un instante futuro se limita al reloj del servidor.
        var futura = task(a.id, 30);
        tasks.aplicarAccion(a.id, futura.id, "start");
        clock.advance(600);
        var limitada = tasks.aplicarAccion(a.id, futura.id, "complete", clock.instant().plusSeconds(3600));
        assertEquals(600, limitada.elapsedSeconds);

        // No se admite un fin anterior al último inicio del cronómetro.
        var anterior = task(a.id, 30);
        tasks.aplicarAccion(a.id, anterior.id, "start");
        Instant antesDelInicio = clock.instant().minusSeconds(60);
        assertThrows(ErrorNegocio.class, () -> tasks.aplicarAccion(a.id, anterior.id, "complete", antesDelInicio));
    }

    @Test
    void rachaPuntualSigueElOrdenDeFinalizacion() {
        var a = account();
        var primera = task(a.id, 10);
        var segunda = task(a.id, 10);
        var tercera = task(a.id, 10);
        var ultimaCreada = task(a.id, 10);
        // La tarea de mayor ID se termina primero y con retraso; las tres siguientes, a tiempo.
        cronometrar(a.id, ultimaCreada, 900);
        cronometrar(a.id, primera, 400);
        cronometrar(a.id, segunda, 400);
        assertFalse(logros(a.id).contains("ON_TIME"));
        cronometrar(a.id, tercera, 400);
        assertTrue(logros(a.id).contains("ON_TIME"));
    }

    @Test
    void sagaCompletaExigeTodasLasEntregas() {
        var a = account();
        String saga = "Trilogía " + a.id;
        var uno = work(a.id, "Saga uno " + a.id, 10);
        var dos = work(a.id, "Saga dos " + a.id, 10);
        var suelta = work(a.id, "Obra suelta " + a.id, 10);
        catalog.actualizarProgreso(a.id, uno.id, new DatosProgreso(EstadoProgreso.COMPLETED, 20, 0, 0, "", saga, 1, 3));
        catalog.actualizarProgreso(a.id, dos.id, new DatosProgreso(EstadoProgreso.COMPLETED, 20, 0, 0, "", saga, 2, 3));
        catalog.actualizarProgreso(a.id, suelta.id, new DatosProgreso(EstadoProgreso.COMPLETED, 20, 0, 0, ""));
        // Tres obras completadas no bastan si a la saga le falta una entrega.
        assertTrue(logros(a.id).contains("COLLECTOR"));
        assertFalse(logros(a.id).contains("SAGA_COMPLETA"));
        var tres = work(a.id, "Saga tres " + a.id, 10);
        catalog.actualizarProgreso(a.id, tres.id,
                new DatosProgreso(EstadoProgreso.COMPLETED, 20, 0, 0, "", saga.toUpperCase(), 3, 3));
        assertTrue(logros(a.id).contains("SAGA_COMPLETA"));
    }

    @Test
    void clasificacionLocalGuardaEtiquetasYRitmo() throws Exception {
        var a = account();
        var p = work(a.id, "Clasificable " + a.id, 10);
        when(modeloLocal.configurado()).thenReturn(true);
        when(modeloLocal.generar(eq("CLASSIFY"), anyString())).thenReturn(json.readTree("""
                {"choices":[{"message":{"content":"{\\"etiquetas\\":\\"aventura, amistad\\",\\"ritmo\\":\\"Rápido\\"}"}}],
                 "usage":{"prompt_tokens":50,"completion_tokens":12}}
                """));
        var respuesta = oraculo.classify(a.id, p.id);
        assertEquals("IA_LOCAL", respuesta.source());
        assertEquals("aventura, amistad|Rápido", etiquetasYRitmo(p.id));

        // Un ritmo fuera de Lento, Medio o Rápido activa el respaldo y conserva la clasificación anterior.
        when(modeloLocal.generar(eq("CLASSIFY"), anyString())).thenReturn(json.readTree("""
                {"choices":[{"message":{"content":"{\\"etiquetas\\":\\"misterio\\",\\"ritmo\\":\\"Frenético\\"}"}}]}
                """));
        assertEquals("FALLBACK", oraculo.classify(a.id, p.id).source());
        assertEquals("aventura, amistad|Rápido", etiquetasYRitmo(p.id));
    }

    private String etiquetasYRitmo(long progreso) {
        return tx.execute(s -> {
            var obra = repositorio.buscarPorId(Progreso.class, progreso).work;
            return obra.tags + "|" + obra.pace;
        });
    }

    private Usuario account() {
        String name = "u" + UUID.randomUUID().toString().replace("-", "");
        return accounts.register(new Registro(name, name + "@example.com", "Password-2026!"));
    }

    private Tarea task(long user, int minutes) {
        return tasks.crearTarea(user,
                new DatosTarea("Estudiar Java", "Servicios y persistencia", "ESTUDIO", "ALTA", minutes));
    }

    private Progreso work(long user, String title, int duration) {
        return catalog.agregarObra(user, new DatosObra(title, TipoMedio.ANIME, "Una historia de aventuras",
                "Aventura", 20, duration, false));
    }

    private int balance(long user) {
        return tx.execute(s -> repositorio.billetera(user).balance);
    }

    private void fund(long user) {
        var t = task(user, 120);
        tasks.aplicarAccion(user, t.id, "start");
        clock.advance(300);
        tasks.aplicarAccion(user, t.id, "complete");
    }

    private MockHttpSession login(Usuario a) throws Exception {
        return (MockHttpSession) mvc
                .perform(post("/api/auth/login").with(csrf()).param("username", a.username).param("password",
                        "Password-2026!"))
                .andExpect(status().isOk()).andReturn().getRequest().getSession(false);
    }

    private JsonNode body(MvcResult result) throws Exception {
        return json.readTree(result.getResponse().getContentAsString());
    }

    @Test
    void pasosEnLaTarjetaRespetanLimitesYConservanLosDetalles() throws Exception {
        var usuario = account();
        var sesion = login(usuario);
        var p = catalog.agregarObra(usuario.id, new DatosObra("Cowboy Bebop", TipoMedio.ANIME, "", "", 26, 24, false));
        catalog.actualizarProgreso(usuario.id, p.id, new DatosProgreso(EstadoProgreso.IN_PROGRESS, 25, 0, 1, "TV"));
        String ruta = "/api/catalog/" + p.id + "/paso";
        for (int i = 0; i < 2; i++) {
            mvc.perform(post(ruta).session(sesion).with(csrf()).param("paso", "1"))
                    .andExpect(status().isOk()).andExpect(jsonPath("$.currentUnits").value(26))
                    .andExpect(jsonPath("$.state").value("COMPLETED"));
        }
        mvc.perform(post(ruta).session(sesion).with(csrf()).param("paso", "-1"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.currentUnits").value(25))
                .andExpect(jsonPath("$.state").value("IN_PROGRESS")).andExpect(jsonPath("$.season").value(1))
                .andExpect(jsonPath("$.platform").value("TV"));
    }

    @Test
    void explorarSeriesSinTituloYAnadirConDuracionYEpisodios() throws Exception {
        var sesion = login(account());
        mvc.perform(get("/api/catalog/search").session(sesion).param("source", "CINE_SERIES"))
                .andExpect(status().isOk()).andExpect(jsonPath("$[0].id").value(12345))
                .andExpect(jsonPath("$[0].minutos").value(42));
        mvc.perform(post("/api/catalog/import").session(sesion).with(csrf()).contentType("application/json")
                .content("{\"source\":\"CINE_SERIES\",\"externalId\":12345}"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.work.type").value("SERIES"))
                .andExpect(jsonPath("$.work.minutesPerUnit").value(42)).andExpect(jsonPath("$.work.totalUnits").value(2));
    }

    @Test
    void buscarVideojuegoEImportarloCuandoFallaIgdb() throws Exception {
        var sesion = login(account());
        var resultado = mvc.perform(get("/api/catalog/search").session(sesion)
                .param("source", "VIDEOJUEGOS").param("q", "Cyberpunk 2077"))
                .andExpect(status().isOk()).andExpect(jsonPath("$[0].title").value("Cyberpunk 2077"))
                .andExpect(jsonPath("$[0].imagen").value("https://cdn.akamai.steamstatic.com/steam/apps/1091500/header.jpg"))
                .andExpect(jsonPath("$[0].horasHistoriaPrincipal").value(26.0))
                .andReturn();
        var juego = body(resultado).get(0);
        String seleccion = json.writeValueAsString(Map.of("source", juego.get("source").asText(),
                "externalId", juego.get("id").asLong()));
        mvc.perform(post("/api/catalog/import").session(sesion).with(csrf())
                .contentType("application/json").content(seleccion)).andExpect(status().isOk());
        mvc.perform(get("/api/catalog").session(sesion)).andExpect(status().isOk())
                .andExpect(jsonPath("$[0].work.title").value("Cyberpunk 2077"))
                .andExpect(jsonPath("$[0].work.source").value("STEAM"))
                .andExpect(jsonPath("$[0].work.type").value("GAME"))
                .andExpect(jsonPath("$[0].work.horasHistoriaPrincipal").value(26.0));
    }

    @Test
    void igdbAsociaHorasAlIdYEnriqueceUnaFichaGuardadaSinPerderProgreso() throws Exception {
        var usuario = account();
        var sesion = login(usuario);
        var progreso = catalog.agregarObra(usuario.id, new DatosObra("Juego sin coincidencia local", TipoMedio.GAME,
                "", "", 0, 60, false));
        catalog.actualizarProgreso(usuario.id, progreso.id, new DatosProgreso(EstadoProgreso.IN_PROGRESS, 4, 0, 0, ""));
        mvc.perform(get("/api/catalog/search").session(sesion).param("source", "VIDEOJUEGOS").param("q", "Juego"))
                .andExpect(status().isOk()).andExpect(jsonPath("$[0].horasHistoriaPrincipal").value(12.5))
                .andExpect(jsonPath("$[1].horasHistoriaPrincipal").doesNotExist());
        mvc.perform(post("/api/catalog/import").session(sesion).with(csrf())
                .contentType("application/json").content("{\"source\":\"IGDB\",\"externalId\":101}"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.id").value(progreso.id));
        mvc.perform(get("/api/catalog").session(sesion)).andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1)).andExpect(jsonPath("$[0].currentUnits").value(4))
                .andExpect(jsonPath("$[0].work.horasHistoriaPrincipal").value(12.5))
                .andExpect(jsonPath("$[0].work.source").value("IGDB"));
        mvc.perform(get("/api/covers/" + progreso.work.id).session(sesion)).andExpect(status().isOk())
                .andExpect(content().contentType("image/jpeg"));
    }

    @Test
    void unityImportadoMuestraDuracionYGuardaLaPortadaAlAbrirSuTarjeta() throws Exception {
        var usuario = account();
        var sesion = login(usuario);
        var anterior = catalog.guardarObraEnBiblioteca(usuario.id, new DatosObra("Assassin's Creed Unity", TipoMedio.GAME,
                "", "", 0, 60, false), "RAWG", "1970", null, null);
        long id = anterior.work.id;
        mvc.perform(get("/api/catalog").session(sesion)).andExpect(status().isOk())
                .andExpect(jsonPath("$[0].work.horasHistoriaPrincipal").value(17.2));
        mvc.perform(get("/api/covers/" + id).session(sesion)).andExpect(status().isOk())
                .andExpect(content().contentType("image/jpeg"));
        assertNotNull(tx.execute(s -> repositorio.buscarPorId(Obra.class, id).cover));
    }

    @Test
    void juegoManualConservaHorasJugadasYRecuperaPortada() throws Exception {
        var usuario = account();
        var sesion = login(usuario);
        var progreso = catalog.agregarObra(usuario.id, new DatosObra("Cyberpunk 2077", TipoMedio.GAME,
                "", "", 12, 15, false));
        catalog.actualizarProgreso(usuario.id, progreso.id, new DatosProgreso(EstadoProgreso.IN_PROGRESS, 32, 0, 0, ""));
        mvc.perform(get("/api/catalog").session(sesion)).andExpect(status().isOk())
                .andExpect(jsonPath("$[0].work.horasHistoriaPrincipal").value(26.0))
                .andExpect(jsonPath("$[0].currentUnits").value(32));
        mvc.perform(get("/api/covers/" + progreso.work.id).session(sesion)).andExpect(status().isOk())
                .andExpect(content().contentType("image/jpeg"));
        assertNotNull(tx.execute(s -> repositorio.buscarPorId(Obra.class, progreso.work.id).cover));
    }

    @Test
    void registrationHashesPasswordAndCreatesZeroWallet() {
        var a = account();
        assertNotEquals("Password-2026!", a.passwordHash);
        assertTrue(a.passwordHash.startsWith("$2"));
        assertEquals(0, balance(a.id));
        assertThrows(ErrorNegocio.class,
                () -> accounts.register(new Registro(a.username, a.email, "Password-2026!")));
    }

    @Test
    void loginAndProfileDoNotLeakSecrets() throws Exception {
        var a = account();
        var session = login(a);
        var result = body(
                mvc.perform(get("/api/me").session(session)).andExpect(status().isOk()).andReturn());
        assertFalse(result.has("passwordHash"));
        assertEquals(0, result.path("balance").asInt());
        mvc.perform(post("/api/auth/logout").session(session).with(csrf())).andExpect(status().isNoContent());
    }

    @Test
    void authenticationCsrfValidationAndAdminBoundary() throws Exception {
        mvc.perform(get("/api/tasks")).andExpect(status().isUnauthorized());
        var a = account();
        var session = login(a);
        mvc.perform(post("/api/tasks").session(session).contentType("application/json").content("{}"))
                .andExpect(status().isForbidden());
        mvc.perform(post("/api/tasks").session(session).with(csrf()).contentType("application/json").content(
                "{\"title\":\"\",\"category\":\"ESTUDIO\",\"priority\":\"ALTA\",\"estimatedMinutes\":0}"))
                .andExpect(status().isBadRequest());
        mvc.perform(get("/api/admin/ai").session(session)).andExpect(status().isForbidden());
    }

    @Test
    void timerPauseExcludesIdleTimeAndCompletionIsIdempotent() {
        var a = account();
        var t = task(a.id, 10);
        tasks.aplicarAccion(a.id, t.id, "start");
        clock.advance(180);
        tasks.aplicarAccion(a.id, t.id, "pause");
        clock.advance(600);
        tasks.aplicarAccion(a.id, t.id, "start");
        clock.advance(120);
        var done = tasks.aplicarAccion(a.id, t.id, "complete");
        assertEquals(300, done.elapsedSeconds);
        assertEquals(20, done.coins);
        tasks.aplicarAccion(a.id, t.id, "complete");
        assertEquals(20, balance(a.id));
        assertEquals(1, tx.execute(s -> repositorio.movimientos(a.id).size()).intValue());
    }

    @Test
    void manualCompletionAndCancellationDoNotMintCoins() {
        var a = account();
        var manual = task(a.id, 60);
        assertEquals(0, tasks.aplicarAccion(a.id, manual.id, "complete").coins);
        var t = task(a.id, 60);
        tasks.aplicarAccion(a.id, t.id, "start");
        clock.advance(600);
        tasks.aplicarAccion(a.id, t.id, "cancel");
        assertEquals(0, tasks.aplicarAccion(a.id, t.id, "complete").coins);
        assertEquals(0, balance(a.id));
    }

    @Test
    void ownersCannotAccessEachOthersTasks() throws Exception {
        var a = account();
        var b = account();
        var t = task(a.id, 20);
        var session = login(b);
        mvc.perform(post("/api/tasks/" + t.id + "/start").session(session).with(csrf()))
                .andExpect(status().isNotFound());
        assertThrows(ErrorNegocio.class,
                () -> tasks.editarTarea(b.id, t.id, new DatosTarea("Otro", "", "ESTUDIO", "ALTA", 10)));
    }

    @Test
    void estimatesCannotChangeAfterTimerStarts() {
        var a = account();
        var t = task(a.id, 20);
        tasks.aplicarAccion(a.id, t.id, "start");
        tasks.aplicarAccion(a.id, t.id, "pause");
        assertThrows(ErrorNegocio.class,
                () -> tasks.editarTarea(a.id, t.id, new DatosTarea("Trampa", "", "ESTUDIO", "ALTA", 720)));
    }

    @Test
    void listaDeAmigosMuestraElPerfilDeAmbasPartes() {
        var a = account();
        var b = account();
        social.request(a.id, b.username);
        // Cada listado carga las amistades con sus usuarios; el perfil debe conservar el id del otro.
        var recibida = social.list(b.id).getFirst();
        assertEquals(true, recibida.get("incoming"));
        assertEquals(a.id, ((Map<?, ?>) recibida.get("profile")).get("id"));
        var enviada = social.list(a.id).getFirst();
        assertEquals(b.id, ((Map<?, ?>) enviada.get("profile")).get("id"));
    }

    @Test
    void individualRouletteCanAssignReading() {
        var a = account();
        fund(a.id);
        var manga = catalog.agregarObra(a.id, new DatosObra("Lectura breve" + a.id, TipoMedio.MANGA,
                "Una historia corta", "Aventura", 30, 10, false));
        assertArrayEquals(new int[] { 15, 30, 60 }, manga.getPausasCompatibles());
        var r = rests.spin(a.id, 15, null);
        assertEquals(manga.work.id, r.work.id);
    }

    @Test
    void partidaRapidaPermiteJugarEnPausasCortas() {
        var a = account();
        fund(a.id);
        var juego = catalog.agregarObra(a.id, new DatosObra("Juego pendiente" + a.id, TipoMedio.GAME,
                "", "Acción", 0, 60, false));
        assertArrayEquals(new int[] { 60 }, juego.getPausasCompatibles());
        assertThrows(ErrorNegocio.class, () -> rests.spin(a.id, 15, null));
        juego = catalog.actualizarProgreso(a.id, juego.id, new DatosProgreso(EstadoProgreso.PENDING, 0, 0, 0, "",
                null, null, null, true));
        assertArrayEquals(new int[] { 15, 30, 60 }, juego.getPausasCompatibles());
        // Otra actualización sin el campo conserva la marca.
        juego = catalog.actualizarProgreso(a.id, juego.id, new DatosProgreso(EstadoProgreso.IN_PROGRESS, 1, 0, 0, ""));
        assertTrue(juego.partidaRapida);
        assertEquals(juego.work.id, rests.spin(a.id, 15, null).work.id);
    }

    @Test
    void losLibrosNoEntranEnLaRuleta() {
        var a = account();
        fund(a.id);
        var libro = catalog.agregarObra(a.id, new DatosObra("Novela" + a.id, TipoMedio.BOOK,
                "Una novela", "Drama", 30, 10, false));
        assertArrayEquals(new int[0], libro.getPausasCompatibles());
        assertThrows(ErrorNegocio.class, () -> rests.spin(a.id, 15, null));
    }

    @Test
    void activeTaskAndRestAreExclusive() {
        var a = account();
        fund(a.id);
        work(a.id, "Exclusividad" + a.id, 10);
        var t = task(a.id, 10);
        var second = task(a.id, 10);
        tasks.aplicarAccion(a.id, t.id, "start");
        assertThrows(ErrorNegocio.class, () -> tasks.aplicarAccion(a.id, second.id, "start"));
        assertThrows(ErrorNegocio.class, () -> rests.spin(a.id, 15, null));
        tasks.aplicarAccion(a.id, t.id, "pause");
        var r = rests.spin(a.id, 15, null);
        assertThrows(ErrorNegocio.class, () -> tasks.aplicarAccion(a.id, t.id, "start"));
        rests.finish(a.id, r.id, true);
        assertEquals(160, balance(a.id));
        tasks.aplicarAccion(a.id, t.id, "start");
    }

    @Test
    void insufficientOrIncompatibleCatalogNeverCharges() {
        var a = account();
        work(a.id, "Larga" + a.id, 45);
        assertThrows(ErrorNegocio.class, () -> rests.spin(a.id, 15, null));
        assertEquals(0, balance(a.id));
        fund(a.id);
        assertThrows(ErrorNegocio.class, () -> rests.spin(a.id, 15, null));
        assertEquals(240, balance(a.id));
    }

    @Test
    void dailyCapIsAppliedAcrossTasksAndResetsNextDay() {
        var a = account();
        for (int i = 0; i < 2; i++) {
            var t = task(a.id, 720);
            tasks.aplicarAccion(a.id, t.id, "start");
            clock.advance(300);
            tasks.aplicarAccion(a.id, t.id, "complete");
        }
        assertEquals(1500, balance(a.id));
        clock.advance(86400);
        fund(a.id);
        assertEquals(1740, balance(a.id));
    }

    @Test
    void progressBoundsDuplicatesAndAutomaticBadges() {
        var a = account();
        var p = work(a.id, "Libro" + a.id, 10);
        assertThrows(ErrorNegocio.class, () -> work(a.id, "Libro" + a.id, 10));
        assertThrows(ErrorNegocio.class, () -> catalog.actualizarProgreso(a.id, p.id,
                new DatosProgreso(EstadoProgreso.IN_PROGRESS, 21, 0, 0, "")));
        catalog.actualizarProgreso(a.id, p.id, new DatosProgreso(EstadoProgreso.COMPLETED, 20, 2, 0, ""));
        assertTrue(tx.<Boolean>execute(
                s -> repositorio.insignias(a.id).stream().anyMatch(b -> b.code.equals("FINISHER"))));
    }

    @Test
    void missionClaimIsOnceOnlyAndExpiresAtMadridWeekBoundary() {
        var a = account();
        var p = work(a.id, "Misión" + a.id, 10);
        var m = missions.generate(a.id).getFirst();
        catalog.actualizarProgreso(a.id, p.id, new DatosProgreso(EstadoProgreso.IN_PROGRESS, 3, 0, 0, ""));
        missions.claim(a.id, m.id);
        assertEquals(40, balance(a.id));
        assertThrows(ErrorNegocio.class, () -> missions.claim(a.id, m.id));
        var b = account();
        var p2 = work(b.id, "Caduca" + b.id, 10);
        var m2 = missions.generate(b.id).getFirst();
        catalog.actualizarProgreso(b.id, p2.id, new DatosProgreso(EstadoProgreso.IN_PROGRESS, 3, 0, 0, ""));
        clock.instant = m2.expiresAt;
        assertThrows(ErrorNegocio.class, () -> missions.claim(b.id, m2.id));
        assertEquals(0, balance(b.id));
    }

    @Test
    void cooperativesRequireConsentAndChargeBothAtomically() throws Exception {
        var a = account();
        var b = account();
        fund(a.id);
        fund(b.id);
        String title = "Compartido" + a.id;
        work(a.id, title, 10);
        work(b.id, title, 10);
        var f = social.request(a.id, b.username);
        social.decide(b.id, f.id, true);
        var i = coop.invite(a.id, b.id, 15);
        assertEquals(240, balance(a.id));
        assertEquals(240, balance(b.id));
        assertThrows(ErrorNegocio.class, () -> coop.decide(a.id, i.id, true));
        coop.decide(b.id, i.id, true);
        assertEquals(160, balance(a.id));
        assertEquals(160, balance(b.id));
        var ar = rests.history(a.id).getFirst();
        var br = rests.history(b.id).getFirst();
        assertEquals(ar.work.id, br.work.id);
        assertThrows(ErrorNegocio.class, () -> coop.decide(b.id, i.id, true));
        var session = login(a);
        mvc.perform(post("/api/rests").session(session).with(csrf()).contentType("application/json")
                .content("{\"minutes\":15,\"friendId\":" + b.id + "}")).andExpect(status().isBadRequest());
    }

    @Test
    void missingCommonCatalogRollsBackBothWallets() {
        var a = account();
        var b = account();
        fund(a.id);
        fund(b.id);
        work(a.id, "Solo A" + a.id, 10);
        work(b.id, "Solo B" + b.id, 10);
        var f = social.request(a.id, b.username);
        social.decide(b.id, f.id, true);
        var i = coop.invite(a.id, b.id, 15);
        assertThrows(ErrorNegocio.class, () -> coop.decide(b.id, i.id, true));
        assertEquals(240, balance(a.id));
        assertEquals(240, balance(b.id));
    }

    @Test
    void concurrentCompletionCannotDoubleCredit() throws Exception {
        var a = account();
        var t = task(a.id, 40);
        tasks.aplicarAccion(a.id, t.id, "start");
        clock.advance(300);
        try (var executor = Executors.newFixedThreadPool(2)) {
            var gate = new CountDownLatch(1);
            var first = executor.submit(() -> {
                gate.await();
                return tasks.aplicarAccion(a.id, t.id, "complete");
            });
            var second = executor.submit(() -> {
                gate.await();
                return tasks.aplicarAccion(a.id, t.id, "complete");
            });
            gate.countDown();
            first.get(10, TimeUnit.SECONDS);
            second.get(10, TimeUnit.SECONDS);
        }
        assertEquals(80, balance(a.id));
        assertEquals(1, tx.execute(s -> repositorio.movimientos(a.id).size()).intValue());
    }

    @Test
    void concurrentSpinsCannotOverspend() throws Exception {
        var a = account();
        fund(a.id);
        work(a.id, "Concurrencia" + a.id, 10);
        try (var executor = Executors.newFixedThreadPool(2)) {
            var gate = new CountDownLatch(1);
            Callable<Boolean> spin = () -> {
                gate.await();
                try {
                    rests.spin(a.id, 15, null);
                    return true;
                } catch (ErrorNegocio e) {
                    return false;
                }
            };
            var first = executor.submit(spin);
            var second = executor.submit(spin);
            gate.countDown();
            assertNotEquals(first.get(10, TimeUnit.SECONDS), second.get(10, TimeUnit.SECONDS));
        }
        assertEquals(160, balance(a.id));
        assertEquals(1, rests.history(a.id).size());
    }

    @Test
    void suspendedAccountsLoseAccessImmediately() throws Exception {
        var admin = account();
        tx.executeWithoutResult(s -> repositorio.buscarPorId(Usuario.class, admin.id).role = "ADMIN");
        var a = account();
        var session = login(a);
        accounts.administer(admin.id, a.id, "SUSPEND");
        mvc.perform(get("/api/me").session(session)).andExpect(status().isUnauthorized());
        accounts.administer(admin.id, a.id, "REACTIVATE");
        mvc.perform(get("/api/me").session(session)).andExpect(status().isOk());
        accounts.administer(admin.id, a.id, "DELETE");
        assertThrows(ErrorNegocio.class, () -> accounts.administer(admin.id, a.id, "REACTIVATE"));
    }

    @Test
    void oracleFallbackExistsImmediatelyAndRestExpiryReleasesWork() {
        var a = account();
        fund(a.id);
        work(a.id, "Oráculo" + a.id, 10);
        var r = rests.spin(a.id, 15, null);
        assertTrue(tx.<Boolean>execute(s -> repositorio.recomendacion(r.id).text.contains("Oráculo")));
        clock.advance(900);
        var t = task(a.id, 10);
        tasks.aplicarAccion(a.id, t.id, "start");
        assertTrue(rests.history(a.id).getFirst().completed);
    }

    @Test
    void crearEditarYBorrarTareaDesdeLaApi() throws Exception {
        var sesion = login(account());
        var alta = new DatosTarea("Repasar", "", "ESTUDIO", "MEDIA", 15);
        var creada = body(mvc.perform(post("/api/tasks").session(sesion).with(csrf())
                .contentType("application/json").content(json.writeValueAsString(alta)))
                .andExpect(status().isOk()).andReturn());
        var ruta = "/api/tasks/" + creada.required("id").asLong();
        var edicion = new DatosTarea("Repasar Java", "Colecciones", "ESTUDIO", "ALTA", 30);
        mvc.perform(put(ruta).session(sesion).with(csrf())
                .contentType("application/json").content(json.writeValueAsString(edicion)))
                .andExpect(status().isOk());
        mvc.perform(get("/api/tasks").session(sesion)).andExpect(status().isOk())
                .andExpect(jsonPath("$[0].title").value("Repasar Java"))
                .andExpect(jsonPath("$[0].estimatedMinutes").value(30));
        mvc.perform(delete(ruta).session(sesion).with(csrf())).andExpect(status().isOk());
        mvc.perform(get("/api/tasks").session(sesion)).andExpect(status().isOk())
                .andExpect(jsonPath("$").isEmpty());
    }

    @Test
    void pausarEnElUltimoSegundoDelDescanso() throws Exception {
        var usuario = account();
        fund(usuario.id);
        work(usuario.id, "Último segundo", 10);
        var sesion = login(usuario);
        var descanso = rests.spin(usuario.id, 15, null);
        var ruta = "/api/rests/" + descanso.id;
        clock.instant = descanso.endsAt.minusMillis(250);
        mvc.perform(post(ruta + "/pause").session(sesion).with(csrf()))
                .andExpect(status().isOk()).andExpect(jsonPath("$.remainingSeconds").value(1));
        clock.advance(60);
        mvc.perform(post(ruta + "/resume").session(sesion).with(csrf()))
                .andExpect(status().isOk()).andExpect(jsonPath("$.paused").value(false));
        clock.advance(1);
        mvc.perform(get("/api/rests").session(sesion)).andExpect(status().isOk())
                .andExpect(jsonPath("$[0].completed").value(true));
    }

    @Test
    void restCanBePausedAndResumed() {
        var a = account();
        fund(a.id);
        work(a.id, "Pausa" + a.id, 10);
        var r = rests.spin(a.id, 15, null);
        assertFalse(r.paused);
        assertEquals(900, r.remainingSeconds);

        // Avanzamos 300 segundos y pausamos
        clock.advance(300);
        var paused = rests.pause(a.id, r.id);
        assertTrue(paused.paused);
        assertEquals(600, paused.remainingSeconds);

        // El tiempo avanza mientras está pausado y no debe expirar
        clock.advance(1000);
        var history = rests.history(a.id);
        assertFalse(history.getFirst().completed);
        assertTrue(history.getFirst().paused);

        // Reanudar el descanso
        var resumed = rests.resume(a.id, r.id);
        assertFalse(resumed.paused);
        assertEquals(r.startedAt, resumed.startedAt);

        // Terminar el descanso restante
        clock.advance(600);
        assertTrue(rests.history(a.id).getFirst().completed);
    }
}
