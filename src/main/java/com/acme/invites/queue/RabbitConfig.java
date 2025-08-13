package com.acme.invites.queue;

import org.springframework.amqp.core.*;
import org.springframework.amqp.rabbit.config.SimpleRabbitListenerContainerFactory;
import org.springframework.amqp.rabbit.connection.ConnectionFactory;
import org.springframework.amqp.support.converter.Jackson2JsonMessageConverter;
import org.springframework.amqp.support.converter.MessageConverter;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Profile;

import java.util.Map;
import java.util.concurrent.Executors;

@Configuration
public class RabbitConfig {

    private static final int DEFAULT_RETRY_DELAY_MS = 15000;

    private record QueueNames(String base, String exchange, String main, String retry, String dlq,
                              String routingMain, String routingRetry, String routingDlq) {

        static QueueNames of(String base) {
            return new QueueNames(
                    base,
                    base + ".exchange",
                    base + ".queue",
                    base + ".retry.queue",
                    base + ".dlq.queue",
                    base + ".main",
                    base + ".retry",
                    base + ".dlq"
            );
        }
    }

    // === RSVP ===
    private final QueueNames rsvp = QueueNames.of("rsvp");

    @Bean public TopicExchange rsvpExchange() { return new TopicExchange(rsvp.exchange()); }

    @Bean public Queue rsvpQueue() {
        return durableWithDlq(rsvp.main(), rsvp.exchange(), rsvp.routingRetry());
    }

    @Bean public Queue rsvpRetryQueue() {
        return retryQueue(rsvp.retry(), rsvp.exchange(), rsvp.routingMain(), DEFAULT_RETRY_DELAY_MS);
    }

    @Bean public Queue rsvpDlqQueue() {
        return QueueBuilder.durable(rsvp.dlq()).build();
    }

    @Bean public Binding rsvpMainBinding() {
        return bind(rsvpQueue(), rsvpExchange(), rsvp.routingMain());
    }

    @Bean public Binding rsvpRetryBinding() {
        return bind(rsvpRetryQueue(), rsvpExchange(), rsvp.routingRetry());
    }

    @Bean public Binding rsvpDlqBinding() {
        return bind(rsvpDlqQueue(), rsvpExchange(), rsvp.routingDlq());
    }

    // === EMAIL ===
    private final QueueNames email = QueueNames.of("email");

    @Bean public TopicExchange emailExchange() { return new TopicExchange(email.exchange()); }

    @Bean public Queue emailQueue() {
        return durableWithDlq(email.main(), email.exchange(), email.routingRetry());
    }

    @Bean public Queue emailRetryQueue() {
        return retryQueue(email.retry(), email.exchange(), email.routingMain(), DEFAULT_RETRY_DELAY_MS);
    }

    @Bean public Queue emailDlqQueue() {
        return QueueBuilder.durable(email.dlq()).build();
    }

    @Bean public Binding emailMainBinding() {
        return bind(emailQueue(), emailExchange(), email.routingMain());
    }

    @Bean public Binding emailRetryBinding() {
        return bind(emailRetryQueue(), emailExchange(), email.routingRetry());
    }

    @Bean public Binding emailDlqBinding() {
        return bind(emailDlqQueue(), emailExchange(), email.routingDlq());
    }

    // === EMAIL ===

    private final QueueNames sendgrid = QueueNames.of("sendgrid");

    @Bean public TopicExchange sendgridExchange() { return new TopicExchange(sendgrid.exchange()); }

    @Bean public Queue sendgridQueue() {
        return durableWithDlq(sendgrid.main(), sendgrid.exchange(), sendgrid.routingRetry());
    }

    @Bean public Queue sendgridRetryQueue() {
        return retryQueue(sendgrid.retry(), sendgrid.exchange(), sendgrid.routingMain(), DEFAULT_RETRY_DELAY_MS);
    }

    @Bean public Queue sendgridDlqQueue() {
        return QueueBuilder.durable(sendgrid.dlq()).build();
    }

    @Bean public Binding sendgridMainBinding() {
        return bind(sendgridQueue(), sendgridExchange(), sendgrid.routingMain());
    }

    @Bean public Binding sendgridRetryBinding() {
        return bind(sendgridRetryQueue(), sendgridExchange(), sendgrid.routingRetry());
    }

    @Bean public Binding sendgridDlqBinding() {
        return bind(sendgridDlqQueue(), sendgridExchange(), sendgrid.routingDlq());
    }

    // === Common builder methods ===

    private Queue durableWithDlq(String name, String dlx, String dlrk) {
        return QueueBuilder.durable(name)
                .withArguments(Map.of(
                        "x-dead-letter-exchange", dlx,
                        "x-dead-letter-routing-key", dlrk
                )).build();
    }

    private Queue retryQueue(String name, String dlx, String dlrk, int ttlMs) {
        return QueueBuilder.durable(name)
                .withArguments(Map.of(
                        "x-dead-letter-exchange", dlx,
                        "x-dead-letter-routing-key", dlrk,
                        "x-message-ttl", ttlMs
                )).build();
    }

    private Binding bind(Queue queue, TopicExchange exchange, String routingKey) {
        return BindingBuilder.bind(queue).to(exchange).with(routingKey);
    }

    @Bean
    public MessageConverter jacksonMessageConverter() {
        return new Jackson2JsonMessageConverter();
    }

    @Bean
    public SimpleRabbitListenerContainerFactory highThroughputFactory(
            ConnectionFactory connectionFactory) {
        var factory = new SimpleRabbitListenerContainerFactory();
        factory.setConnectionFactory(connectionFactory);
        factory.setConcurrentConsumers(8);
        factory.setMaxConcurrentConsumers(32);
        factory.setPrefetchCount(50);
        factory.setTaskExecutor(Executors.newVirtualThreadPerTaskExecutor()); // Java 21
        return factory;
    }
}
