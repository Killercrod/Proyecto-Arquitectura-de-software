package com.corvus.corvus_backend.service;

import com.corvus.corvus_backend.dto.CategoryDtoRequest;
import com.corvus.corvus_backend.dto.CategoryDtoResponse;
import com.corvus.corvus_backend.model.Category;
import com.corvus.corvus_backend.repository.CategoryRepository;
import com.corvus.corvus_backend.repository.CategoryRepository.CategoryWithCount;
import com.corvus.corvus_backend.repository.ProductRepository;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

/**
 * Lógica de categorías. El nombre no puede repetirse y una categoría con productos no se
 * puede borrar.
 */
@Service
public class CategoryService {

    private final CategoryRepository categoryRepository;
    private final ProductRepository productRepository;

    /**
     * Crea CategoryService con sus datos o dependencias.
     *
     * @param categoryRepository acceso a categorías
     * @param productRepository acceso a productos, para impedir borrados
     */
    public CategoryService(CategoryRepository categoryRepository, ProductRepository productRepository) {
        this.categoryRepository = categoryRepository;
        this.productRepository = productRepository;
    }

    /**
     * Lista las categorías.
     *
     * @return categorías en orden alfabético, con su conteo de productos activos
     */
    @Transactional(readOnly = true)
    public List<CategoryDtoResponse> findAll() {
        return categoryRepository.findAllWithProductCount().stream().map(this::toResponse).toList();
    }

    /**
     * Busca una categoría.
     *
     * @param id identificador
     * @return la categoría
     * @throws ResponseStatusException 404 si no existe
     */
    @Transactional(readOnly = true)
    public CategoryDtoResponse findById(Integer id) {
        return toResponse(categoryRepository.findByIdWithProductCount(id)
                .orElseThrow(this::notFound));
    }

    /**
     * Crea una categoría.
     *
     * @param request nombre
     * @return la categoría creada
     * @throws ResponseStatusException 409 si el nombre ya existe
     */
    @Transactional
    public CategoryDtoResponse create(CategoryDtoRequest request) {
        String name = request.name().trim();

        if (categoryRepository.existsByNameIgnoreCase(name)) {
            throw nameTaken();
        }

        Category saved = categoryRepository.save(new Category(name));
        return findById(saved.getId());
    }

    /**
     * Cambia el nombre de una categoría.
     *
     * @param id identificador
     * @param request nombre nuevo
     * @return la categoría actualizada
     * @throws ResponseStatusException 404 si no existe, 409 si el nombre ya está en uso
     */
    @Transactional
    public CategoryDtoResponse update(Integer id, CategoryDtoRequest request) {
        Category category = categoryRepository.findById(id).orElseThrow(this::notFound);
        String name = request.name().trim();

        if (categoryRepository.existsByNameIgnoreCaseAndIdNot(name, id)) {
            throw nameTaken();
        }

        category.setName(name);
        categoryRepository.save(category);
        return findById(id);
    }

    /**
     * Borra una categoría sin productos.
     *
     * @param id identificador
     * @throws ResponseStatusException 404 si no existe, 409 si tiene productos
     */
    @Transactional
    public void delete(Integer id) {
        Category category = categoryRepository.findById(id).orElseThrow(this::notFound);

        // Productos activos o no: la llave foránea impediría borrarla
        if (productRepository.existsByCategoryId(id)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "No se puede eliminar una categoría que tiene productos");
        }

        categoryRepository.delete(category);
    }

    private ResponseStatusException notFound() {
        return new ResponseStatusException(HttpStatus.NOT_FOUND, "Categoría no encontrada");
    }

    private ResponseStatusException nameTaken() {
        return new ResponseStatusException(HttpStatus.CONFLICT, "Ya existe una categoría con ese nombre");
    }

    private CategoryDtoResponse toResponse(CategoryWithCount c) {
        return new CategoryDtoResponse(c.getId(), c.getName(), c.getProductCount());
    }
}
