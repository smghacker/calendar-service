package com.acme.invites.repository;


import com.acme.invites.domain.EmailDeliveryStatusEvent;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.util.Optional;

public interface EmailDeliveryStatusEventRepository extends JpaRepository<EmailDeliveryStatusEvent, Long> {
    @Query("""
              SELECT e FROM EmailDeliveryStatusEvent e
              WHERE e.meetingId = :meetingId
                AND e.recipientEmail = :email
              ORDER BY e.eventAt DESC
              LIMIT 1
            """)
    Optional<EmailDeliveryStatusEvent> findLatestStatus(String meetingId, String email);
}
