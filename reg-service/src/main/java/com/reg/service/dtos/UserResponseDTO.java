package com.reg.service.dtos;

import java.time.OffsetDateTime;

public record UserResponseDTO(
        Long id,
        String fullName,
        String email,
        String phoneNumber,
        OffsetDateTime creationTime
) {
}
