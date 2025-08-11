package com.acme.invites.queue;

import org.springframework.amqp.core.Queue;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class RabbitConfig {

    @Bean
    public Queue rsvpQueue() {
        return new Queue("rsvp.queue", true); // durable
    }
}

