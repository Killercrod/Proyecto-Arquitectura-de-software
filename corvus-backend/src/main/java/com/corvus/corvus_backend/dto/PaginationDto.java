package com.corvus.corvus_backend.dto;

/**
 * Objeto {@code pagination} de los listados paginados.
 *
 * @param page página actual, desde 1
 * @param limit elementos por página
 * @param total elementos que cumplen los filtros
 * @param totalPages cantidad de páginas
 */
public record PaginationDto(int page, int limit, long total, int totalPages) {
}