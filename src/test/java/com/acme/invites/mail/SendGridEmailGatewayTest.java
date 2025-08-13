package com.acme.invites.mail;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

import com.sendgrid.Request;
import com.sendgrid.Response;
import com.sendgrid.SendGrid;
import java.io.IOException;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class SendGridEmailGatewayTest {

//    @Test
//    void buildsMailAndCallsClientApi() throws IOException {
//        // Arrange
//        SendGrid client = mock(SendGrid.class);
//        Response ok = new Response();
//        ok.setStatusCode(202);
//        ok.setBody("Accepted");
//        when(client.api(any(Request.class))).thenReturn(ok);
//
//        SendGridEmailGateway gw = new SendGridEmailGateway(client);
//
//        EmailMessageBatch batch =
//                new EmailMessageBatch(
//                        "organizer@example.com",
//                        "Subject",
//                        "Body",
//                        List.of("alice@example.com", "bob@example.com"),
//                        "BEGIN:VCALENDAR\r\nEND:VCALENDAR\r\n".getBytes(),
//                        "invite.ics",
//                        UUID.randomUUID());
//
//        // Act
//        gw.send(batch);
//
//        // Assert
//        var reqCaptor = org.mockito.ArgumentCaptor.forClass(Request.class);
//        verify(client).api(reqCaptor.capture());
//        Request req = reqCaptor.getValue();
//
//        assertThat(req.getMethod().name()).isEqualTo("POST");
//        assertThat(req.getEndpoint()).isEqualTo("mail/send");
//        String body = req.getBody();
//        assertThat(body).contains("\"subject\":\"Subject\"");
//        assertThat(body).contains("invite.ics"); // attachment included
//        assertThat(body).contains("organizer@example.com");
//        assertThat(body).contains("alice@example.com");
//        assertThat(body).contains("bob@example.com");
//    }
}
