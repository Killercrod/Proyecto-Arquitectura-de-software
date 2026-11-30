package com.corvus.corvus_backend.exception;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.corvus.corvus_backend.config.SecurityConfig;
import com.corvus.corvus_backend.controller.AdminController;
import com.corvus.corvus_backend.controller.ProductController;
import com.corvus.corvus_backend.repository.AdminRepository;
import com.corvus.corvus_backend.repository.CategoryRepository;
import com.corvus.corvus_backend.repository.ProductRepository;
import com.corvus.corvus_backend.service.AdminService;
import com.corvus.corvus_backend.service.FileStorageService;
import com.corvus.corvus_backend.service.ProductService;
import java.time.Instant;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.dao.DataAccessResourceFailureException;
import org.springframework.data.domain.Page;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.JwsHeader;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.CannotCreateTransactionException;
import org.springframework.web.multipart.MultipartException;

/** Códigos y mensajes de error: se usan los services reales y se simulan los repositorios. */
@WebMvcTest({ProductController.class, AdminController.class})
@Import({SecurityConfig.class, ProductService.class, AdminService.class})
class GlobalExceptionHandlerTest {

    private static final String DB_MESSAGE =
            "No se pudo conectar con la base de datos. Intenta más tarde";

    @Autowired
    private MockMvc mvc;

    @Autowired
    private JwtEncoder jwtEncoder;

    @MockitoBean
    private ProductRepository productRepository;

    @MockitoBean
    private CategoryRepository categoryRepository;

    @MockitoBean
    private AdminRepository adminRepository;

    @MockitoBean
    private FileStorageService fileStorageService;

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
    void missingProductReturns404() throws Exception {
        mvc.perform(get("/api/v1/products/999"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.message").value("Producto no encontrado"));
    }

    @Test
    void databaseDownWhenOpeningTransactionReturns500WithClearMessage() throws Exception {
        when(productRepository.findByIdAndActiveTrue(any()))
                .thenThrow(new CannotCreateTransactionException("sin conexión"));

        mvc.perform(get("/api/v1/products/1"))
                .andExpect(status().isInternalServerError())
                .andExpect(jsonPath("$.success").value(false))
                .andExpect(jsonPath("$.message").value(DB_MESSAGE));
    }

    @Test
    void databaseDownDuringQueryReturns500WithClearMessage() throws Exception {
        when(productRepository.findByIdAndActiveTrue(any()))
                .thenThrow(new DataAccessResourceFailureException("conexión perdida"));

        mvc.perform(get("/api/v1/products/1"))
                .andExpect(status().isInternalServerError())
                .andExpect(jsonPath("$.message").value(DB_MESSAGE));
    }

    @Test
    void pageBeyondSupportedOffsetReturns400() throws Exception {
        mvc.perform(get("/api/v1/products").param("page", "2147483647").param("limit", "100"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("Los filtros de búsqueda no son válidos"));
    }

    @Test
    void passwordOver72BytesReturns400() throws Exception {
        // 40 caracteres, pero 80 bytes en UTF-8: pasa @Size y BCrypt la rechaza
        String body = "{\"email\":\"a@corvus.com\",\"password\":\"" + "ñ".repeat(40) + "\"}";

        mvc.perform(post("/api/v1/admins")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body)
                        .header(HttpHeaders.AUTHORIZATION, bearer()))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.success").value(false));
    }

    @Test
    void malformedMultipartReturns400() throws Exception {
        // MockMvc no analiza el multipart real, así que la excepción se simula
        when(productRepository.findByIdAndActiveTrue(any()))
                .thenThrow(new MultipartException("formulario incompleto"));

        mvc.perform(get("/api/v1/products/1"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("El formulario enviado no es válido"));
    }

    @Test
    void unacceptableResponseTypeIsNotAServerError() throws Exception {
        when(productRepository.search(any(), any(), any())).thenReturn(Page.empty());

        mvc.perform(get("/api/v1/products").accept(MediaType.APPLICATION_XML))
                .andExpect(status().isNotAcceptable())
                .andExpect(jsonPath("$.success").value(false));
    }
}
