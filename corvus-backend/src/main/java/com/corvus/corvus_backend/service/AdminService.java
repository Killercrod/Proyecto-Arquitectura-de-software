package com.corvus.corvus_backend.service;

import com.corvus.corvus_backend.dto.AdminDtoRequest;
import com.corvus.corvus_backend.dto.AdminDtoResponse;
import com.corvus.corvus_backend.dto.LoginAdminDtoRequest;
import com.corvus.corvus_backend.dto.LoginAdminDtoResponse;
import com.corvus.corvus_backend.model.Admin;
import com.corvus.corvus_backend.repository.AdminRepository;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.List;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.JwsHeader;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

/**
 * Lógica de administradores: inicio de sesión, perfil, listado y alta.
 */
@Service
public class AdminService {

    private final AdminRepository adminRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtEncoder jwtEncoder;
    private final long expiresInMinutes;

    // Se compara contra este hash cuando el correo no existe, para que el login tarde
    // lo mismo y no revele qué correos están registrados
    private final String dummyHash;

    /**
     * Crea el servicio con sus dependencias.
     *
     * @param adminRepository acceso a administradores
     * @param passwordEncoder cifrado de contraseñas
     * @param jwtEncoder generador de tokens
     * @param expiresInMinutes vigencia del token ({@code app.jwt.expires-in-minutes})
     */
    public AdminService(AdminRepository adminRepository, PasswordEncoder passwordEncoder,
                        JwtEncoder jwtEncoder,
                        @Value("${app.jwt.expires-in-minutes}") long expiresInMinutes) {
        this.adminRepository = adminRepository;
        this.passwordEncoder = passwordEncoder;
        this.jwtEncoder = jwtEncoder;
        this.expiresInMinutes = expiresInMinutes;
        this.dummyHash = passwordEncoder.encode("contraseña-de-relleno");
    }

    /**
     * Comprueba las credenciales y genera el token.
     *
     * @param request correo y contraseña
     * @return token y datos del administrador
     * @throws ResponseStatusException 401 si el correo o la contraseña no coinciden
     */
    public LoginAdminDtoResponse login(LoginAdminDtoRequest request) {
        Admin admin = adminRepository.findByEmail(normalize(request.email())).orElse(null);

        boolean validPassword = passwordEncoder.matches(request.password(),
                admin != null ? admin.getPasswordHash() : dummyHash);

        if (admin == null || !validPassword) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Correo o contraseña incorrectos");
        }

        return new LoginAdminDtoResponse(generateToken(admin), toResponse(admin));
    }

    /**
     * Datos del administrador que inició sesión.
     *
     * @param id identificador
     * @return el administrador
     * @throws ResponseStatusException 404 si no existe
     */
    @Transactional(readOnly = true)
    public AdminDtoResponse getProfile(Integer id) {
        return toResponse(adminRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND,
                        "Administrador no encontrado")));
    }

    /**
     * Lista los administradores.
     *
     * @return administradores, del más reciente al más antiguo
     */
    @Transactional(readOnly = true)
    public List<AdminDtoResponse> findAll() {
        return adminRepository.findAll(Sort.by(Sort.Direction.DESC, "createdAt"))
                .stream().map(this::toResponse).toList();
    }

    /**
     * Da de alta un administrador con la contraseña cifrada.
     *
     * @param request correo y contraseña
     * @return el administrador creado
     * @throws ResponseStatusException 400 si la contraseña pasa de 72 bytes, 409 si el correo
     *         ya existe
     */
    @Transactional
    public AdminDtoResponse create(AdminDtoRequest request) {
        // BCrypt limita bytes, no caracteres (@Size): "ñ" o las vocales con acento ocupan 2
        if (request.password().getBytes(StandardCharsets.UTF_8).length > 72) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "La contraseña es demasiado larga");
        }

        String email = normalize(request.email());

        if (adminRepository.existsByEmail(email)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "Ya existe un administrador con ese correo");
        }

        Admin admin = new Admin(email, passwordEncoder.encode(request.password()));
        return toResponse(adminRepository.save(admin));
    }

    private String generateToken(Admin admin) {
        Instant now = Instant.now();

        JwtClaimsSet claims = JwtClaimsSet.builder()
                .subject(String.valueOf(admin.getId()))
                .claim("email", admin.getEmail())
                .issuedAt(now)
                .expiresAt(now.plus(expiresInMinutes, ChronoUnit.MINUTES))
                .build();

        JwsHeader header = JwsHeader.with(MacAlgorithm.HS256).build();
        return jwtEncoder.encode(JwtEncoderParameters.from(header, claims)).getTokenValue();
    }

    private String normalize(String email) {
        return email.trim().toLowerCase();
    }

    private AdminDtoResponse toResponse(Admin admin) {
        return new AdminDtoResponse(admin.getId(), admin.getEmail(), admin.getCreatedAt());
    }
}
