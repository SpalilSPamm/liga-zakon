package com.reg.service.emailsrv.services;

import com.reg.service.emailsrv.TestcontainersConfiguration;
import com.reg.service.emailsrv.dtos.UserRegisteredEvent;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.bean.override.mockito.MockitoSpyBean;

import java.time.Duration;

import static org.awaitility.Awaitility.await;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@SpringBootTest
@Import(TestcontainersConfiguration.class)
class UserNotificationListenerIntegrationTest {

    @Autowired
    private RabbitTemplate rabbitTemplate;

    @MockitoSpyBean
    private EmailSenderService emailSenderService;

    @Value("${rabbit.mq.main-queue}")
    private String queueName;

    @Test
    @DisplayName("Should successfully consume message and call email service")
    void handleUserRegistration_Success() {

        UserRegisteredEvent event = new UserRegisteredEvent(
                "test@example.com",
                "Ivan Ivanov",
                "+380991112233"
        );

        rabbitTemplate.convertAndSend(queueName, event);

        await().atMost(Duration.ofSeconds(5)).untilAsserted(() -> {
            verify(emailSenderService, times(1)).sendWelcomeEmail(event);
        });
    }

    @Test
    @DisplayName("Should retry processing when email service fails")
    void handleUserRegistration_RetryOnFailure() {

        UserRegisteredEvent event = new UserRegisteredEvent("fail@test.com", "Failing User", "000");

        doThrow(new RuntimeException("SMTP Down"))
                .when(emailSenderService).sendWelcomeEmail(any(UserRegisteredEvent.class));

        rabbitTemplate.convertAndSend(queueName, event);

        await().atMost(Duration.ofSeconds(10)).untilAsserted(() -> {

            verify(emailSenderService, times(3)).sendWelcomeEmail(any(UserRegisteredEvent.class));
        });
    }
}