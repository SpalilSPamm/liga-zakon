package com.reg.service.services.impl;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.reg.service.models.OutboxMessage;
import com.reg.service.repositories.OutboxRepository;
import com.reg.service.services.OutboxService;
import com.reg.service.utils.enums.MessageStatus;
import com.reg.service.utils.exceptions.EntityNotFoundException;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.amqp.core.Message;
import org.springframework.amqp.core.MessageProperties;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.nio.charset.StandardCharsets;
import java.time.OffsetDateTime;

@Slf4j
@Service
@RequiredArgsConstructor
public class OutboxServiceImpl implements OutboxService {

    @Value("${rabbit.mq.exchange}")
    private String rabbitExchange;
    @Value("${rabbit.mq.routing-key}")
    private String rabbitRoutingKey;
    private final OutboxRepository outboxRepository;
    private final ObjectMapper objectMapper;
    private final RabbitTemplate rabbitTemplate;

    @Transactional(propagation = Propagation.MANDATORY)
    public void saveEvent(String aggregateId, Object event) {
        try {
            String payload = objectMapper.writeValueAsString(event);
            OutboxMessage message = OutboxMessage.builder()
                    .aggregateId(aggregateId)
                    .payload(payload)
                    .status(MessageStatus.PENDING)
                    .createdAt(OffsetDateTime.now())
                    .retryCount(0)
                    .build();
            outboxRepository.save(message);
        } catch (JsonProcessingException e) {
            throw new RuntimeException("Failed to serialize event", e);
        }
    }

    @Override
    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void processMessage(Long messageId) {

        OutboxMessage message = outboxRepository.findById(messageId)
                .orElseThrow(() -> new EntityNotFoundException("Message not found"));

        try {

            MessageProperties props = new MessageProperties();
            props.setContentType(MessageProperties.CONTENT_TYPE_JSON);

            Message amqpMessage = new Message(
                    message.getPayload().getBytes(StandardCharsets.UTF_8),
                    props
            );

            rabbitTemplate.send(rabbitExchange, rabbitRoutingKey, amqpMessage);
            message.setStatus(MessageStatus.SENT);
            outboxRepository.save(message);
            log.info("Successfully sent outbox message for user: {}", message.getAggregateId());
        } catch (Exception e) {
            log.error("Failed to send message ID: {}. Retry count: {}", message.getId(), message.getRetryCount());

            int newRetryCount = (message.getRetryCount() == null ? 0 : message.getRetryCount()) + 1;
            message.setRetryCount(newRetryCount);

            if (newRetryCount >= 5) message.setStatus(MessageStatus.FAILED);

            outboxRepository.save(message);
        }
    }
}
