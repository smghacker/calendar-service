package com.acme.invites.web;

import com.acme.invites.queue.RsvpMessage;
import org.junit.jupiter.api.Test;
import org.springframework.amqp.core.AmqpTemplate;
import org.springframework.http.ResponseEntity;

import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

class RsvpWebhookControllerTest {

    @Test
    void postsValidMimeWithIcs_enqueuesAndReturns202() {
        AmqpTemplate amqp = mock(AmqpTemplate.class);
        RsvpWebhookController ctl = new RsvpWebhookController(amqp);

        String mime =
                "MIME-Version: 1.0\r\n"
                        + "Content-Type: multipart/mixed; boundary=\"b\"\r\n"
                        + "\r\n"
                        + "--b\r\n"
                        + "Content-Type: text/plain\r\n\r\nhi\r\n"
                        + "--b\r\n"
                        + "Content-Type: text/calendar; method=REPLY\r\n\r\nBEGIN:VCALENDAR\r\nEND:VCALENDAR\r\n"
                        + "--b--\r\n";

        ResponseEntity<Void> resp = ctl.webhook(mime);

        verify(amqp).convertAndSend(eq("rsvp.queue"), any(RsvpMessage.class));
        assert resp.getStatusCode().value() == 202;
    }

    @Test
    void badPayload_returns400() {
        AmqpTemplate amqp = mock(AmqpTemplate.class);
        RsvpWebhookController ctl = new RsvpWebhookController(amqp);

        ResponseEntity<Void> resp = ctl.webhook("no calendar here");
        assert resp.getStatusCode().is4xxClientError();
        verifyNoInteractions(amqp);
    }
}
