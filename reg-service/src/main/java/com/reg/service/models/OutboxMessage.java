package com.reg.service.models;

import com.reg.service.utils.enums.MessageStatus;
import jakarta.persistence.*;
import lombok.*;
import lombok.experimental.FieldDefaults;

import java.time.OffsetDateTime;

@Entity
@Table(name = "outbox_messages")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
@FieldDefaults(level = AccessLevel.PRIVATE)
public class OutboxMessage {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    Long id;

    @Column(name = "aggregate_id", nullable = false)
    String aggregateId;

    @Column(nullable = false)
    String payload;

    @Column(nullable = false)
    @Enumerated(EnumType.STRING)
    MessageStatus status;

    @Column(name = "created_at", nullable = false)
    OffsetDateTime createdAt;

    @Column(name = "retry_count")
    Integer retryCount;
}
