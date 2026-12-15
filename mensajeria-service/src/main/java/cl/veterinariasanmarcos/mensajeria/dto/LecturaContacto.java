package cl.veterinariasanmarcos.mensajeria.dto;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PositiveOrZero;

public record LecturaContacto(@NotNull @PositiveOrZero Long hastaId) {
}
