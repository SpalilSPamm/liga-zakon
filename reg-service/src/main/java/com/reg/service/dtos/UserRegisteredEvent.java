package com.reg.service.dtos;

public record UserRegisteredEvent(
        String email,
        String fullName,
        String phoneNumber,
        String eventId
) {
}
