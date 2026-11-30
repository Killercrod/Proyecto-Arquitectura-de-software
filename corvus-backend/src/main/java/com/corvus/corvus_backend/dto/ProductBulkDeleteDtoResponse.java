package com.corvus.corvus_backend.dto;

import java.util.List;

/**
 * Output de la respuesta de la operación DELETE /api/v1/products via bulk delete
 */
public record ProductBulkDeleteDtoResponse(
    List<Integer> deleted,
    List<Integer> notFound
) {
}
