package com.corvus.corvus_backend.dto;

import java.time.LocalDateTime;

public record AdminDtoResponse(Integer id, String email, LocalDateTime createdAt) {
}
