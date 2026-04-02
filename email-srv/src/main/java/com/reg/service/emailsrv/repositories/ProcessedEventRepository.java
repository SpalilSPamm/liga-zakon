package com.reg.service.emailsrv.repositories;

import com.reg.service.emailsrv.models.ProcessedEvent;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ProcessedEventRepository extends JpaRepository<ProcessedEvent, String> {
}