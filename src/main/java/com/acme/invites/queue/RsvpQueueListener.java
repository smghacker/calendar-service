package com.acme.invites.queue;

import com.acme.invites.service.RsvpProcessingService;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.stereotype.Component;

@Component
public class RsvpQueueListener {

    private final RsvpProcessingService processor;

    public RsvpQueueListener(RsvpProcessingService processor) {
        this.processor = processor;
    }

    @RabbitListener(queues = "rsvp.queue")
    public void handle(RsvpMessage msg) {
        processor.processAsync(msg.payload().getBytes());
    }
}
