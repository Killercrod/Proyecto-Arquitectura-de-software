package com.corvus.corvus_backend.model;

// imports
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

/**
 * Categoría de productos. Entidad de la tabla {@code categories}.
 */
@Entity
@Table(name = "categories")
public class Category {
    /**
     * Constructor requerido por JPA.
     */
    protected  Category(){}

    // tabla bd
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Integer id;

    @Column(nullable = false, length = 100, unique = true) // NOT NULL, VARCHAR(100), sin repetidos
    private String name;

     /**
      * Crea Category con sus datos o dependencias.
      *
      * @param name nombre único
      */
     public Category(String name) {
        this.name = name;
    }


    /**
     * Asigna: nombre nuevo.
     *
     * @param name nombre nuevo
     */
    public void setName(String name) {
        this.name = name;
    }
    /**
     * Devuelve: identificador.
     *
     * @return identificador
     */
    public Integer getId(){
        return id;
    }

    /**
     * Devuelve: nombre.
     *
     * @return nombre
     */
    public String getName(){
        return name;
    }


}
