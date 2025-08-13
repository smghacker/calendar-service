package com.acme.invites.queue;

import static org.mockito.Mockito.*;

import com.acme.invites.mail.EmailMessageBatch;
import com.acme.invites.mail.SendGridEmailGateway;
import com.rabbitmq.client.Channel;
import org.junit.jupiter.api.Test;
import org.springframework.amqp.core.Message;
import org.springframework.amqp.core.MessageProperties;

import java.util.List;
import java.util.UUID;

class EmailBatchConsumerTest {

    @Test
    void listenerDelegatesToGateway_andAcksOnSuccess() throws Exception {
        SendGridEmailGateway gateway = mock(SendGridEmailGateway.class);
        EmailBatchConsumer consumer = new EmailBatchConsumer(gateway);

        EmailMessageBatch batch = new EmailMessageBatch(
                "from@example.com", "subject", "body",
                List.of("x@y.z"), new byte[0], "invite.ics", UUID.randomUUID());

        Channel channel = mock(Channel.class);
        MessageProperties props = new MessageProperties();
        props.setDeliveryTag(1L);
        Message message = new Message(new byte[0], props);

        consumer.handleEmailBatch(batch, channel, message);

        verify(gateway).send(batch);
        verify(channel).basicAck(1L, false);
        verifyNoMoreInteractions(gateway, channel);
    }

    @Test
    void listenerNacksAndSendsToDlqOnFailure() throws Exception {
        SendGridEmailGateway gateway = mock(SendGridEmailGateway.class);
        EmailBatchConsumer consumer = new EmailBatchConsumer(gateway);

        EmailMessageBatch batch = new EmailMessageBatch(
                "from@example.com", "subject", "body",
                List.of("x@y.z"), new byte[0], "invite.ics", UUID.randomUUID());

        Channel channel = mock(Channel.class);
        MessageProperties props = new MessageProperties();
        props.setDeliveryTag(2L);
        Message message = new Message(new byte[0], props);

        doThrow(new RuntimeException("SendGrid failed")).when(gateway).send(batch);

        consumer.handleEmailBatch(batch, channel, message);

        verify(gateway).send(batch);
        verify(channel).basicNack(2L, false, false);
    }
}
