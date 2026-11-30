package com.corvus.corvus_backend.dto;

import com.fasterxml.jackson.annotation.JsonFormat;
import java.time.LocalDate;
import java.time.LocalTime;


/**
 * Evento tal como lo devuelve la API.
 *
 * @param id identificador
 * @param title título
 * @param location lugar
 * @param date fecha
 * @param startTime hora de inicio, formato {@code HH:mm}
 * @param endTime hora final, formato {@code HH:mm}
 */
public record EventDtoResponse(
        Integer id,
        String title,
        String location,
        LocalDate date,

        @JsonFormat(pattern = "HH:mm")
        LocalTime startTime,

        @JsonFormat(pattern = "HH:mm")
        LocalTime endTime
) {
}
