package es.timeforge.modelo.entidades;

import com.fasterxml.jackson.annotation.JsonIgnore;
import jakarta.persistence.*;
import java.time.Instant;

/**
 * Progreso individual de un usuario sobre una obra concreta de su catálogo.
 */
@Entity(name = "Progreso")
@Table(name = "media_progress", uniqueConstraints = @UniqueConstraint(columnNames = { "owner_id",
        "work_id" }))
public class Progreso extends EntidadBase {

    @ManyToOne(optional = false)
    @JsonIgnore
    public Usuario owner;

    @ManyToOne(optional = false)
    public Obra work;

    @Enumerated(EnumType.STRING)
    public EstadoProgreso state = EstadoProgreso.PENDING;

    public double currentUnits;
    public int volume;
    public int season;
    public String saga;
    public Integer parteSaga;
    public Integer totalSaga;
    public String platform = "";
    public Instant lastInteraction;

    /** Los libros no participan en la ruleta: sus sectores son Anime, Videojuego, Series, Películas, Manga y Cómic. */
    public boolean admitePausa(int minutos) {
        return work.type != TipoMedio.BOOK
                && (state == EstadoProgreso.PENDING || state == EstadoProgreso.IN_PROGRESS)
                && work.minutesPerUnit > 0 && work.minutesPerUnit <= minutos
                && (work.type != TipoMedio.GAME || minutos == 60 || work.quickSession);
    }

    public int[] getPausasCompatibles() {
        return java.util.stream.IntStream.of(15, 30, 60).filter(this::admitePausa).toArray();
    }
}
