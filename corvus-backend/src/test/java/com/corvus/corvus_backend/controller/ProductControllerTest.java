package com.corvus.corvus_backend.controller;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.options;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.corvus.corvus_backend.config.SecurityConfig;
import com.corvus.corvus_backend.dto.ProductBulkDeleteDtoResponse;
import com.corvus.corvus_backend.dto.ProductDtoRequest;
import com.corvus.corvus_backend.dto.ProductDtoResponse;
import com.corvus.corvus_backend.dto.ProductImageDtoResponse;
import com.corvus.corvus_backend.dto.ProductUpdateDtoRequest;
import com.corvus.corvus_backend.service.ProductService;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDateTime;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.JwsHeader;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.web.server.ResponseStatusException;

/**
 * Contrato HTTP de /api/v1/products tal como lo consume el frontend:
 * rutas, forma { success, data, pagination }, seguridad y CORS.
 */
@WebMvcTest(ProductController.class)
@Import(SecurityConfig.class)
class ProductControllerTest {

    private static final String BASE = "/api/v1/products";

    @Autowired
    private MockMvc mvc;

    @Autowired
    private JwtEncoder jwtEncoder;

    @MockitoBean
    private ProductService productService;

    private static ProductDtoResponse sample(long id) {
        return new ProductDtoResponse(id, 2L, "Figuras", "Luffy Gear 5", "Figura de PVC",
                new BigDecimal("899.90"), 5,
                List.of(new ProductImageDtoResponse(10L, 1, "/uploads/products/a.jpg")),
                LocalDateTime.of(2026, 11, 1, 12, 0), null);
    }

    private String bearer() {
        JwtClaimsSet claims = JwtClaimsSet.builder()
                .subject("1")
                .issuedAt(Instant.now())
                .expiresAt(Instant.now().plusSeconds(600))
                .build();
        JwsHeader header = JwsHeader.with(MacAlgorithm.HS256).build();
        return "Bearer " + jwtEncoder.encode(JwtEncoderParameters.from(header, claims)).getTokenValue();
    }

    @Test
    void listIsPublicPaginatedAndForwardsFilters() throws Exception {
        when(productService.findAll(2, 5, null, "luffy"))
                .thenReturn(new PageImpl<>(List.of(sample(1)), PageRequest.of(1, 5), 6));

        mvc.perform(get(BASE).param("page", "2").param("limit", "5").param("search", "luffy"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data[0].id").value(1))
                .andExpect(jsonPath("$.data[0].categoryName").value("Figuras"))
                .andExpect(jsonPath("$.data[0].images[0].url").value("/uploads/products/a.jpg"))
                .andExpect(jsonPath("$.data[0].images[0].position").value(1))
                .andExpect(jsonPath("$.pagination.page").value(2))
                .andExpect(jsonPath("$.pagination.limit").value(5))
                .andExpect(jsonPath("$.pagination.total").value(6))
                .andExpect(jsonPath("$.pagination.totalPages").value(2));
    }

    @Test
    void listUsesDefaultsWhenNoParams() throws Exception {
        when(productService.findAll(1, 12, null, ""))
                .thenReturn(new PageImpl<>(List.of(), PageRequest.of(0, 12), 0));

        mvc.perform(get(BASE))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data").isEmpty());
    }

    @Test
    void findByIdReturnsData() throws Exception {
        when(productService.findById(1L)).thenReturn(sample(1));

        mvc.perform(get(BASE + "/1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.name").value("Luffy Gear 5"))
                .andExpect(jsonPath("$.pagination").doesNotExist());
    }

    @Test
    void findByIdMissingReturns404WithErrorShape() throws Exception {
        when(productService.findById(99L))
                .thenThrow(new ResponseStatusException(HttpStatus.NOT_FOUND, "Producto no encontrado"));

        mvc.perform(get(BASE + "/99"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.success").value(false))
                .andExpect(jsonPath("$.message").value("Producto no encontrado"))
                .andExpect(jsonPath("$.data").doesNotExist());
    }

    @Test
    void createWithoutTokenIsRejected() throws Exception {
        mvc.perform(multipart(BASE).param("name", "x"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.success").value(false));
    }

    @Test
    void createWithTokenReturns201() throws Exception {
        when(productService.create(any(ProductDtoRequest.class))).thenReturn(sample(3));
        MockMultipartFile image = new MockMultipartFile("images", "a.jpg", "image/jpeg", new byte[16]);

        mvc.perform(multipart(BASE).file(image)
                        .param("categoryId", "2")
                        .param("name", "Luffy Gear 5")
                        .param("description", "Figura de PVC")
                        .param("price", "899.90")
                        .param("stock", "5")
                        .header(HttpHeaders.AUTHORIZATION, bearer()))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.id").value(3));
    }

    @Test
    void createWithInvalidFieldsReturns400() throws Exception {
        mvc.perform(multipart(BASE)
                        .param("categoryId", "2")
                        .param("price", "-1")
                        .param("stock", "5")
                        .header(HttpHeaders.AUTHORIZATION, bearer()))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.success").value(false));
    }

    @Test
    void patchWithTokenUpdatesPartially() throws Exception {
        when(productService.update(eq(1L), any(ProductUpdateDtoRequest.class))).thenReturn(sample(1));

        mvc.perform(multipart(HttpMethod.PATCH, BASE + "/1")
                        .param("stock", "7")
                        .header(HttpHeaders.AUTHORIZATION, bearer()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.id").value(1));
    }

    @Test
    void deleteWithTokenDeactivates() throws Exception {
        mvc.perform(delete(BASE + "/1").header(HttpHeaders.AUTHORIZATION, bearer()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.message").value("Producto desactivado correctamente"))
                .andExpect(jsonPath("$.data").doesNotExist());

        verify(productService).deactivate(1L);
    }

    @Test
    void deleteWithoutTokenIsRejected() throws Exception {
        mvc.perform(delete(BASE + "/1"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void corsPreflightFromFrontendIsAllowed() throws Exception {
        mvc.perform(options(BASE + "/1")
                        .header(HttpHeaders.ORIGIN, "http://localhost:5173")
                        .header(HttpHeaders.ACCESS_CONTROL_REQUEST_METHOD, "PATCH")
                        .header(HttpHeaders.ACCESS_CONTROL_REQUEST_HEADERS, "authorization"))
                .andExpect(status().isOk())
                .andExpect(header().string(HttpHeaders.ACCESS_CONTROL_ALLOW_ORIGIN, "http://localhost:5173"));
    }

    @Test
    void bulkDeleteReportsDeletedAndNotFound() throws Exception {
        when(productService.deactivateAll(List.of(1L, 2L, 99L)))
                .thenReturn(new ProductBulkDeleteDtoResponse(List.of(1L, 2L), List.of(99L)));

        mvc.perform(delete(BASE)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"ids\":[1,2,99]}")
                        .header(HttpHeaders.AUTHORIZATION, bearer()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.deleted[1]").value(2))
                .andExpect(jsonPath("$.data.notFound[0]").value(99));
    }

    @Test
    void bulkDeleteWithEmptyIdsReturns400() throws Exception {
        mvc.perform(delete(BASE)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"ids\":[]}")
                        .header(HttpHeaders.AUTHORIZATION, bearer()))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.success").value(false));
    }

    @Test
    void bulkDeleteWithoutTokenIsRejected() throws Exception {
        mvc.perform(delete(BASE)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"ids\":[1]}"))
                .andExpect(status().isUnauthorized());
    }
}
