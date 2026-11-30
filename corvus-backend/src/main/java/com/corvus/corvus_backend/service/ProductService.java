package com.corvus.corvus_backend.service;

import com.corvus.corvus_backend.dto.ProductBulkDeleteDtoResponse;
import com.corvus.corvus_backend.dto.ProductDtoRequest;
import com.corvus.corvus_backend.dto.ProductDtoResponse;
import com.corvus.corvus_backend.dto.ProductImageDtoResponse;
import com.corvus.corvus_backend.dto.ProductUpdateDtoRequest;
import com.corvus.corvus_backend.model.Category;
import com.corvus.corvus_backend.model.Product;
import com.corvus.corvus_backend.model.ProductImage;
import com.corvus.corvus_backend.repository.CategoryRepository;
import com.corvus.corvus_backend.repository.ProductRepository;

import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.server.ResponseStatusException;

/**
 * Lógica de productos: filtros, imágenes, categoría y baja lógica.
 */
@Service
public class ProductService {

    private static final int MAX_IMAGES = 4;

    private final ProductRepository productRepository;
    private final CategoryRepository categoryRepository;
    private final FileStorageService fileStorageService;

    /**
     * Crea ProductService con sus datos o dependencias.
     *
     * @param productRepository acceso a productos
     * @param categoryRepository acceso a categorías
     * @param fileStorageService almacenamiento de imágenes
     */
    public ProductService(ProductRepository productRepository, CategoryRepository categoryRepository, FileStorageService fileStorageService) {
        this.productRepository = productRepository;
        this.categoryRepository = categoryRepository;
        this.fileStorageService = fileStorageService;
    }

