package com.acme.invites.mail;

/**
 * Abstraction for sending email messages. Implementations may use
 * SMTP (via JavaMailSender), external APIs (such as SendGrid or
 * Mailgun), or other transport mechanisms. The service layer relies on
 * this interface to remain agnostic of the underlying delivery channel.
 */
public interface EmailGateway {
  /**
   * Sends the given email message. Implementations are responsible for
   * handling checked exceptions internally and should surface runtime
   * exceptions for unexpected failures.
   *
   * @param message the email message to send
   */
  void send(EmailMessageBatch message);
}