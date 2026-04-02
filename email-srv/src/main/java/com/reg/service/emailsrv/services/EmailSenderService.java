package com.reg.service.emailsrv.services;

import com.reg.service.emailsrv.dtos.UserRegisteredEvent;

public interface EmailSenderService {
    void sendWelcomeEmail(UserRegisteredEvent event);
}
