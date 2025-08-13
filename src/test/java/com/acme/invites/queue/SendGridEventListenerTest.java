package com.acme.invites.queue;

import com.acme.invites.service.SendGridEventService;
import com.acme.invites.web.dto.SendGridEvent;
import com.rabbitmq.client.Channel;
import org.junit.jupiter.api.Test;
import org.springframework.amqp.core.Message;
import org.springframework.amqp.core.MessageProperties;

import java.util.List;

import static org.mockito.Mockito.*;

class SendGridEventListenerTest {

    @Test
    void successfulProcessing_acknowledgesMessage() throws Exception {
        SendGridEventService service = mock(SendGridEventService.class);
        Channel channel = mock(Channel.class);

        MessageProperties props = new MessageProperties();
        props.setDeliveryTag(100L);
        Message message = new Message(new byte[0], props);

        List<SendGridEvent> events = List.of(
                new SendGridEvent("a@x.com", "delivered", "sg123", 1723549200L, "d8099b79-1111-43a9-846d-d5f0ae4855ae")
        );

        SendGridEventListener listener = new SendGridEventListener(service);
        listener.handle(events, channel, message);

        verify(service).process(events);
        verify(channel).basicAck(100L, false);
    }

    @Test
    void failedProcessing_sendsToDlq() throws Exception {
        SendGridEventService service = mock(SendGridEventService.class);
        Channel channel = mock(Channel.class);

        MessageProperties props = new MessageProperties();
        props.setDeliveryTag(101L);
        Message message = new Message(new byte[0], props);

        List<SendGridEvent> events = List.of(
                new SendGridEvent("a@x.com", "bounced", "sg999", 1723549211L, "d8099b79-1111-43a9-846d-d5f0ae4855ae")
        );

        doThrow(new RuntimeException("DB error")).when(service).process(events);

        SendGridEventListener listener = new SendGridEventListener(service);
        listener.handle(events, channel, message);

        verify(service).process(events);
        verify(channel).basicNack(101L, false, false);
    }

    @Test
    void failedProcessing_andNackAlsoFails_logsFallback() throws Exception {
        SendGridEventService service = mock(SendGridEventService.class);
        Channel channel = mock(Channel.class);

        MessageProperties props = new MessageProperties();
        props.setDeliveryTag(102L);
        Message message = new Message(new byte[0], props);

        List<SendGridEvent> events = List.of(
                new SendGridEvent("a@x.com", "bounced", "sg999", 1723549211L, "d8099b79-1111-43a9-846d-d5f0ae4855ae")
        );

        doThrow(new RuntimeException("Boom")).when(service).process(events);
        doThrow(new RuntimeException("NACK also failed")).when(channel).basicNack(102L, false, false);

        SendGridEventListener listener = new SendGridEventListener(service);
        listener.handle(events, channel, message);

        verify(service).process(events);
        verify(channel).basicNack(102L, false, false); // logged but cannot be recovered
    }
}
