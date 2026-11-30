package com.corvus.corvus_backend.config;

import java.nio.file.Path;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.ResourceHandlerRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

/**
 * Publica la carpeta de imágenes: {@code GET /uploads/products/x.jpg} sirve el archivo
 * guardado en {@code app.upload-dir}.
 */
@Configuration
public class WebConfig implements WebMvcConfigurer {

    private final String uploadLocation;

    /**
     * Crea WebConfig con sus datos o dependencias.
     *
     * @param uploadDir carpeta de {@code app.upload-dir}
     */
    public WebConfig(@Value("${app.upload-dir}") String uploadDir) {
        this.uploadLocation = Path.of(uploadDir).toAbsolutePath().normalize().toUri().toString();
    }

    /**
     * Asocia {@code /uploads/**} con la carpeta de imágenes.
     *
     * @param registry registro de recursos estáticos
     */
    @Override
    public void addResourceHandlers(ResourceHandlerRegistry registry) {
        registry.addResourceHandler("/uploads/**").addResourceLocations(uploadLocation);
    }
}
