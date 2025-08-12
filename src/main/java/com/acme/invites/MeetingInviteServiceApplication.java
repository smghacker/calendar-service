package com.acme.invites;

import org.springframework.amqp.rabbit.annotation.EnableRabbit;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

/**
 * Entry point for the Meeting Invite service. This class bootstraps the
 * Spring application context and exposes REST endpoints for creating
 * meetings and processing RSVP responses. No business logic should be
 * placed in this class; instead, it delegates work to domain services.
 */
import org.springframework.scheduling.annotation.EnableAsync;

@SpringBootApplication
@EnableRabbit
public class MeetingInviteServiceApplication {

  static {
    System.setProperty(
            "io.netty.resolver.dns.dnsServerAddressStreamProvider",
            "io.netty.resolver.dns.macos.MacOSDnsServerAddressStreamProvider"
    );
  }

  /**
   * Main method used by both Spring Boot and the Maven build to start the
   * application. The current Spring Boot version supports Java 21 out of
   * the box; ensure your runtime environment uses a compatible JDK.
   *
   * @param args command‑line arguments passed to the application
   */
  public static void main(String[] args) {
    SpringApplication.run(MeetingInviteServiceApplication.class, args);
  }
}