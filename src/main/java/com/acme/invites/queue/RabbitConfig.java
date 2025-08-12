package com.acme.invites.queue;

import org.springframework.amqp.core.*;
import org.springframework.amqp.support.converter.Jackson2JsonMessageConverter;
import org.springframework.amqp.support.converter.MessageConverter;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class RabbitConfig {

    record QueueGroup(
            TopicExchange exchange,
            Queue mainQueue,
            Queue retryQueue,
            Queue dlqQueue,
            Binding mainBinding,
            Binding retryBinding,
            Binding dlqBinding
    ) {}

    @Bean
    public QueueGroup rsvpQueueGroup() {
        return queueGroup("rsvp", 15000);
    }

    @Bean
    public QueueGroup emailQueueGroup() {
        return queueGroup("email", 15000);
    }

    private QueueGroup queueGroup(String base, int retryDelayMillis) {
        String exchangeName = base + ".exchange";
        String mainQueueName = base + ".queue";
        String retryQueueName = base + ".retry.queue";
        String dlqQueueName = base + ".dlq.queue";

        String routingMain = base + ".main";
        String routingRetry = base + ".retry";
        String routingDlq = base + ".dlq";

        TopicExchange exchange = new TopicExchange(exchangeName);

        Queue main = QueueBuilder.durable(mainQueueName)
                .withArgument("x-dead-letter-exchange", exchangeName)
                .withArgument("x-dead-letter-routing-key", routingRetry)
                .build();

        Queue retry = QueueBuilder.durable(retryQueueName)
                .withArgument("x-dead-letter-exchange", exchangeName)
                .withArgument("x-dead-letter-routing-key", routingMain)
                .withArgument("x-message-ttl", retryDelayMillis)
                .build();

        Queue dlq = QueueBuilder.durable(dlqQueueName).build();

        return new QueueGroup(
                exchange,
                main,
                retry,
                dlq,
                BindingBuilder.bind(main).to(exchange).with(routingMain),
                BindingBuilder.bind(retry).to(exchange).with(routingRetry),
                BindingBuilder.bind(dlq).to(exchange).with(routingDlq)
        );
    }

    @Bean
    public MessageConverter jacksonMessageConverter() {
        return new Jackson2JsonMessageConverter();
    }
}
