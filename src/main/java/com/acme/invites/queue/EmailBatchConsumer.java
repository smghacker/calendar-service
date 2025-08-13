package com.acme.invites.queue;

import com.acme.invites.mail.EmailMessageBatch;
import com.acme.invites.mail.SendGridEmailGateway;
import lombok.AllArgsConstructor;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.stereotype.Component;

@Component
@AllArgsConstructor
public class EmailBatchConsumer {

    private final SendGridEmailGateway gateway;

    @RabbitListener(queues = "email.queue")
    public void handleEmailBatch(EmailMessageBatch batch) {
        gateway.send(batch);
    }
}
