package com.reg.service.repositories;

import com.reg.service.models.OutboxMessage;
import com.reg.service.utils.enums.MessageStatus;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface OutboxRepository extends JpaRepository<OutboxMessage, Long> {
    List<OutboxMessage> findTop50ByStatusOrderByCreatedAtAsc(MessageStatus status);
}
