package com.reg.service.emailsrv.services;

import com.reg.service.emailsrv.dtos.UserRegisteredEvent;
import com.reg.service.emailsrv.models.ProcessedEvent;
import com.reg.service.emailsrv.repositories.ProcessedEventRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.messaging.handler.annotation.Header;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;
import java.util.Optional;

@Slf4j
@Component
@RequiredArgsConstructor
public class UserNotificationListener {

    private final EmailSenderService emailService;
    private final ProcessedEventRepository processedEventRepository;

    @RabbitListener(queues = "${rabbit.mq.main-queue}")
    public void handleUserRegistration(
            UserRegisteredEvent event,
            @Header(name = "amqp_retryCount", required = false) Integer retryCount
    ) {

        if (processedEventRepository.existsById(event.eventId())) {
            log.warn("Event with ID {} already processed. Skipping.", event.eventId());
            return;
        }

        int currentAttempt = Optional.ofNullable(retryCount).orElse(0) + 1;
        log.info("Received registration event for user: {}. Attempt: {}", event.email(), currentAttempt);

        try {
            emailService.sendWelcomeEmail(event);
            processedEventRepository.save(new ProcessedEvent(event.eventId(), LocalDateTime.now()));
            log.info("Successfully processed notification for user: {} on attempt: {}", event.email(), currentAttempt);
        } catch (Exception e) {
            log.error("Failed to process notification for {} on attempt: {}. Error: {}",
                    event.email(), currentAttempt, e.getMessage());

            throw e;
        }
    }
}
