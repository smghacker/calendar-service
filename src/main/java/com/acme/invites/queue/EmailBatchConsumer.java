package com.acme.invites.queue;

import com.acme.invites.mail.EmailMessageBatch;
import com.acme.invites.mail.SendGridEmailGateway;
import lombok.AllArgsConstructor;
import lombok.SneakyThrows;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;

import com.rabbitmq.client.Channel;
import org.springframework.amqp.core.Message;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.stereotype.Component;
import lombok.AllArgsConstructor;
import lombok.extern.slf4j.Slf4j;

@Component
@Profile("worker")
@AllArgsConstructor
@Slf4j
public class EmailBatchConsumer {

    private final SendGridEmailGateway gateway;

    @SneakyThrows
    @RabbitListener(queues = "email.queue", containerFactory = "highThroughputFactory")
    public void handleEmailBatch(EmailMessageBatch batch, Channel channel, Message message) {
        long tag = message.getMessageProperties().getDeliveryTag();
        try {
            gateway.send(batch);
            channel.basicAck(tag, false);
        } catch (Exception e) {
            log.error("Failed to process email batch. Sending to DLQ", e);
            // nack the message without requeue — this sends it to DLQ if configured
            channel.basicNack(tag, false, false);
        }
    }
}

