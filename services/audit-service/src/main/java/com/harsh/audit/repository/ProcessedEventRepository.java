package com.harsh.audit.repository;

import com.harsh.audit.domain.ProcessedEvent;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

/**
 * Repository for idempotency tracking.
 * {@link #existsById(Object)} (inherited) is the primary operation used to
 * detect already-processed events before persisting a duplicate audit log.
 */
@Repository
public interface ProcessedEventRepository extends JpaRepository<ProcessedEvent, String> {
    // existsById(String eventId) is inherited from JpaRepository — used for idempotency checks
}
