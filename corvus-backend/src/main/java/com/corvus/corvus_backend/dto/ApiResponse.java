package com.corvus.corvus_backend.dto;

import com.fasterxml.jackson.annotation.JsonInclude;

/**
 * Formato común de las respuestas JSON. Los campos nulos no se envían.
 * <ul>
 * <li>Consulta: {@code {success, data}}</li>
 * <li>Consulta paginada: {@code {success, data, pagination}}</li>
 * <li>Operación: {@code {success, message, data}} o {@code {success, message}}</li>
 * <li>Error: {@code {success: false, message}}</li>
 * </ul>
 *
 * @param <T> tipo de los datos
 * @param success {@code false} solo en errores
 * @param message texto para mostrar al usuario
 * @param data resultado de la operación
 * @param pagination datos de paginación, solo en listados paginados
 */
@JsonInclude(JsonInclude.Include.NON_NULL)
public record ApiResponse<T>(boolean success, String message, T data, PaginationDto pagination) {

    /**
     * Respuesta correcta con datos.
     *
     * @param <T> tipo de los datos
     * @param data resultado
     * @return {@code {success: true, data}}
     */
    public static <T> ApiResponse<T> ok(T data) {
        return new ApiResponse<>(true, null, data, null);
    }

    /**
     * Respuesta correcta con mensaje y datos.
     *
     * @param <T> tipo de los datos
     * @param message texto para el usuario
     * @param data resultado
     * @return {@code {success: true, message, data}}
     */
    public static <T> ApiResponse<T> ok(String message, T data) {
        return new ApiResponse<>(true, message, data, null);
    }

    /**
     * Respuesta de un listado paginado.
     *
     * @param <T> tipo de los datos
     * @param data elementos de la página
     * @param pagination datos de paginación
     * @return {@code {success: true, data, pagination}}
     */
    public static <T> ApiResponse<T> paged(T data, PaginationDto pagination) {
        return new ApiResponse<>(true, null, data, pagination);
    }

    /**
     * Respuesta correcta sin datos.
     *
     * @param message texto para el usuario
     * @return {@code {success: true, message}}
     */
    public static ApiResponse<Void> message(String message) {
        return new ApiResponse<>(true, message, null, null);
    }

    /**
     * Respuesta de error.
     *
     * @param message causa, en texto para el usuario
     * @return {@code {success: false, message}}
     */
    public static ApiResponse<Void> error(String message) {
        return new ApiResponse<>(false, message, null, null);
    }
}