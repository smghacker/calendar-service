package com.acme.invites.service;

import com.acme.invites.web.dto.RecipientStatus;
import jakarta.persistence.EntityManager;
import jakarta.persistence.Tuple;
import lombok.AllArgsConstructor;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

@Service
@AllArgsConstructor
public class EmailStatusService {

    private final EntityManager em;

    public List<RecipientStatus> getLatestStatuses(String meetingId, String statusFilter) {
        StringBuilder queryStr = new StringBuilder("""
                    SELECT e.recipientEmail AS email, e.status AS status, e.eventAt AS eventAt
                    FROM EmailDeliveryStatusEvent e
                    WHERE e.meetingId = :meetingId
                      AND e.eventAt = (
                        SELECT MAX(sub.eventAt)
                        FROM EmailDeliveryStatusEvent sub
                        WHERE sub.meetingId = :meetingId
                          AND sub.recipientEmail = e.recipientEmail
                      )
                """);

        if (statusFilter != null) {
            queryStr.append(" AND e.status = :status");
        }

        var query = em.createQuery(queryStr.toString(), Tuple.class);
        query.setParameter("meetingId", UUID.fromString(meetingId));
        if (statusFilter != null) {
            query.setParameter("status", statusFilter);
        }

        List<Tuple> results = query.getResultList();

        return results.stream()
                .map(t -> new RecipientStatus(
                        t.get("email", String.class),
                        t.get("status", String.class),
                        t.get("eventAt", Instant.class)
                ))
                .toList();
    }

}
