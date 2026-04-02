package com.reg.service.services.jobs;

import com.reg.service.models.OutboxMessage;
import com.reg.service.repositories.OutboxRepository;
import com.reg.service.services.OutboxService;
import com.reg.service.utils.enums.MessageStatus;
import lombok.RequiredArgsConstructor;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.util.List;

@Component
@RequiredArgsConstructor
public class OutboxScheduler {

    private final OutboxRepository outboxRepository;
    private final OutboxService outboxService;

    @Scheduled(fixedDelay = 3000)
    public void processOutbox() {
        List<OutboxMessage> pendingMessages = outboxRepository.findTop50ByStatusOrderByCreatedAtAsc(MessageStatus.PENDING);

        for (OutboxMessage message : pendingMessages) {
            outboxService.processMessage(message.getId());
        }
    }
}
