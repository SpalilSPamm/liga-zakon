package com.reg.service.emailsrv.dtos;

public record UserRegisteredEvent(
        String email,
        String fullName,
        String phoneNumber,
        String eventId
) {
}
