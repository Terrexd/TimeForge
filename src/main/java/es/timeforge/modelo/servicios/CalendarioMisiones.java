package es.timeforge.modelo.servicios;

import es.timeforge.modelo.repositorio.Repositorio;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Component
public class CalendarioMisiones {
    private final Repositorio repositorio;
    private final ServicioMisiones misiones;

    public CalendarioMisiones(Repositorio repositorio, ServicioMisiones misiones) {
        this.repositorio = repositorio;
        this.misiones = misiones;
    }

    @Scheduled(cron = "0 0 0 * * MON", zone = "Europe/Madrid")
    public void iniciarSemana() {
        for (long titular : repositorio.titularesConCatalogo()) misiones.generate(titular);
    }
}
