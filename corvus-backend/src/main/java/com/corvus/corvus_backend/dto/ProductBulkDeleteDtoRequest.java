package com.corvus.corvus_backend.dto;

import java.util.List;

import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

/**
 * Cuerpo del borrado múltiple: {@code {"ids": [1, 2, 3]}}.
 *
 * @param ids de 1 a 100 ids positivos; los repetidos se ignoran
 */
public record ProductBulkDeleteDtoRequest(
    @NotEmpty (message = "Debes seleccionar al menos un producto")
    @Size(max = 100, message = "No puedes eliminar más de 100 productos a la vez")
    List<@NotNull(message = "Ningun id puede ser nulo")
         @Positive(message = "Ningun id puede ser negativo o igual a cero") Integer> ids
) {}
