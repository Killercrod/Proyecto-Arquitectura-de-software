package com.corvus.corvus_backend.repository;

import com.corvus.corvus_backend.model.Category;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

/**
 * acceso a la BD.
 * JPA ya incluye: findAll(), findById(id), save(obj), deleteById(id)
 */

/**
 * Acceso a la tabla {@code categories}. Hereda las operaciones de {@link JpaRepository}.
 */
@Repository
public interface CategoryRepository extends JpaRepository<Category, Integer> {

    /**
     * Categoría junto con su cantidad de productos activos.
     */
    interface CategoryWithCount {
        /**
         * Devuelve: identificador.
         *
         * @return identificador
         */
        Integer getId();
        /**
         * Devuelve: nombre.
         *
         * @return nombre
         */
        String getName();
        /**
         * Devuelve: cantidad de productos activos.
         *
         * @return cantidad de productos activos
         */
        Long getProductCount();
    }

    /**
     * Todas las categorías en orden alfabético.
     *
     * @return categorías con su conteo
     */
    @Query("""
            SELECT c.id AS id, c.name AS name, COUNT(p.id) AS productCount
            FROM Category c
            LEFT JOIN Product p ON p.category = c AND p.active = true
            GROUP BY c.id, c.name
            ORDER BY c.name ASC
            """)
    List<CategoryWithCount> findAllWithProductCount();

    /**
     * Una categoría con su conteo.
     *
     * @param id identificador
     * @return la categoría, si existe
     */
    @Query("""
            SELECT c.id AS id, c.name AS name, COUNT(p.id) AS productCount
            FROM Category c
            LEFT JOIN Product p ON p.category = c AND p.active = true
            WHERE c.id = :id
            GROUP BY c.id, c.name
            """)
    Optional<CategoryWithCount> findByIdWithProductCount(@Param("id") Integer id);

    /**
     * Indica si el nombre ya está en uso.
     *
     * @param name nombre a buscar, sin distinguir mayúsculas
     * @return {@code true} si existe
     */
    boolean existsByNameIgnoreCase(String name);

    /**
     * Indica si otra categoría usa el nombre.
     *
     * @param name nombre a buscar, sin distinguir mayúsculas
     * @param id categoría que se excluye
     * @return {@code true} si otra lo usa
     */
    boolean existsByNameIgnoreCaseAndIdNot(String name, Integer id);
}