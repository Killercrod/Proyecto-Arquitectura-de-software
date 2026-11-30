package com.corvus.corvus_backend.repository;

import com.corvus.corvus_backend.model.Product;

import java.util.Collection;
import java.util.List;
import java.util.Optional;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

/**
 * Acceso a la tabla {@code products}. Hereda las operaciones de {@link JpaRepository}.
 */
@Repository 
public interface ProductRepository extends JpaRepository<Product, Integer>{
    /**
     * Productos activos filtrados y paginados.
     *
     * @param categoryId categoría, o nulo para todas
     * @param search texto contenido en el nombre, sin distinguir mayúsculas
     * @param pageable página y orden
     * @return la página de productos
     */
    @EntityGraph(attributePaths = "category")
    @Query("""
            SELECT p FROM Product p
            WHERE p.active = true
              AND (:categoryId IS NULL OR p.category.id = :categoryId)
              AND LOWER(p.name) LIKE LOWER(CONCAT('%', :search, '%'))
            """)
    Page<Product> search(@Param("categoryId") Integer categoryId,
                         @Param("search") String search,
                         Pageable pageable);

    /**
     * Indica si la categoría tiene productos, activos o no.
     *
     * @param categoryId categoría
     * @return {@code true} si tiene al menos uno
     */
    boolean existsByCategoryId(Integer categoryId);

    /**
     * Un producto activo, con su categoría cargada.
     *
     * @param id identificador
     * @return el producto, si existe y está activo
     */
    @EntityGraph(attributePaths = "category")
    Optional<Product> findByIdAndActiveTrue(Integer id);

    /**
     * Los productos activos entre los ids indicados.
     *
     * @param ids identificadores
     * @return los productos encontrados
     */
    List<Product> findAllByIdInAndActiveTrue(Collection<Integer> ids);
}
