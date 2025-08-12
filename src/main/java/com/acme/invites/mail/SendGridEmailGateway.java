package com.acme.invites.mail;

import com.sendgrid.*;
import java.io.IOException;
import java.util.Base64;
import java.util.List;

import com.sendgrid.helpers.mail.Mail;
import com.sendgrid.helpers.mail.objects.Attachments;
import com.sendgrid.helpers.mail.objects.Content;
import com.sendgrid.helpers.mail.objects.Email;
import com.sendgrid.helpers.mail.objects.Personalization;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

/**
 * Email gateway backed by SendGrid REST API.
 */
@Component
public class SendGridEmailGateway implements EmailGateway {

    private static final Logger log = LoggerFactory.getLogger(SendGridEmailGateway.class);

    private final SendGrid sendGridClient;

    public SendGridEmailGateway(String apiKey) {
        this.sendGridClient = new SendGrid(apiKey);
    }

    @Override
    public void send(EmailMessage message) {
        Email from = new Email(message.from());
        String subject = message.subject();

        // Send individually to each recipient (to support RSVP buttons in Gmail)
        for (String toAddr : message.to()) {
            Email to = new Email(toAddr);
            Content content = new Content("text/plain", message.textBody());

            Mail mail = new Mail(from, subject, to, content);

            // Add .ics attachment if present
            if (message.icsBytes() != null) {
                Attachments attachment = new Attachments();
                attachment.setFilename(message.icsFilename());
                attachment.setType("text/calendar");
                attachment.setDisposition("attachment");
                attachment.setContent(Base64.getEncoder().encodeToString(message.icsBytes()));
                mail.addAttachments(attachment);
            }

            Request request = new Request();
            try {
                request.setMethod(Method.POST);
                request.setEndpoint("mail/send");
                request.setBody(mail.build());
                Response response = sendGridClient.api(request);
                log.info("SendGrid email to {}: status={}, body={}", toAddr, response.getStatusCode(), response.getBody());
            } catch (IOException ex) {
                log.error("Failed to send email to " + toAddr, ex);
                throw new IllegalStateException("Failed to send email", ex);
            }
        }
    }

    public void sendBatch(EmailMessageBatch batch) {
        Email from = new Email(batch.from());
        Content content = new Content("text/plain", batch.textBody());

        Mail mail = new Mail();
        mail.setFrom(from);
        mail.setSubject(batch.subject());
        mail.addContent(content);

        Personalization personalization = new Personalization();
        for (String toAddr : batch.to()) {
            personalization.addTo(new Email(toAddr));
        }
        mail.addPersonalization(personalization);

        if (batch.icsBytes() != null) {
            Attachments attachment = new Attachments();
            attachment.setFilename(batch.icsFilename());
            attachment.setType("text/calendar");
            attachment.setDisposition("attachment");
            attachment.setContent(Base64.getEncoder().encodeToString(batch.icsBytes()));
            mail.addAttachments(attachment);
        }

        Request request = new Request();
        try {
            request.setMethod(Method.POST);
            request.setEndpoint("mail/send");
            request.setBody(mail.build());
            Response response = sendGridClient.api(request);
            log.info("SendGrid batch send to {} recipients: status={}, body={}",
                    batch.to().size(), response.getStatusCode(), response.getBody());
        } catch (IOException ex) {
            log.error("Failed to send email batch", ex);
            throw new IllegalStateException("Failed to send batch", ex);
        }
    }


}
