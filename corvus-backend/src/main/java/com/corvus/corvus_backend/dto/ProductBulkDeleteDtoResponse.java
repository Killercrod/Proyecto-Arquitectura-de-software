package com.corvus.corvus_backend.dto;

import java.util.List;

/**
 * Resultado del borrado múltiple.
 *
 * @param deleted ids dados de baja
 * @param notFound ids que no existen o ya estaban dados de baja
 */
public record ProductBulkDeleteDtoResponse(
    List<Integer> deleted,
    List<Integer> notFound
) {
}
