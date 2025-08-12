package com.acme.invites.queue;

import org.springframework.amqp.core.*;
import org.springframework.amqp.support.converter.Jackson2JsonMessageConverter;
import org.springframework.amqp.support.converter.MessageConverter;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class RabbitConfig {

    public static final String EXCHANGE = "rsvp.exchange";
    public static final String QUEUE = "rsvp.queue";
    public static final String RETRY_QUEUE = "rsvp.retry.queue";
    public static final String DLQ = "rsvp.dlq.queue";

    @Bean
    public TopicExchange rsvpExchange() {
        return new TopicExchange(EXCHANGE);
    }

    @Bean
    public Queue rsvpQueue() {
        return QueueBuilder.durable(QUEUE)
                .withArgument("x-dead-letter-exchange", EXCHANGE)
                .withArgument("x-dead-letter-routing-key", "rsvp.retry")
                .build();
    }

    @Bean
    public Queue rsvpRetryQueue() {
        return QueueBuilder.durable(RETRY_QUEUE)
                .withArgument("x-dead-letter-exchange", EXCHANGE)
                .withArgument("x-dead-letter-routing-key", "rsvp.main")
                .withArgument("x-message-ttl", 15000) // 15 seconds retry delay
                .build();
    }

    @Bean
    public Queue rsvpDlq() {
        return QueueBuilder.durable(DLQ).build();
    }

    @Bean
    public Binding bindingMain() {
        return BindingBuilder
                .bind(rsvpQueue())
                .to(rsvpExchange())
                .with("rsvp.main");
    }

    @Bean
    public Binding bindingRetry() {
        return BindingBuilder
                .bind(rsvpRetryQueue())
                .to(rsvpExchange())
                .with("rsvp.retry");
    }

    @Bean
    public Binding bindingDlq() {
        return BindingBuilder
                .bind(rsvpDlq())
                .to(rsvpExchange())
                .with("rsvp.dlq");
    }

    @Bean
    public MessageConverter jacksonMessageConverter() {
        return new Jackson2JsonMessageConverter();
    }
}
