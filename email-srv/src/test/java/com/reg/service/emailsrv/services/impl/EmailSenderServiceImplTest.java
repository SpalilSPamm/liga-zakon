package com.reg.service.emailsrv.services.impl;

import com.reg.service.emailsrv.dtos.UserRegisteredEvent;
import jakarta.mail.internet.MimeMessage;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.mail.javamail.JavaMailSender;
import org.thymeleaf.TemplateEngine;
import org.thymeleaf.context.Context;

import java.util.UUID;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class EmailSenderServiceImplTest {

    @Mock
    private JavaMailSender mailSender;

    @Mock
    private TemplateEngine templateEngine;

    @InjectMocks
    private EmailSenderServiceImpl emailSenderService;

    @Test
    @DisplayName("Should successfully process template and call mailSender.send()")
    void sendWelcomeEmail_Success() {

        UserRegisteredEvent event = new UserRegisteredEvent(
                "test@example.com",
                "Коваленко Олександр",
                "+380671112233",
                UUID.randomUUID().toString()
        );

        MimeMessage mimeMessage = mock(MimeMessage.class);

        when(mailSender.createMimeMessage()).thenReturn(mimeMessage);
        when(templateEngine.process(eq("templates/welcome"), any(Context.class)))
                .thenReturn("<html><body>Welcome!</body></html>");

        emailSenderService.sendWelcomeEmail(event);

        verify(mailSender, times(1)).send(mimeMessage);
        verify(templateEngine, times(1)).process(eq("templates/welcome"), any(Context.class));
    }

    @Test
    @DisplayName("Should log error and not throw exception when mail sending fails")
    void sendWelcomeEmail_MailSenderThrowsException_HandledGracefully() {

        UserRegisteredEvent event = new UserRegisteredEvent("fail@test.com", "Name", "000",   UUID.randomUUID().toString());
        MimeMessage mimeMessage = mock(MimeMessage.class);

        when(mailSender.createMimeMessage()).thenReturn(mimeMessage);
        when(templateEngine.process(anyString(), any(Context.class))).thenReturn("Content");

        doThrow(new RuntimeException("SMTP Server connection failed")).when(mailSender).send(any(MimeMessage.class));

        emailSenderService.sendWelcomeEmail(event);

        verify(mailSender).send(any(MimeMessage.class));
    }

    @Test
    @DisplayName("Should handle template engine errors without crashing")
    void sendWelcomeEmail_TemplateEngineFails_HandledGracefully() {

        UserRegisteredEvent event = new UserRegisteredEvent("fail@test.com", "Name", "000", UUID.randomUUID().toString());

        when(templateEngine.process(anyString(), any(Context.class)))
                .thenThrow(new RuntimeException("Template not found"));

        emailSenderService.sendWelcomeEmail(event);

        verify(mailSender, never()).send(any(MimeMessage.class));
    }
}