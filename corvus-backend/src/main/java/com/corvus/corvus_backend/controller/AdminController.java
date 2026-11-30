package com.corvus.corvus_backend.controller;

import com.corvus.corvus_backend.dto.AdminDtoRequest;
import com.corvus.corvus_backend.dto.AdminDtoResponse;
import com.corvus.corvus_backend.dto.LoginAdminDtoRequest;
import com.corvus.corvus_backend.dto.LoginAdminDtoResponse;
import com.corvus.corvus_backend.dto.ApiResponse;
import com.corvus.corvus_backend.service.AdminService;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/**
 * API de administradores, bajo {@code /api/v1/admins}.
 * <p>Las respuestas usan el formato de {@link ApiResponse}; los errores los genera
 * {@link com.corvus.corvus_backend.exception.GlobalExceptionHandler}.
 */
@RestController
@RequestMapping("/api/v1/admins")
public class AdminController {

    private final AdminService adminService;

    /**
     * Crea AdminController con sus datos o dependencias.
     *
     * @param adminService lógica de administradores y sesiones
     */
    public AdminController(AdminService adminService) {
        this.adminService = adminService;
    }

    /**
     * {@code POST /api/v1/admins/login}: inicia sesión. Ruta pública: no requiere token.
     *
     * @param request cuerpo JSON con correo y contraseña
     * @return 200 con el token JWT y los datos del administrador. Errores: 400 si falta
     *         un campo, 401 si el correo o la contraseña no coinciden
     */
    @PostMapping("/login")
    public ApiResponse<LoginAdminDtoResponse> login(@Valid @RequestBody LoginAdminDtoRequest request) {
        return ApiResponse.ok("Sesión iniciada correctamente", adminService.login(request));
    }

    /**
     * {@code GET /api/v1/admins/me}: datos del administrador que inició sesión.
     * Requiere token ({@code Authorization: Bearer <token>}); sin él responde 401.
     *
     * @param jwt token ya validado; su {@code sub} es el id del administrador
     * @return 200 con el administrador. Error: 404 si ya no existe
     */
    @GetMapping("/me")
    public ApiResponse<AdminDtoResponse> me(@AuthenticationPrincipal Jwt jwt) {
        return ApiResponse.ok(adminService.getProfile(Integer.valueOf(jwt.getSubject())));
    }

    /**
     * {@code GET /api/v1/admins}: lista los administradores, del más reciente al más antiguo.
     * Requiere token ({@code Authorization: Bearer <token>}); sin él responde 401.
     *
     * @return 200 con la lista
     */
    @GetMapping
    public ApiResponse<List<AdminDtoResponse>> findAll() {
        return ApiResponse.ok(adminService.findAll());
    }

    /**
     * {@code POST /api/v1/admins}: crea un administrador.
     * Requiere token ({@code Authorization: Bearer <token>}); sin él responde 401.
     *
     * @param request cuerpo JSON con correo y contraseña
     * @return 201 con el administrador creado. Errores: 400 si los datos no son válidos,
     *         409 si el correo ya está registrado
     */
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public ApiResponse<AdminDtoResponse> create(@Valid @RequestBody AdminDtoRequest request) {
        return ApiResponse.ok("Administrador creado correctamente", adminService.create(request));
    }
}
