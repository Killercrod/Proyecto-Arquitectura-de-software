package com.corvus.corvus_backend.controller;

import com.corvus.corvus_backend.dto.ApiResponse;
import com.corvus.corvus_backend.dto.CategoryDtoRequest;
import com.corvus.corvus_backend.dto.CategoryDtoResponse;
import com.corvus.corvus_backend.service.CategoryService;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMethod;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/**
 * API de categorías, bajo {@code /api/v1/categories}. Solo traduce entre HTTP y
 * {@link CategoryService}.
 * <p>A diferencia del resto de la API, listar, obtener y crear devuelven el JSON de la
 * categoría directamente, sin envolverlo en {@link ApiResponse}.
 */
@RestController
@RequestMapping("/api/v1/categories")
public class CategoryController {

    private final CategoryService categoryService;

    /**
     * Crea CategoryController con sus datos o dependencias.
     *
     * @param categoryService lógica de categorías
     */
    public CategoryController(CategoryService categoryService) {
        this.categoryService = categoryService;
    }

    /**
     * {@code GET /api/v1/categories}: lista las categorías en orden alfabético. Ruta pública: no requiere token.
     *
     * @return 200 con un arreglo JSON (sin envoltorio)
     */
    @GetMapping
    public List<CategoryDtoResponse> findAll() {
        return categoryService.findAll();
    }

    /**
     * {@code GET /api/v1/categories/{id}}: una categoría. Ruta pública: no requiere token.
     *
     * @param id identificador de la categoría
     * @return 200 con la categoría (sin envoltorio). Errores: 400 si el id no es un
     *         número, 404 si no existe
     */
    @GetMapping("/{id}")
    public CategoryDtoResponse findById(@PathVariable Integer id) {
        return categoryService.findById(id);
    }

    /**
     * {@code POST /api/v1/categories}: crea una categoría.
     * Requiere token ({@code Authorization: Bearer <token>}); sin él responde 401.
     *
     * @param request cuerpo JSON {@code {"name": "..."}}
     * @return 201 con la categoría creada (sin envoltorio). Errores: 400 si el nombre no
     *         es válido, 409 si ya existe
     */
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public CategoryDtoResponse create(@Valid @RequestBody CategoryDtoRequest request) {
        return categoryService.create(request);
    }

    /**
     * {@code PUT} o {@code PATCH /api/v1/categories/{id}}: cambia el nombre.
     * Requiere token ({@code Authorization: Bearer <token>}); sin él responde 401.
     *
     * @param id identificador de la categoría
     * @param request cuerpo JSON con el nombre nuevo
     * @return 200 con {@code {success, message, data}}. Errores: 400 si el nombre no es
     *         válido, 404 si no existe, 409 si el nombre ya lo usa otra categoría
     */
    @RequestMapping(value = "/{id}", method = {RequestMethod.PUT, RequestMethod.PATCH})
    public ApiResponse<CategoryDtoResponse> update(@PathVariable Integer id,
                                                @Valid @RequestBody CategoryDtoRequest request) {
        return ApiResponse.ok("Categoría actualizada correctamente", categoryService.update(id, request));
    }

    /**
     * {@code DELETE /api/v1/categories/{id}}: borra una categoría sin productos.
     * Requiere token ({@code Authorization: Bearer <token>}); sin él responde 401.
     * Responde 204 sin cuerpo. Errores: 404 si no existe, 409 si tiene productos
     * (activos o dados de baja).
     *
     * @param id identificador de la categoría
     */
    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable Integer id) {
        categoryService.delete(id);
    }
} 