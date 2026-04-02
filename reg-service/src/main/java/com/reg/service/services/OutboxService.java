package com.reg.service.services;

import com.reg.service.models.OutboxMessage;

public interface OutboxService {
    void saveEvent(String aggregateId, Object event);
    void processMessage(Long messageId);
}
