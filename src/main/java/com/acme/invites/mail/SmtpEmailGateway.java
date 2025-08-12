package com.acme.invites.mail;

import jakarta.mail.Message;
import jakarta.mail.MessagingException;
import jakarta.mail.internet.InternetAddress;
import jakarta.mail.internet.MimeBodyPart;
import jakarta.mail.internet.MimeMessage;
import jakarta.mail.internet.MimeMultipart;
import jakarta.mail.util.ByteArrayDataSource;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.stereotype.Component;

import java.nio.charset.StandardCharsets;
import java.util.Objects;

@Component
public class SmtpEmailGateway implements EmailGateway {

  private final JavaMailSender mailSender;

  public SmtpEmailGateway(JavaMailSender mailSender) {
    this.mailSender = Objects.requireNonNull(mailSender);
  }

  @Override
  public void send(EmailMessage message) {
    try {
      MimeMessage mimeMessage = mailSender.createMimeMessage();
      mimeMessage.setFrom(new InternetAddress(message.from()));
      mimeMessage.setRecipients(Message.RecipientType.TO, message.to().stream()
              .map(email -> {
                try {
                  return new InternetAddress(email);
                } catch (Exception e) {
                  throw new RuntimeException(e);
                }
              }).toArray(InternetAddress[]::new));
      mimeMessage.setSubject(message.subject());

      // 1. Text body
      MimeBodyPart textPart = new MimeBodyPart();
      textPart.setText(message.textBody(), StandardCharsets.UTF_8.name());

      // 2. ICS body — sent as text/calendar MIME part
      MimeBodyPart calendarPart = new MimeBodyPart();
      calendarPart.setHeader("Content-Class", "urn:content-classes:calendarmessage");

      var calendarDataSource = new ByteArrayDataSource(
              message.icsBytes(), "text/calendar; charset=UTF-8; method=REQUEST");

      calendarPart.setDataHandler(new jakarta.activation.DataHandler(calendarDataSource));
      calendarPart.setFileName(message.icsFilename());

      // 3. Combine into multipart/alternative
      MimeMultipart multipart = new MimeMultipart("alternative");
      multipart.addBodyPart(textPart);
      multipart.addBodyPart(calendarPart);

      mimeMessage.setContent(multipart);

      mailSender.send(mimeMessage);
    } catch (MessagingException e) {
      throw new IllegalStateException("Failed to send meeting invite", e);
    }
  }
}
