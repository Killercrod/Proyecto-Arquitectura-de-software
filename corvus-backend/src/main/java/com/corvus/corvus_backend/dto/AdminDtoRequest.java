package com.corvus.corvus_backend.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/**
 * Datos para crear un administrador.
 *
 * @param email correo válido, máximo 100 caracteres
 * @param password de 8 a 72 caracteres y no más de 72 bytes en UTF-8 (límite de BCrypt)
 */
public record AdminDtoRequest(

        @NotBlank(message = "El correo es obligatorio")
        @Email(message = "El correo no es válido")
        @Size(max = 100, message = "El correo no puede superar 100 caracteres")
        String email,

        // BCrypt admite 72 bytes; AdminService valida además los bytes
        @NotBlank(message = "La contraseña es obligatoria")
        @Size(min = 8, max = 72, message = "La contraseña debe tener entre 8 y 72 caracteres")
        String password
) {
}
