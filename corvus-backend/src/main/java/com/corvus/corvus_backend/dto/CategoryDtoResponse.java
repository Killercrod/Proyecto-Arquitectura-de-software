package com.corvus.corvus_backend.dto;

/**
 * Categoría tal como la devuelve la API.
 *
 * @param id identificador
 * @param name nombre
 * @param productCount cantidad de productos activos
 */
public record CategoryDtoResponse(
    Integer id, 
    String name,
    Long productCount
) {
}
