package com.acme.invites.queue;

import static org.mockito.Mockito.*;

import com.acme.invites.mail.EmailMessageBatch;
import com.acme.invites.mail.SendGridEmailGateway;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class EmailBatchConsumerTest {

    @Test
    void listenerDelegatesToGateway() {
        SendGridEmailGateway gateway = mock(SendGridEmailGateway.class);
        EmailBatchConsumer consumer = new EmailBatchConsumer(gateway);

        EmailMessageBatch batch =
                new EmailMessageBatch(
                        "from@example.com", "s", "b", List.of("x@y.z"), new byte[0], "invite.ics", UUID.randomUUID());

        consumer.handleEmailBatch(batch);
        verify(gateway).send(batch);
        verifyNoMoreInteractions(gateway);
    }
}
