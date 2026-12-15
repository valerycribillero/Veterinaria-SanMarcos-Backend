package cl.veterinariasanmarcos.mensajeria.model;

import java.time.LocalDateTime;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;

import com.fasterxml.jackson.annotation.JsonIgnore;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

@Entity
@Table(name = "contacto_mensaje")
public class MensajeContacto {

    public enum Autor {
        CLIENTE,
        ADMINISTRADOR
    }

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "contacto_id", nullable = false)
    private Long contactoId;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private Autor autor;

    @Column(nullable = false, columnDefinition = "TEXT")
    private String texto;

    @Column(name = "fecha_envio")
    private LocalDateTime fechaEnvio;

    protected MensajeContacto() {
    }

    public MensajeContacto(Long contactoId, Autor autor, String texto) {
        this.contactoId = contactoId;
        this.autor = autor;
        this.texto = texto;
        this.fechaEnvio = LocalDateTime.now(ZoneOffset.UTC);
    }

    public Long getId() {
        return id;
    }

    @JsonIgnore
    public Long getContactoId() {
        return contactoId;
    }

    public Autor getAutor() {
        return autor;
    }

    public String getTexto() {
        return texto;
    }

    public OffsetDateTime getFechaEnvio() {
        return fechaEnvio == null ? null : fechaEnvio.atOffset(ZoneOffset.UTC);
    }
}
