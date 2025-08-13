package com.acme.invites.config;

import com.acme.invites.mail.EmailGateway;
import com.acme.invites.mail.SendGridEmailGateway;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * Configuration for selecting the appropriate {@link EmailGateway}
 * implementation based on application properties. By default, the
 * service uses SMTP for outbound email, but API‑based transports can be
 * plugged in later.
 */
@Configuration
public class MailConfig {

  @Bean
  public EmailGateway emailGateway(
          @Value("${mail.provider:smtp}") String provider,
          @Value("${sendgrid.apiKey:}") String sendgridApiKey,
          @Value("${sendgrid.base-url:https://api.sendgrid.com/v3}") String baseUrl) {
    return switch (provider) {
      case "sendgrid-api" -> new SendGridEmailGateway(sendgridApiKey, baseUrl);
      default -> throw new IllegalArgumentException("Unsupported mail.provider: " + provider);
    };
  }

}