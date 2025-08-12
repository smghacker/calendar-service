package com.acme.invites.config;

import com.acme.invites.mail.EmailGateway;
import com.acme.invites.mail.SendGridEmailGateway;
import com.acme.invites.mail.SmtpEmailGateway;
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
  public JavaMailSender javaMailSender() {
    JavaMailSenderImpl sender = new JavaMailSenderImpl();
    sender.setHost("smtp.gmail.com");
    sender.setPort(587);
    sender.setUsername("valeri.colov@gmail.com");
    sender.setPassword("vlgw bpog ueml qlao"); // ✅ 16-char Gmail app password

    Properties props = sender.getJavaMailProperties();
    props.put("mail.transport.protocol", "smtp");
    props.put("mail.smtp.auth", "true");
    props.put("mail.smtp.starttls.enable", "true");
    props.put("mail.smtp.starttls.required", "true");
    props.put("mail.debug", "true");

    return sender;
  }

  @Bean
  public EmailGateway emailGateway(
          @Value("${mail.provider:smtp}") String provider,
          JavaMailSender javaMailSender,
          WebClient.Builder webClientBuilder,
          @Value("${sendgrid.apiKey:}") String sendgridApiKey
  ) {
    return switch (provider) {
      case "smtp" -> new SmtpEmailGateway(javaMailSender);
      case "sendgrid-api" -> new SendGridEmailGateway(sendgridApiKey);
      default -> throw new IllegalArgumentException("Unsupported mail.provider: " + provider);
    };
  }

}