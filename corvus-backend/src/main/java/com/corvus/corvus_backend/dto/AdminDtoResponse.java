package com.corvus.corvus_backend.dto;

import java.time.LocalDateTime;

/**
 * Administrador tal como lo devuelve la API, sin el hash de la contraseña.
 *
 * @param id identificador
 * @param email correo
 * @param createdAt fecha de alta
 */
public record AdminDtoResponse(Integer id, String email, LocalDateTime createdAt) {
}
