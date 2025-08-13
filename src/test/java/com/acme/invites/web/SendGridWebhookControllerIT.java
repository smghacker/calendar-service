package com.acme.invites.web;

import com.acme.invites.domain.EmailDeliveryStatusEvent;
import com.acme.invites.repository.EmailDeliveryStatusEventRepository;
import com.acme.invites.web.dto.SendGridEvent;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@Testcontainers
class SendGridWebhookControllerIT {

    @Container
    static final PostgreSQLContainer<?> postgres =
            new PostgreSQLContainer<>("postgres:16-alpine")
                    .withDatabaseName("invites")
                    .withUsername("test")
                    .withPassword("test");

    @DynamicPropertySource
    static void overrideProps(DynamicPropertyRegistry registry) {
        registry.add("spring.datasource.url", postgres::getJdbcUrl);
        registry.add("spring.datasource.username", postgres::getUsername);
        registry.add("spring.datasource.password", postgres::getPassword);
        registry.add("spring.datasource.driver-class-name", postgres::getDriverClassName);
        registry.add("spring.jpa.hibernate.ddl-auto", () -> "none"); // use Flyway
    }

    @Autowired private MockMvc mvc;
    @Autowired private ObjectMapper objectMapper;
    @Autowired private EmailDeliveryStatusEventRepository repository;

    @Test
    void postsMultipleEvents_andPersistsThem() throws Exception {
        UUID meetingId1 = UUID.randomUUID();
        UUID meetingId2 = UUID.randomUUID();

        SendGridEvent event1 =
                new SendGridEvent(
                        "alice@example.com",
                        "delivered",
                        "sg1",
                        Instant.now().getEpochSecond(),
                        meetingId1.toString());

        SendGridEvent event2 =
                new SendGridEvent(
                        "bob@example.com",
                        "opened",
                        "sg2",
                        Instant.now().getEpochSecond(),
                        meetingId2.toString());

        List<SendGridEvent> events = List.of(event1, event2);

        mvc.perform(
                        post("/sendgrid/events")
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(objectMapper.writeValueAsString(events)))
                .andExpect(status().isOk());

        List<EmailDeliveryStatusEvent> all = repository.findAll();
        assertThat(all).hasSize(2);

        assertThat(all)
                .anySatisfy(e -> {
                    assertThat(e.getRecipientEmail()).isEqualTo("alice@example.com");
                    assertThat(e.getStatus()).isEqualTo("delivered");
                    assertThat(e.getMeetingId()).isEqualTo(meetingId1);
                })
                .anySatisfy(e -> {
                    assertThat(e.getRecipientEmail()).isEqualTo("bob@example.com");
                    assertThat(e.getStatus()).isEqualTo("opened");
                    assertThat(e.getMeetingId()).isEqualTo(meetingId2);
                });
    }
}
