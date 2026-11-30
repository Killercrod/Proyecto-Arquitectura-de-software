package com.corvus.corvus_backend.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/**
 * Datos de ENTRADA (POST y PUT). Es un "record": clase inmutable de solo datos.
 */

/**
 * Datos para crear o editar una categoría.
 *
 * @param name nombre obligatorio, máximo 100 caracteres
 */
public record CategoryDtoRequest(
        @NotBlank(message = "El nombre es obligatorio")
        @Size(max = 100, message = "El nombre no puede superar 100 caracteres")
        String name
) {
}