package com.corvus.corvus_backend.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import com.corvus.corvus_backend.model.Event;

/**
 * Acceso a la tabla {@code events}. Usa solo las operaciones de {@link JpaRepository}.
 */
@Repository 
public interface EventRepository extends JpaRepository<Event, Integer>{
    
    
}
