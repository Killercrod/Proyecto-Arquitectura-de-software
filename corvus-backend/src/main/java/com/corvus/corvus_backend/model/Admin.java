package com.corvus.corvus_backend.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;

import java.time.LocalDateTime;

import org.springframework.cglib.core.Local;

/**
 * Administrador. Entidad de la tabla {@code administrators}.
 */
@Entity 
@Table (name="administrators")
public class Admin {
    // atributos
    @Id 
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    // @Column(name = "id")
    private Integer id;
    
    @Column (name="password_hash", nullable = false, length = 255)
    private String passwordHash;

    @Column (name = "email", nullable = false, length = 100, unique = true)
    private String email;

    // se crea en automatico
    @Column (name="created_at", nullable = true, updatable = false)
    private LocalDateTime createdAt;

    /**
     * Constructor requerido por JPA.
     */
    protected Admin(){}

    /**
     * Crea Admin con sus datos o dependencias.
     *
     * @param email correo normalizado
     * @param passwordHash contraseña cifrada con BCrypt
     */
    public Admin( String email, String passwordHash){
        this.email = email;
        this.passwordHash = passwordHash;
    }

    /**
     * Asigna la fecha de alta justo antes de insertar.
     */
    @PrePersist 
    public void createAt(){
        this.createdAt = LocalDateTime.now();
    }

    // setters
    // public void setEmail(String email){
    //     this.email = email;
    // }

    // public void setPasswordHash(String passwordHash) {
    //     this.passwordHash = passwordHash; 
    // }

    /**
     * Devuelve: identificador.
     *
     * @return identificador
     */
    public Integer getId(){return id;}
    /**
     * Devuelve: hash BCrypt de la contraseña.
     *
     * @return hash BCrypt de la contraseña
     */
    public String getPasswordHash(){return passwordHash;}
    /**
     * Devuelve: correo.
     *
     * @return correo
     */
    public String getEmail(){return email;}
    /**
     * Devuelve: fecha de alta.
     *
     * @return fecha de alta
     */
    public LocalDateTime getCreatedAt(){return createdAt;}

}
