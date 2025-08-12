package com.acme.invites.config;

import com.acme.invites.mail.EmailGateway;
import com.acme.invites.mail.SendGridEmailGateway;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.JavaMailSenderImpl;
import org.springframework.web.reactive.function.client.WebClient;

import java.util.Properties;

/**
 * Configuration for selecting the appropriate {@link EmailGateway}
 * implementation based on application properties. By default the
 * service uses SMTP for outbound email, but API‑based transports can be
 * plugged in later.
 */
@Configuration
public class MailConfig {

  @Bean
  public EmailGateway emailGateway(
          @Value("${mail.provider:smtp}") String provider,
          @Value("${sendgrid.apiKey:}") String sendgridApiKey
  ) {
    return switch (provider) {
      case "sendgrid-api" -> new SendGridEmailGateway(sendgridApiKey);
      default -> throw new IllegalArgumentException("Unsupported mail.provider: " + provider);
    };
  }

}