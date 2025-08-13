package com.acme.invites.mail;

import com.sendgrid.Method;
import com.sendgrid.Request;
import com.sendgrid.Response;
import com.sendgrid.SendGrid;
import com.sendgrid.helpers.mail.Mail;
import com.sendgrid.helpers.mail.objects.Attachments;
import com.sendgrid.helpers.mail.objects.Content;
import com.sendgrid.helpers.mail.objects.Email;
import com.sendgrid.helpers.mail.objects.Personalization;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.util.Base64;

/**
 * Email gateway backed by SendGrid REST API.
 */
@Component
public class SendGridEmailGateway implements EmailGateway {

    private static final Logger log = LoggerFactory.getLogger(SendGridEmailGateway.class);

    private final SendGrid sendGridClient;

    @Autowired
    public SendGridEmailGateway(
            @Value("${sendgrid.apiKey:dummy-test-key}") String apiKey,
            @Value("${sendgrid.base-url:https://api.sendgrid.com/v3}") String baseUrl) {

        SendGrid client = new SendGrid(apiKey);
        // Remove protocol and trailing slash
        if (baseUrl.endsWith("/")) {
            baseUrl = baseUrl.substring(0, baseUrl.length() - 1);
        }
        baseUrl = baseUrl.replace("https://", "").replace("http://", "");

        // If baseUrl contains /v3, strip it — SendGrid client will append it automatically
        if (baseUrl.contains("/v3")) {
            baseUrl = baseUrl.substring(0, baseUrl.indexOf("/v3"));
        }
        client.setHost(baseUrl);
        this.sendGridClient = client;
    }

    protected SendGridEmailGateway(SendGrid client) {
        this.sendGridClient = client;
    }

    @Override
    public void send(EmailMessageBatch batch) {
        Email from = new Email(batch.from());
        Content content = new Content("text/plain", batch.textBody());

        Mail mail = new Mail();
        mail.setFrom(from);
        mail.setSubject(batch.subject());
        mail.addContent(content);

        for (String toAddr : batch.to()) {
            Personalization p = new Personalization();
            p.addTo(new Email(toAddr));

            if (batch.meetingId() != null) {
                p.addCustomArg("meetingId", batch.meetingId().toString());
            }

            mail.addPersonalization(p);
        }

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
