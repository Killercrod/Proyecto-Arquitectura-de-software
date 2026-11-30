package com.corvus.corvus_backend.dto;
import jakarta.validation.constraints.NotBlank;

/**
 * Credenciales para iniciar sesión.
 *
 * @param email correo del administrador
 * @param password contraseña
 */
public record LoginAdminDtoRequest(

        @NotBlank(message = "El correo es obligatorio")
        String email,

        @NotBlank(message = "La contraseña es obligatoria")
        String password
) {
}