    /**
     * Productos activos, del más reciente al más antiguo.
     *
     * @param page página, desde 1
     * @param limit elementos por página, de 1 a 100
     * @param categoryId categoría, o nulo para todas
     * @param search texto a buscar en el nombre
     * @return la página de productos
     * @throws ResponseStatusException 400 si un filtro no es válido
     */
    @Transactional(readOnly = true)
    public Page<ProductDtoResponse> findAll(int page, int limit, Integer categoryId, String search) {
        if (page < 1 || limit < 1 || limit > 100 || (categoryId != null && categoryId < 1)
                // la consulta no admite saltarse más de Integer.MAX_VALUE filas
                || (page - 1L) * limit > Integer.MAX_VALUE) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "Los filtros de búsqueda no son válidos");
        }

        // contador paginas desde 1
        Pageable pageable = PageRequest.of(page - 1, limit,
                Sort.by(Sort.Order.desc("createdAt"), Sort.Order.desc("id")));

        return productRepository.search(categoryId, search.trim(), pageable)
                .map(this::toResponse);
    }

    /**
     * Busca un producto activo.
     *
     * @param id identificador
     * @return el producto activo
     * @throws ResponseStatusException 404 si no existe o está dado de baja
     */
    @Transactional(readOnly = true)
    public ProductDtoResponse findById(Integer id) {
        return toResponse(getActiveOrThrow(id));
    }

    /**
     * Crea un producto activo y guarda sus imágenes. Si la transacción falla, las imágenes se
     * borran.
     *
     * @param request datos del producto
     * @return el producto creado
     * @throws ResponseStatusException 400 si la categoría no existe o las imágenes no son válidas
     */
    @Transactional
    public ProductDtoResponse create(ProductDtoRequest request) {
        List<MultipartFile> files = nonEmpty(request.images());
        validateImageCount(files.size());
        Category category = getCategoryOrThrow(request.categoryId());

        // Guardamos los archivos y dejamos programada su limpieza por si la BD falla
        List<String> urls = fileStorageService.storeAll(files);
        registerFileCleanup(urls, List.of());

        // Un producto nuevo siempre nace activo
        Product product = new Product(request.name().trim(), request.description().trim(),
                request.price(), request.stock(), true, category);
        replaceImages(product, urls);

        return toResponse(productRepository.save(product));
    }

    /**
     * Modifica solo los campos enviados. Las imágenes anteriores se borran después de
     * confirmar la transacción.
     *
     * @param id identificador
     * @param request campos a cambiar
     * @return el producto actualizado
     * @throws ResponseStatusException 400 si no hay cambios o un dato no es válido, 404 si no
     *         existe
     */
    @Transactional
    public ProductDtoResponse update(Integer id, ProductUpdateDtoRequest request) {
        Product product = getActiveOrThrow(id);

        if (!request.hasChanges()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "Debes proporcionar al menos un campo para actualizar");
        }

        // edición parcial de campos que llegaron editados del front
        if (request.categoryId() != null) {
            product.setCategory(getCategoryOrThrow(request.categoryId()));
        }
        if (request.name() != null) {
            product.setName(request.name().trim());
        }
        if (request.description() != null) {
            product.setDescription(request.description().trim());
        }
        if (request.price() != null) {
            product.setPrice(request.price());
        }
        if (request.stock() != null) {
            product.setStock(request.stock());
        }

        // se reemplazan todas las imágenes si editaron el campo
        List<MultipartFile> files = nonEmpty(request.images());
        if (!files.isEmpty()) {
            validateImageCount(files.size());

            List<String> oldUrls = product.getImages().stream()
                    .map(ProductImage::getImageUrl).toList();
            List<String> newUrls = fileStorageService.storeAll(files);
            registerFileCleanup(newUrls, oldUrls);

            replaceImages(product, newUrls);
        }

        return toResponse(productRepository.save(product));
    }

    /**
     * Baja lógica de un producto.
     *
     * @param id identificador
     * @throws ResponseStatusException 404 si no existe o ya está de baja
     */
    @Transactional
    public void deactivate(Integer id) {
        getActiveOrThrow(id).setActive(false);
    }

    /**
     * Baja lógica de varios productos. Los ids que no se encuentran no detienen la operación.
     *
     * @param ids identificadores; los repetidos se ignoran
     * @return ids dados de baja y no encontrados
     */
    @Transactional
    public ProductBulkDeleteDtoResponse deactivateAll(List<Integer> ids) {
        // Set: no se repiten ids, LinkedHashSet: mantiene el orden de llegada
        Set<Integer> requested = new LinkedHashSet<>(ids);
        
        List<Product> found = productRepository.findAllByIdInAndActiveTrue(requested);
        found.forEach(product -> product.setActive(false));

        List<Integer> deleted = found.stream().map(Product::getId).toList();
        List<Integer> notFound = requested.stream()
                .filter(id -> !deleted.contains(id))
                .toList();

        return new ProductBulkDeleteDtoResponse(deleted, notFound);
    }

    // ---------- Auxiliares ----------

    private Product getActiveOrThrow(Integer id) {
        return productRepository.findByIdAndActiveTrue(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND,
                        "Producto no encontrado"));
    }

    /**
     * Busca la categoría o lanza 400, porque es un dato de entrada.
     */
    private Category getCategoryOrThrow(Integer id) {
        return categoryRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.BAD_REQUEST,
                        "La categoría no existe"));
    }

    private void validateImageCount(int count) {
        if (count > MAX_IMAGES) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "Un producto admite un máximo de cuatro imágenes");
        }
    }

    /**
     * Descarta los campos de archivo vacíos.
     */
    private List<MultipartFile> nonEmpty(List<MultipartFile> files) {
        if (files == null) {
            return List.of();
        }
        return files.stream().filter(file -> !file.isEmpty()).toList();
    }

    /**
     * Reemplaza las imágenes del producto, con posiciones desde 1.
     */
    private void replaceImages(Product product, List<String> urls) {
        product.getImages().clear();
        // Hibernate inserta antes de borrar: sin este flush las nuevas chocan con uk_product_images_position
        productRepository.flush();
        for (int i = 0; i < urls.size(); i++) {
            product.addProductImage(new ProductImage(product, (short) (i + 1), urls.get(i)));
        }
    }

    /**
     * Limpia archivos según cómo termine el flujo:
     *  - commit:   borrado de archivos viejos (no se utilizan)
     *  - rollback: borrado archivos nuevos (db no los guardó)
     */
    private void registerFileCleanup(List<String> newUrls, List<String> oldUrls) {
        TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
            @Override
            public void afterCompletion(int status) {
                if (status == STATUS_COMMITTED) {
                    oldUrls.forEach(fileStorageService::delete);
                } else if (status == STATUS_ROLLED_BACK) {
                    newUrls.forEach(fileStorageService::delete);
                }
            }
        });
    }

    // Entity -> DTO (nunca devolvemos la entity)
    private ProductDtoResponse toResponse(Product product) {
        return new ProductDtoResponse(
                product.getId(),
                product.getCategory().getId(),
                product.getCategory().getName(),
                product.getName(),
                product.getDescription(),
                product.getPrice(),
                product.getStock(),
                product.getImages().stream().map(this::toImageResponse).toList(),
                product.getCreatedAt(),
                product.getUpdatedAt()
        );
    }

    private ProductImageDtoResponse toImageResponse(ProductImage image) {
        return new ProductImageDtoResponse(image.getId(), image.getPosition(), image.getImageUrl());
    }

}
