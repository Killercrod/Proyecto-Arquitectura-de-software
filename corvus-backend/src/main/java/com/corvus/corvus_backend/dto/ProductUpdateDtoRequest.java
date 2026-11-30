package com.corvus.corvus_backend.dto;

import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;
import java.util.List;
import org.springframework.web.multipart.MultipartFile;


/**
 * Formulario para editar un producto. Todos los campos son opcionales; un campo nulo no
 * se modifica.
 *
 * @param categoryId categoría existente
 * @param name nombre no vacío, máximo 150 caracteres
 * @param description descripción no vacía, máximo 5000 caracteres
 * @param price de 0 a 99999999.99, con hasta 2 decimales
 * @param stock inventario, 0 o más
 * @param images si trae archivos, reemplazan a todas las imágenes
 */
public record ProductUpdateDtoRequest(

        @Positive(message = "La categoría debe ser válida")
        Integer categoryId,

        // (?s).*\S.* = "tiene al menos un carácter que no sea espacio"
        @Pattern(regexp = "(?s).*\\S.*", message = "El nombre no puede estar vacío")
        @Size(max = 150, message = "El nombre no puede superar 150 caracteres")
        String name,

        @Pattern(regexp = "(?s).*\\S.*", message = "La descripción no puede estar vacía")
        @Size(max = 5000, message = "La descripción es demasiado larga")
        String description,

        @DecimalMin(value = "0.00", message = "El precio no puede ser negativo")
        @DecimalMax(value = "99999999.99", message = "El precio supera el límite permitido")
        @Digits(integer = 8, fraction = 2, message = "El precio admite máximo 2 decimales")
        BigDecimal price,

        @Min(value = 0, message = "El inventario no puede ser negativo")
        Integer stock,

        List<MultipartFile> images
) {

    /**
     * Indica si se envió al menos un campo o una imagen no vacía.
     *
     * @return {@code true} si hay algo que actualizar
     */
    public boolean hasChanges() {
        return categoryId != null || name != null || description != null
                || price != null || stock != null
                || (images != null && images.stream().anyMatch(file -> !file.isEmpty()));
    }
}