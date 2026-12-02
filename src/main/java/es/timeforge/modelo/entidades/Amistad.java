package es.timeforge.modelo.entidades;

import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import java.time.Instant;

/**
 * Vínculo de amistad bidireccional entre dos usuarios.
 */
@Entity(name = "Amistad")
@Table(name = "friendship", uniqueConstraints = @UniqueConstraint(columnNames = { "lowId", "highId" }))
public class Amistad extends EntidadBase {

    public long lowId;
    public long highId;
    @jakarta.persistence.Column(name = "sender_id")
    public long senderId;
    @jakarta.persistence.Column(name = "receiver_id")
    public long receiverId;

    // EAGER evita proxies de Usuario: las entidades usan campos públicos y un proxy sin inicializar devuelve id nulo.
    @jakarta.persistence.ManyToOne(fetch = jakarta.persistence.FetchType.EAGER)
    @jakarta.persistence.JoinColumn(name = "sender_id", insertable = false, updatable = false)
    @com.fasterxml.jackson.annotation.JsonIgnore
    public Usuario solicitante;

    @jakarta.persistence.ManyToOne(fetch = jakarta.persistence.FetchType.EAGER)
    @jakarta.persistence.JoinColumn(name = "receiver_id", insertable = false, updatable = false)
    @com.fasterxml.jackson.annotation.JsonIgnore
    public Usuario receptor;

    @Enumerated(EnumType.STRING)
    public EstadoAmistad state = EstadoAmistad.PENDING;

    public Instant createdAt;
}
