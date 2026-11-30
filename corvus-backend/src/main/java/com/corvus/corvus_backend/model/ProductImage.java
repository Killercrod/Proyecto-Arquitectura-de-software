package com.corvus.corvus_backend.model;

import java.math.BigInteger;

import jakarta.annotation.Generated;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

/**
 * Imagen de un producto. Entidad de la tabla {@code product_images}.
 */
@Entity 
@Table (name="product_images")
public class ProductImage {
    @Id
    @GeneratedValue (strategy = GenerationType.IDENTITY)
    private Integer id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn (name="product_id", nullable=false)
    private Product product;

    // cambio posterior
    @Column(name="position", nullable = false,  columnDefinition = "TINYINT UNSIGNED")
    private Short position;

    @Column(name="image_url", nullable = false, length = 500)
    private String imageUrl;

    /**
     * Constructor requerido por JPA.
     */
    protected ProductImage(){}
    /**
     * Crea ProductImage con sus datos o dependencias.
     *
     * @param product producto al que pertenece
     * @param position orden, desde 1
     * @param imageUrl ruta pública del archivo
     */
    public ProductImage(Product product, Short position, String imageUrl){
        this.product = product;
        this.position = position;
        this.imageUrl = imageUrl;
    }

    // metodos

    /**
     * Asigna: producto al que pertenece.
     *
     * @param producto producto al que pertenece
     */
    public void setProduct(Product producto){
        this.product =producto;
    }
    /**
     * Devuelve: identificador.
     *
     * @return identificador
     */
    public Integer getId() { return id; }
    /**
     * Devuelve: producto al que pertenece.
     *
     * @return producto al que pertenece
     */
    public Product getProduct() { return product; }
    /**
     * Devuelve: orden.
     *
     * @return orden
     */
    public Short getPosition() { return position; }
    /**
     * Devuelve: ruta pública del archivo.
     *
     * @return ruta pública del archivo
     */
    public String getImageUrl() { return imageUrl; }
}
