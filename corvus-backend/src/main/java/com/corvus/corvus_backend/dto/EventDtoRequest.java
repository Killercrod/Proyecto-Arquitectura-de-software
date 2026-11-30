package com.corvus.corvus_backend.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.time.LocalDate;
import java.time.LocalTime;

/**
 * Datos para crear un evento.
 *
 * @param title de 3 a 150 caracteres
 * @param date fecha, formato {@code 2026-12-05}
 * @param location lugar, de 2 a 200 caracteres
 * @param startTime hora de inicio, formato {@code 17:00} o {@code 17:00:00}
 * @param endTime hora final, posterior a la de inicio
 */
public record EventDtoRequest(

        @NotBlank(message = "El título es obligatorio")
        @Size(min = 3, max = 150, message = "El título debe tener entre 3 y 150 caracteres")
        String title,

        @NotNull(message = "La fecha es obligatoria")
        LocalDate date,

        @NotBlank(message = "El lugar es obligatorio")
        @Size(min = 2, max = 200, message = "El lugar debe tener entre 2 y 200 caracteres")
        String location,

        @NotNull(message = "La hora de inicio es obligatoria")
        LocalTime startTime,

        @NotNull(message = "La hora de finalización es obligatoria")
        LocalTime endTime
) {
}