package com.corvus.corvus_backend.dto;

/**
 * Resultado del inicio de sesión.
 *
 * @param token JWT que se envía en {@code Authorization: Bearer <token>}
 * @param admin administrador que inició sesión
 */
public record LoginAdminDtoResponse(String token, AdminDtoResponse admin) {
}