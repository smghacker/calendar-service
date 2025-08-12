package com.acme.invites.queue;

import com.acme.invites.mail.EmailMessageBatch;
import com.acme.invites.mail.SendGridEmailGateway;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.stereotype.Component;

@Component
public class EmailBatchConsumer {

    private final SendGridEmailGateway gateway;

    public EmailBatchConsumer(SendGridEmailGateway gateway) {
        this.gateway = gateway;
    }

    @RabbitListener(queues = "email.queue")
    public void handleEmailBatch(EmailMessageBatch batch) {
        gateway.sendBatch(batch);
    }
}
