package com.acme.invites.config;

import com.acme.invites.mail.EmailGateway;
import com.acme.invites.mail.SmtpEmailGateway;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.JavaMailSenderImpl;
import org.springframework.web.reactive.function.client.WebClient;

/**
 * Configuration for selecting the appropriate {@link EmailGateway}
 * implementation based on application properties. By default the
 * service uses SMTP for outbound email, but API‑based transports can be
 * plugged in later.
 */
@Configuration
public class MailConfig {

  /**
   * Factory method that chooses between SMTP and API email providers.
   * Currently only SMTP is implemented; API providers can be added later.
   *
   * @param provider configured mail provider key (smtp or sendgrid-api)
   * @param javaMailSender Spring's JavaMailSender
   * @param webClientBuilder builder for WebClient, unused for SMTP
   * @param sendgridApiKey API key for SendGrid when using REST
   * @return configured email gateway
   */
  @Bean
  public EmailGateway emailGateway(
      @Value("${mail.provider:smtp}") String provider,
      JavaMailSender javaMailSender,
      WebClient.Builder webClientBuilder,
      @Value("${sendgrid.apiKey:}") String sendgridApiKey) {
    return switch (provider) {
      case "smtp" -> new SmtpEmailGateway(javaMailSender);
      case "sendgrid-api" -> {
        // Placeholder for future SendGrid API integration
        throw new IllegalArgumentException("SendGrid API provider not yet implemented");
      }
      default -> throw new IllegalArgumentException("Unsupported mail.provider: " + provider);
    };
  }

  /**
   * Configure the JavaMailSender bean. Spring Boot automatically
   * auto-configures JavaMailSender based on spring.mail.* properties when this
   * bean is present; the default implementation uses JavaMailSenderImpl.
   *
   * @return a new JavaMailSender instance
   */
  @Bean
  @ConfigurationProperties(prefix = "spring.mail")
  public JavaMailSenderImpl javaMailSender() {
    return new JavaMailSenderImpl();
  }

}