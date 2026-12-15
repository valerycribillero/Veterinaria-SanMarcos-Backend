package cl.veterinariasanmarcos.mensajeria.dto;

import java.time.OffsetDateTime;
import java.time.ZoneOffset;

import cl.veterinariasanmarcos.mensajeria.model.Contacto;

public record ContactoListado(
        Long id,
        String nombreCompleto,
        String correo,
        String telefono,
        String asunto,
        String mensaje,
        String respuesta,
        Long usuarioId,
        Contacto.Estado estado,
        OffsetDateTime fechaCreacion,
        OffsetDateTime fechaActividad,
        boolean sinLeer
) {
    public static ContactoListado desde(Contacto contacto, boolean sinLeer) {
        return new ContactoListado(
                contacto.getId(), contacto.getNombreCompleto(), contacto.getCorreo(), contacto.getTelefono(),
                contacto.getAsunto(), contacto.getMensaje(), contacto.getRespuesta(), contacto.getUsuarioId(),
                contacto.getEstado(), contacto.getFechaCreacion().atOffset(ZoneOffset.UTC),
                contacto.getFechaActividad().atOffset(ZoneOffset.UTC), sinLeer
        );
    }
}
