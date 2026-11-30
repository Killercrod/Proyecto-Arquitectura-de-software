package com.corvus.corvus_backend.dto;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

/**
 * Producto tal como lo devuelve la API.
 *
 * @param id identificador
 * @param categoryId id de la categoría
 * @param categoryName nombre de la categoría
 * @param name nombre
 * @param description descripción
 * @param price precio
 * @param stock inventario
 * @param images imágenes ordenadas por posición
 * @param createdAt fecha de creación
 * @param updatedAt fecha de la última edición, o nulo si nunca se editó
 */
public record ProductDtoResponse (
    Integer id,
    Integer categoryId,
    String categoryName,
    String name,
    String description,
    BigDecimal price,
    int stock,
    List<ProductImageDtoResponse> images,
    LocalDateTime createdAt,
    LocalDateTime updatedAt // null si nunca se editó
) {
}
