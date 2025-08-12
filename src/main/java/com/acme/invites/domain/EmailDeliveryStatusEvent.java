package com.acme.invites.domain;
import jakarta.persistence.*;
import lombok.*;

import java.time.Instant;

@Entity
@Table(name = "email_delivery_status_events")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class EmailDeliveryStatusEvent {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private String meetingId;

    @Column(nullable = false)
    private String recipientEmail;

    private String sgMessageId;

    @Column(nullable = false)
    private String status;

    @Column(nullable = false)
    private Instant eventAt;
}

