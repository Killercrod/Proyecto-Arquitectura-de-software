package com.corvus.corvus_backend.dto;

/**
 * Imagen de un producto.
 *
 * @param id identificador
 * @param position orden, desde 1
 * @param url ruta pública, por ejemplo {@code /uploads/products/x.jpg}
 */
public record ProductImageDtoResponse(
    Integer id,
    Short position,
    String url
) {
    
}
