package com.acme.invites.web;

import com.acme.invites.web.dto.SendGridEvent;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.amqp.core.AmqpTemplate;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(SendGridWebhookController.class)
class SendGridWebhookControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @MockBean
    private AmqpTemplate rabbitTemplate;

    @Test
    void handleSendGridEvents_sendsToQueue() throws Exception {
        // Given
        List<SendGridEvent> events = List.of(
                new SendGridEvent("alice@example.com", "delivered", "sg1", Instant.now().getEpochSecond(), UUID.randomUUID().toString()),
                new SendGridEvent("bob@example.com", "opened", "sg2", Instant.now().getEpochSecond(), UUID.randomUUID().toString())
        );

        // When
        mockMvc.perform(
                        post("/sendgrid/events")
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(objectMapper.writeValueAsString(events)))
                .andExpect(status().isOk());

        // Then
        verify(rabbitTemplate, times(1))
                .convertAndSend("sendgrid.exchange", "sendgrid.main", events);
    }
}
