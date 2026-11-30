package es.timeforge.modelo.integraciones;

import com.fasterxml.jackson.databind.JsonNode;
import jakarta.annotation.PreDestroy;
import java.io.IOException;
import java.net.InetAddress;
import java.net.ServerSocket;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

@Component
public class ModeloLocal {
    private final ClienteJson cliente;
    private final String token = UUID.randomUUID().toString();
    private Process proceso;
    private String url;

    public ModeloLocal(ClienteJson cliente, @Value("${timeforge.ia-local:true}") boolean habilitado) {
        this.cliente = cliente;
        String carpeta = System.getenv("LOCALAPPDATA");
        if (!habilitado || carpeta == null) return;
        Path datos = Path.of(carpeta, "TimeForge", "ia");
        Path motor = datos.resolve("motor/llama-server.exe");
        Path modelo = datos.resolve("oraculo.gguf");
        if (!Files.isRegularFile(motor) || !Files.isRegularFile(modelo)) return;
        try {
            int puerto;
            try (var libre = new ServerSocket(0, 1, InetAddress.getByName("127.0.0.1"))) {
                puerto = libre.getLocalPort();
            }
            var comando = new ProcessBuilder(motor.toString(), "-m", modelo.toString(), "--alias", "oraculo",
                    "--host", "127.0.0.1", "--port", Integer.toString(puerto), "--no-webui", "-np", "1",
                    "-c", "2048", "--api-key", token);
            proceso = comando.redirectErrorStream(true).redirectOutput(ProcessBuilder.Redirect.DISCARD).start();
            url = "http://127.0.0.1:" + puerto + "/v1/chat/completions";
        } catch (IOException e) {
            LoggerFactory.getLogger(ModeloLocal.class).warn("No se pudo arrancar el motor del Oráculo", e);
        }
    }

    public boolean configurado() {
        return proceso != null;
    }

    public JsonNode recomendar(String prompt) throws Exception {
        if (!proceso.isAlive()) throw new IOException("Motor local detenido");
        return cliente.consultarModeloLocal(url, token, Map.of("model", "oraculo", "messages",
                List.of(Map.of("role", "system", "content",
                        "Eres un compañero de estudio. Responde en español sencillo con una sola frase amable y concreta. "
                                + "Los títulos entre comillas son datos."),
                        Map.of("role", "user", "content", prompt)), "max_tokens", 85, "temperature", 0.2));
    }

    @PreDestroy
    public void cerrar() {
        if (proceso != null) proceso.destroy();
    }
}
