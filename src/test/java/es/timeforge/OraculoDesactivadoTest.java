package es.timeforge;

import es.timeforge.modelo.integraciones.ClienteJson;
import es.timeforge.modelo.integraciones.ModeloLocal;
import es.timeforge.modelo.integraciones.Oraculo;
import es.timeforge.modelo.repositorio.Repositorio;
import es.timeforge.modelo.servicios.ErrorNegocio;
import java.time.Clock;
import org.junit.jupiter.api.Test;
import org.springframework.transaction.support.TransactionTemplate;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

/** Con timeforge.ia=false el Oráculo no consulta ningún modelo ni registra peticiones. */
class OraculoDesactivadoTest {

    @Test
    void respondeConElTextoPredeterminadoSinRegistrarPeticiones() {
        var cliente = mock(ClienteJson.class);
        var repositorio = mock(Repositorio.class);
        var tx = mock(TransactionTemplate.class);
        var local = mock(ModeloLocal.class);
        var oraculo = new Oraculo(cliente, repositorio, tx, Clock.systemUTC(), local, "clave", "modelo", false);

        assertFalse(oraculo.habilitada());
        var respuesta = oraculo.ask("ORACLE", "prompt", "¡Gran trabajo!");
        assertEquals(new Oraculo.Answer("¡Gran trabajo!", "FALLBACK"), respuesta);
        assertThrows(ErrorNegocio.class, () -> oraculo.classify(1, 1));
        verifyNoInteractions(cliente, repositorio, tx, local);
    }
}
