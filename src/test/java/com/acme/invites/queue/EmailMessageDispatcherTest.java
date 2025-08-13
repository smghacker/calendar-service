package com.acme.invites.queue;

import static org.mockito.Mockito.*;

import com.acme.invites.mail.EmailMessageBatch;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.amqp.core.AmqpTemplate;

class EmailMessageDispatcherTest {

    @Test
    void sendsToExpectedExchangeAndRoutingKey() {
        AmqpTemplate amqp = mock(AmqpTemplate.class);
        EmailMessageDispatcher d = new EmailMessageDispatcher(amqp);

        EmailMessageBatch batch =
                new EmailMessageBatch(
                        "from@example.com",
                        "subject",
                        "body",
                        List.of("to@example.com"),
                        new byte[] {1, 2, 3},
                        "invite.ics",
                        UUID.randomUUID());

        d.sendBatch(batch);

        verify(amqp).convertAndSend("email.exchange", "email.main", batch);
        verifyNoMoreInteractions(amqp);
    }
}
