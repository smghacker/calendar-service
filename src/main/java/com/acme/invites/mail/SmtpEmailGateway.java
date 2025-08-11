package com.acme.invites.mail;

import jakarta.activation.DataSource;
import jakarta.mail.util.ByteArrayDataSource;
import java.util.Objects;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.MimeMessageHelper;

/**
 * Email gateway implementation backed by an underlying SMTP server. This
 * implementation uses Spring's {@link JavaMailSender} to send multipart
 * messages with optional iCalendar attachments.
 */
public class SmtpEmailGateway implements EmailGateway {
  private final JavaMailSender mailSender;

  /**
   * Create a new gateway using the provided mail sender.
   *
   * @param mailSender configured mail sender bean
   */
  public SmtpEmailGateway(JavaMailSender mailSender) {
    this.mailSender = Objects.requireNonNull(mailSender, "mailSender");
  }

  @Override
  public void send(EmailMessage message) {
    var mimeMessage = mailSender.createMimeMessage();
    try {
      var helper = new MimeMessageHelper(mimeMessage, message.icsBytes() != null, "UTF-8");
      helper.setFrom(message.from());
      helper.setTo(message.to().toArray(String[]::new));
      helper.setSubject(message.subject());
      helper.setText(message.textBody(), false);
      if (message.icsBytes() != null) {
        DataSource ds = new ByteArrayDataSource(
            message.icsBytes(),
            "text/calendar; charset=UTF-8; method=REQUEST");
        helper.addAttachment(message.icsFilename(), ds);
      }
      mailSender.send(mimeMessage);
    } catch (Exception e) {
      throw new IllegalStateException("Failed to send email", e);
    }
  }
}