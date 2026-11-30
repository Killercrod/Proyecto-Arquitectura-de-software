package com.corvus.corvus_backend.model;

import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.OneToMany;
import jakarta.persistence.OrderBy;
import jakarta.persistence.PrePersist;
import jakarta.persistence.PreUpdate;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/**
 * Producto. Entidad de la tabla {@code products}. Eliminarlo es una baja lógica:
 * {@code active = false}.
 */
@Entity
@Table(name = "products")
public class Product {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Integer id;

    @Column(nullable = false, length = 150)
    private String name;

    // TEXT permite descripciones largas (VARCHAR se queda corto)
    @Column(columnDefinition = "TEXT")
    private String description;

    // DECIMAL(10,2): hasta 10 dígitos, 2 decimales. Ej: 120.00
    @Column(nullable = false, precision = 10, scale = 2)
    private BigDecimal price;

    @Column(nullable = false)
    private int stock;

    // El atributo se llama "active", pero la columna se llama "is_active"
    @Column(name = "is_active", nullable = false)
    private boolean active;


    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "category_id", nullable = false)
    private Category category;

    /**
     * @OrderBy: siempre vienen ordenadas por "position".
     */
    @OneToMany(mappedBy = "product", cascade = CascadeType.ALL, orphanRemoval = true)
    @OrderBy("position ASC")
    private List<ProductImage> images = new ArrayList<>();

    // updatable = false: una vez creado, este valor ya no cambia
    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;

    @Column(name = "updated_at")
    private LocalDateTime updatedAt;

    // Se ejecuta justo antes del INSERT
    @PrePersist
    void onCreate() {
        this.createdAt = LocalDateTime.now();
    }

    // Se ejecuta justo antes de cada UPDATE
    @PreUpdate
    void onUpdate() {
        this.updatedAt = LocalDateTime.now();
    }

    /**
     * Constructor requerido por JPA.
     */
    protected Product() {
    }

    /**
     * Crea Product con sus datos o dependencias.
     *
     * @param name nombre
     * @param description descripción
     * @param price precio
     * @param stock inventario
     * @param active {@code false} si está dado de baja
     * @param category categoría
     */
    public Product(String name, String description, BigDecimal price,
                   int stock, boolean active, Category category) {
        this.name = name;
        this.description = description;
        this.price = price;
        this.stock = stock;
        this.active = active;
        this.category = category;
    }

    /**
     * Devuelve: identificador.
     *
     * @return identificador
     */
    public Integer getId() { return id; }
    /**
     * Devuelve: nombre.
     *
     * @return nombre
     */
    public String getName() { return name; }
    /**
     * Devuelve: descripción.
     *
     * @return descripción
     */
    public String getDescription() { return description; }
    /**
     * Devuelve: precio.
     *
     * @return precio
     */
    public BigDecimal getPrice() { return price; }
    /**
     * Devuelve: inventario.
     *
     * @return inventario
     */
    public int getStock() { return stock; }
    /**
     * Devuelve: {@code false} si está dado de baja.
     *
     * @return {@code false} si está dado de baja
     */
    public boolean isActive() { return active; }
    /**
     * Devuelve: categoría.
     *
     * @return categoría
     */
    public Category getCategory() { return category; }
    /**
     * Devuelve: imágenes ordenadas por posición.
     *
     * @return imágenes ordenadas por posición
     */
    public List<ProductImage> getImages() { return images; }
    /**
     * Devuelve: fecha de creación.
     *
     * @return fecha de creación
     */
    public LocalDateTime getCreatedAt() { return createdAt; }
    /**
     * Devuelve: fecha de la última edición, o nulo.
     *
     * @return fecha de la última edición, o nulo
     */
    public LocalDateTime getUpdatedAt() { return updatedAt; }

    /**
     * Asigna: nombre.
     *
     * @param name nombre
     */
    public void setName(String name) { this.name = name; }
    /**
     * Asigna: descripción.
     *
     * @param description descripción
     */
    public void setDescription(String description) { this.description = description; }
    /**
     * Asigna: precio.
     *
     * @param price precio
     */
    public void setPrice(BigDecimal price) { this.price = price; }
    /**
     * Asigna: inventario.
     *
     * @param stock inventario
     */
    public void setStock(int stock) { this.stock = stock; }
    /**
     * Asigna: {@code false} para dar de baja.
     *
     * @param active {@code false} para dar de baja
     */
    public void setActive(boolean active) { this.active = active; }
    /**
     * Asigna: categoría.
     *
     * @param category categoría
     */
    public void setCategory(Category category) { this.category = category; }

    /**
     * Agrega una imagen y mantiene la relación en ambos sentidos.
     *
     * @param productImage imagen a agregar
     */
    public void addProductImage(ProductImage productImage){
        images.add(productImage);
        productImage.setProduct(this);
        
    }
}