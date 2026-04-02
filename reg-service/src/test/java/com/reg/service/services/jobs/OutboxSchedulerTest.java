package com.reg.service.services.jobs;

import com.reg.service.BaseIntegrationTest;
import com.reg.service.models.OutboxMessage;
import com.reg.service.repositories.OutboxRepository;
import com.reg.service.services.OutboxService;
import com.reg.service.utils.enums.MessageStatus;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.test.context.bean.override.mockito.MockitoSpyBean;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.time.OffsetDateTime;

import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.*;

@Transactional(propagation = Propagation.NOT_SUPPORTED)
public class OutboxSchedulerTest extends BaseIntegrationTest {

    @Autowired
    private OutboxScheduler outboxScheduler;

    @Autowired
    private OutboxRepository outboxRepository;

    @MockitoSpyBean
    private OutboxService outboxService;

    @BeforeEach
    void setUp() {
        outboxRepository.deleteAll();
    }

    @Test
    @DisplayName("Should process only pending messages and call outboxService for each")
    void processOutbox_PendingMessagesExist_CallsProcessMessage() {

        OutboxMessage pending1 = saveMessage("user1@mail.com", MessageStatus.PENDING);
        OutboxMessage pending2 = saveMessage("user2@mail.com", MessageStatus.PENDING);
        OutboxMessage alreadySent = saveMessage("user3@mail.com", MessageStatus.SENT);
        OutboxMessage failed = saveMessage("user4@mail.com", MessageStatus.FAILED);

        outboxScheduler.processOutbox();

        verify(outboxService, times(2)).processMessage(anyLong());

        verify(outboxService).processMessage(pending1.getId());
        verify(outboxService).processMessage(pending2.getId());

        verify(outboxService, never()).processMessage(alreadySent.getId());
        verify(outboxService, never()).processMessage(failed.getId());
    }

    @Test
    @DisplayName("Should do nothing when no pending messages exist")
    void processOutbox_NoPendingMessages_DoesNotCallService() {

        saveMessage("old@mail.com", MessageStatus.SENT);

        outboxScheduler.processOutbox();

        verify(outboxService, never()).processMessage(anyLong());
    }

    private OutboxMessage saveMessage(String email, MessageStatus status) {
        return outboxRepository.save(OutboxMessage.builder()
                .aggregateId(email)
                .payload("{}")
                .status(status)
                .createdAt(OffsetDateTime.now())
                .retryCount(0)
                .build());
    }
}