package com.acme.invites.queue;

import com.acme.invites.service.SendGridEventService;
import com.acme.invites.web.dto.SendGridEvent;
import com.rabbitmq.client.Channel;
import lombok.AllArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.amqp.core.Message;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;

import java.util.List;

@Component
@Profile("worker")
@AllArgsConstructor
@Slf4j
public class SendGridEventListener {

    private final SendGridEventService eventService;

    @RabbitListener(queues = "sendgrid.queue", containerFactory = "highThroughputFactory")
    public void handle(List<SendGridEvent> events, Channel channel, Message message) {
        long tag = message.getMessageProperties().getDeliveryTag();
        try {
            log.info("Processing {} SendGrid events from queue", events.size());
            eventService.process(events);
            channel.basicAck(tag, false);
        } catch (Exception e) {
            log.error("Failed to process SendGrid events. Nacking to DLQ", e);
            try {
                channel.basicNack(tag, false, false); // don't requeue → route to DLQ
            } catch (Exception nackEx) {
                log.error("NACK failed", nackEx);
            }
        }
    }
}
