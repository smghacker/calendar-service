package com.acme.invites.queue;

import com.acme.invites.service.RsvpProcessingService;
import com.rabbitmq.client.Channel;
import org.junit.jupiter.api.Test;

import static org.mockito.Mockito.*;

class RsvpQueueListenerTest {

    @Test
    void handle_successfulProcessing_acksMessage() throws Exception {
        RsvpProcessingService processor = mock(RsvpProcessingService.class);
        Channel channel = mock(Channel.class);
        RsvpQueueListener listener = new RsvpQueueListener(processor);

        String ics = "BEGIN:VCALENDAR\\nMETHOD:REPLY\\n...";
        RsvpMessage msg = new RsvpMessage(ics);

        long tag = 10L;

        listener.handle(msg, channel, tag);

        verify(processor).processAsync(ics.getBytes());
        verify(channel).basicAck(tag, false);
    }

    @Test
    void handle_processingFails_nacksMessage() throws Exception {
        RsvpProcessingService processor = mock(RsvpProcessingService.class);
        Channel channel = mock(Channel.class);
        RsvpQueueListener listener = new RsvpQueueListener(processor);

        String ics = "BEGIN:VCALENDAR\\nMETHOD:REPLY\\n...";
        RsvpMessage msg = new RsvpMessage(ics);

        long tag = 11L;

        doThrow(new RuntimeException("fail")).when(processor).processAsync(any());

        listener.handle(msg, channel, tag);

        verify(processor).processAsync(ics.getBytes());
        verify(channel).basicNack(tag, false, false);
    }

    @Test
    void handle_nackAlsoFails_logsIt() throws Exception {
        RsvpProcessingService processor = mock(RsvpProcessingService.class);
        Channel channel = mock(Channel.class);
        RsvpQueueListener listener = new RsvpQueueListener(processor);

        String ics = "BEGIN:VCALENDAR\\nMETHOD:REPLY\\n...";
        RsvpMessage msg = new RsvpMessage(ics);

        long tag = 12L;

        doThrow(new RuntimeException("main fail")).when(processor).processAsync(any());
        doThrow(new RuntimeException("nack fail")).when(channel).basicNack(tag, false, false);

        listener.handle(msg, channel, tag);

        verify(processor).processAsync(ics.getBytes());
        verify(channel).basicNack(tag, false, false);
    }
}
