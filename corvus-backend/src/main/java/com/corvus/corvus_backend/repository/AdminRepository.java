package com.corvus.corvus_backend.repository;

import com.corvus.corvus_backend.model.Admin;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
/**
 * Acceso a la bd: AdminRepository
 * JPA ya incluye: findAll(), findById(id), save(obj), deleteById(id)
 */

/**
 * Acceso a la tabla {@code administrators}. Hereda las operaciones de {@link JpaRepository}.
 */
@Repository 
public interface AdminRepository extends JpaRepository<Admin, Integer> {
    
    /**
     * Busca por correo.
     *
     * @param email correo normalizado
     * @return el administrador, si existe
     */
    Optional<Admin> findByEmail(String email);
    /**
     * Indica si el correo ya está registrado.
     *
     * @param email correo normalizado
     * @return {@code true} si existe
     */
    boolean existsByEmail(String email);
}
