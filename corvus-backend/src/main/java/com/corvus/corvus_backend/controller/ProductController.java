package com.corvus.corvus_backend.controller;

import com.corvus.corvus_backend.dto.ApiResponse;
import com.corvus.corvus_backend.dto.PaginationDto;
import com.corvus.corvus_backend.dto.ProductBulkDeleteDtoRequest;
import com.corvus.corvus_backend.dto.ProductBulkDeleteDtoResponse;
import com.corvus.corvus_backend.dto.ProductDtoRequest;
import com.corvus.corvus_backend.dto.ProductDtoResponse;
import com.corvus.corvus_backend.dto.ProductUpdateDtoRequest;
import com.corvus.corvus_backend.service.ProductService;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.data.domain.Page;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/**
 * API de productos, bajo {@code /api/v1/products}. Las respuestas usan {@link ApiResponse}.
 * <p>Crear y editar reciben {@code multipart/form-data} porque pueden incluir imágenes
 * (JPEG, PNG o WebP, máximo 4 por producto y 5 MB cada una).
 */
@RestController
@RequestMapping("/api/v1/products")
public class ProductController {

    private final ProductService productService;

    /**
     * Crea ProductController con sus datos o dependencias.
     *
     * @param productService lógica de productos
     */
    public ProductController(ProductService productService) {
        this.productService = productService;
    }

    /**
     * {@code GET /api/v1/products}: productos activos, paginados, del más reciente al más
     * antiguo. Ruta pública: no requiere token.
     * <p>Ejemplo: {@code /api/v1/products?page=1&limit=12&categoryId=2&search=luffy}
     *
     * @param page número de página, desde 1
     * @param limit productos por página, de 1 a 100
     * @param categoryId filtro opcional por categoría
     * @param search texto a buscar en el nombre, sin distinguir mayúsculas
     * @return 200 con {@code {success, data, pagination}}. Error: 400 si un filtro no es válido
     */
    @GetMapping
    public ApiResponse<List<ProductDtoResponse>> findAll(
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "12") int limit,
            @RequestParam(required = false) Integer categoryId,
            @RequestParam(defaultValue = "") String search) {

        Page<ProductDtoResponse> result = productService.findAll(page, limit, categoryId, search);

        return ApiResponse.paged(result.getContent(),
                new PaginationDto(page, limit, result.getTotalElements(), result.getTotalPages()));
    }

    /**
     * {@code GET /api/v1/products/{id}}: un producto activo. Ruta pública: no requiere token.
     *
     * @param id identificador del producto
     * @return 200 con el producto. Errores: 400 si el id no es un número, 404 si no existe
     *         o está dado de baja
     */
    @GetMapping("/{id}")
    public ApiResponse<ProductDtoResponse> findById(@PathVariable Integer id) {
        return ApiResponse.ok(productService.findById(id));
    }

    /**
     * {@code POST /api/v1/products} ({@code multipart/form-data}): crea un producto.
     * Requiere token ({@code Authorization: Bearer <token>}); sin él responde 401.
     *
     * @param request campos del formulario; las imágenes van en {@code images}
     * @return 201 con el producto creado. Errores: 400 si un dato o imagen no es válido o
     *         la categoría no existe, 413 si se excede el tamaño permitido
     */
    @PostMapping(consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @ResponseStatus(HttpStatus.CREATED)
    public ApiResponse<ProductDtoResponse> create(@Valid @ModelAttribute ProductDtoRequest request) {
        return ApiResponse.ok("Producto creado correctamente", productService.create(request));
    }

    /**
     * {@code PATCH /api/v1/products/{id}} ({@code multipart/form-data}): edición parcial.
     * Requiere token ({@code Authorization: Bearer <token>}); sin él responde 401.
     *
     * @param id identificador del producto
     * @param request solo los campos a cambiar; si trae imágenes, reemplazan a todas las
     *                anteriores
     * @return 200 con el producto actualizado. Errores: 400 si no hay cambios o un dato no
     *         es válido, 404 si no existe, 413 si se excede el tamaño permitido
     */
    @PatchMapping(value = "/{id}", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ApiResponse<ProductDtoResponse> update(@PathVariable Integer id,
                                                  @Valid @ModelAttribute ProductUpdateDtoRequest request) {
        return ApiResponse.ok("Producto actualizado correctamente", productService.update(id, request));
    }

    /**
     * {@code DELETE /api/v1/products/{id}}: baja lógica; la fila se conserva.
     * Requiere token ({@code Authorization: Bearer <token>}); sin él responde 401.
     *
     * @param id identificador del producto
     * @return 200 con {@code {success, message}}. Error: 404 si no existe o ya está de baja
     */
    @DeleteMapping("/{id}")
    public ApiResponse<Void> delete(@PathVariable Integer id) {
        productService.deactivate(id);
        return ApiResponse.message("Producto desactivado correctamente");
    }

    /**
     * {@code DELETE /api/v1/products} con cuerpo {@code {"ids": [1, 2, 3]}}: baja lógica
     * de varios productos. Requiere token ({@code Authorization: Bearer <token>}); sin él responde 401.
     *
     * @param request de 1 a 100 ids
     * @return 200 con los ids dados de baja y los no encontrados. Error: 400 si la lista
     *         está vacía, es demasiado larga o trae ids no válidos
     */
    @DeleteMapping
    public ApiResponse<ProductBulkDeleteDtoResponse> deleteMany(
        @Valid @RequestBody ProductBulkDeleteDtoRequest request) {
        return ApiResponse.ok("Productos desactivados correctamente",
            productService.deactivateAll(request.ids()));
    }
}
