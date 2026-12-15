package cl.veterinariasanmarcos.mensajeria.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record RespuestaContacto(@NotBlank @Size(max = 5000) String respuesta) {

    public RespuestaContacto {
        if (respuesta != null) {
            respuesta = respuesta.strip();
        }
    }
}
