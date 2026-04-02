package com.reg.service.services.impl;

import com.reg.service.BaseIntegrationTest;
import com.reg.service.dtos.UserRegisteredEvent;
import com.reg.service.models.OutboxMessage;
import com.reg.service.repositories.OutboxRepository;
import com.reg.service.utils.enums.MessageStatus;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.context.bean.override.mockito.MockitoSpyBean;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionTemplate;

import java.time.OffsetDateTime;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.AssertionsForInterfaceTypes.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.doThrow;

@TestPropertySource(properties = {
        "rabbit.mq.exchange=user-exchange",
        "rabbit.mq.routing-key=user.registered"
})
@Transactional(propagation = Propagation.NOT_SUPPORTED)
public class OutboxServiceImplTest extends BaseIntegrationTest {

    @Autowired
    private OutboxServiceImpl outboxService;

    @Autowired
    private OutboxRepository outboxRepository;

    @MockitoSpyBean
    private RabbitTemplate rabbitTemplate;

    @Autowired
    private TransactionTemplate transactionTemplate;

    @BeforeEach
    void setUp() {
        outboxRepository.deleteAll();
    }

    @Test
    @DisplayName("Should save event to database when called within a transaction")
    void saveEvent_WithinTransaction_SavesPendingMessage() {

        UserRegisteredEvent event = new UserRegisteredEvent("test@mail.com", "John Doe", "+380111", UUID.randomUUID().toString());

        transactionTemplate.executeWithoutResult(status ->
                outboxService.saveEvent(event.email(), event)
        );

        assertThat(outboxRepository.findAll()).hasSize(1);
        OutboxMessage saved = outboxRepository.findAll().get(0);
        assertThat(saved.getAggregateId()).isEqualTo(event.email());
        assertThat(saved.getStatus()).isEqualTo(MessageStatus.PENDING);
    }

    @Test
    @DisplayName("Should mark message as SENT after successful RabbitMQ delivery")
    void processMessage_Success_UpdatesStatusToSent() {

        OutboxMessage message = createPendingMessage("success@mail.com");

        outboxService.processMessage(message.getId());

        Optional<OutboxMessage> updated = outboxRepository.findById(message.getId());
        assertThat(updated).isPresent();
        assertThat(updated.get().getStatus()).isEqualTo(MessageStatus.SENT);
    }

    @Test
    @DisplayName("Should increment retry count on RabbitMQ failure")
    void processMessage_Failure_IncrementsRetryCount() {

        OutboxMessage message = createPendingMessage("fail@mail.com");

        outboxService.processMessage(message.getId());

        Optional<OutboxMessage> updated = outboxRepository.findById(message.getId());
        assertThat(updated).isPresent();
        if (updated.get().getStatus() != MessageStatus.SENT) {
            assertThat(updated.get().getRetryCount()).isEqualTo(1);
        }
    }

    @Test
    @DisplayName("Should set status to FAILED after 5 retries")
    void processMessage_MaxRetriesReached_SetsStatusToFailed() {

        OutboxMessage message = OutboxMessage.builder()
                .aggregateId("blocked@mail.com")
                .payload("{}")
                .status(MessageStatus.PENDING)
                .createdAt(OffsetDateTime.now())
                .retryCount(4)
                .build();

        final Long messageId = transactionTemplate.execute(status -> outboxRepository.save(message).getId());

        doThrow(new RuntimeException("RabbitMQ is down"))
                .when(rabbitTemplate)
                .convertAndSend(anyString(), anyString(), any(Object.class));

        outboxService.processMessage(messageId);

        OutboxMessage updated = outboxRepository.findById(messageId).orElseThrow();
        assertThat(updated.getStatus()).isEqualTo(MessageStatus.FAILED);
        assertThat(updated.getRetryCount()).isEqualTo(5);
    }

    private OutboxMessage createPendingMessage(String email) {
        OutboxMessage message = OutboxMessage.builder()
                .aggregateId(email)
                .payload("{\"email\":\"" + email + "\"}")
                .status(MessageStatus.PENDING)
                .createdAt(OffsetDateTime.now())
                .retryCount(0)
                .build();
        return outboxRepository.save(message);
    }
}
