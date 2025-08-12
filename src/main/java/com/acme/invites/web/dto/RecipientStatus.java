package com.acme.invites.web.dto;

import java.time.Instant;

public record RecipientStatus(
        String recipientEmail,
        String status,
        Instant eventAt
) {}
