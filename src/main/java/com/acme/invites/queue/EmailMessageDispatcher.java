package com.acme.invites.queue;

import com.acme.invites.mail.EmailMessageBatch;
import org.springframework.amqp.core.AmqpTemplate;
import org.springframework.stereotype.Component;

/**
 * Dispatches batched email send requests to RabbitMQ.
 */
@Component
public class EmailMessageDispatcher {

    private static final String EXCHANGE = "email.exchange";
    private static final String ROUTING_KEY = "email.main";

    private final AmqpTemplate amqpTemplate;

    public EmailMessageDispatcher(AmqpTemplate amqpTemplate) {
        this.amqpTemplate = amqpTemplate;
    }

    public void sendBatch(EmailMessageBatch batch) {
        amqpTemplate.convertAndSend(EXCHANGE, ROUTING_KEY, batch);
    }
}
