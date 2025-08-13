package com.acme.invites.service;

import com.acme.invites.web.dto.RecipientStatus;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

import javax.sql.DataSource;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.Timestamp;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest
@Testcontainers
class EmailStatusServiceIT {

    @Container
    static PostgreSQLContainer<?> pg = new PostgreSQLContainer<>("postgres:16-alpine");

    @DynamicPropertySource
    static void props(DynamicPropertyRegistry r) {
        r.add("spring.datasource.url", pg::getJdbcUrl);
        r.add("spring.datasource.username", pg::getUsername);
        r.add("spring.datasource.password", pg::getPassword);
        r.add("spring.jpa.hibernate.ddl-auto", () -> "none"); // Flyway drives schema
    }

    @Autowired EmailStatusService service;

    @Autowired DataSource ds;

    @BeforeAll
    static void start() {
        // container started by @Container
    }

    @AfterAll
    static void stop() {
        // container stopped automatically
    }

    @Test
    void returnsLatestPerRecipient_andRespectsOptionalFilter() throws Exception {
        UUID meetingId = UUID.randomUUID();

        try (Connection c = ds.getConnection()) {
            // Insert sample rows into email_delivery_status_events
            String sql =
                    "INSERT INTO email_delivery_status_events(meeting_id, recipient_email, sg_message_id, status, event_at) "
                            + "VALUES (?, ?, ?, ?, ?)";
            try (PreparedStatement ps = c.prepareStatement(sql)) {
                ps.setObject(1, meetingId);
                ps.setString(2, "alice@example.com");
                ps.setString(3, "m1");
                ps.setString(4, "delivered");
                ps.setTimestamp(5, Timestamp.from(Instant.parse("2025-08-10T10:00:00Z")));
                ps.addBatch();

                ps.setObject(1, meetingId);
                ps.setString(2, "alice@example.com");
                ps.setString(3, "m2");
                ps.setString(4, "opened");
                ps.setTimestamp(5, Timestamp.from(Instant.parse("2025-08-10T10:01:00Z")));
                ps.addBatch();

                ps.setObject(1, meetingId);
                ps.setString(2, "bob@example.com");
                ps.setString(3, "m3");
                ps.setString(4, "delivered");
                ps.setTimestamp(5, Timestamp.from(Instant.parse("2025-08-10T10:02:00Z")));
                ps.addBatch();

                ps.executeBatch();
            }
        }

        List<RecipientStatus> latest = service.getLatestStatuses(meetingId.toString(), null);
        assertThat(latest)
                .extracting(RecipientStatus::email, RecipientStatus::status)
                .containsExactlyInAnyOrder(
                        org.assertj.core.groups.Tuple.tuple("alice@example.com", "opened"),
                        org.assertj.core.groups.Tuple.tuple("bob@example.com", "delivered"));

        // Filter: only "delivered"
        List<RecipientStatus> delivered = service.getLatestStatuses(meetingId.toString(), "delivered");
        assertThat(delivered)
                .extracting(RecipientStatus::email, RecipientStatus::status)
                .containsExactly(org.assertj.core.groups.Tuple.tuple("bob@example.com", "delivered"));
    }
}
