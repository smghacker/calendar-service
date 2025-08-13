package com.acme.invites.web.dto;

import java.time.Instant;

public record RecipientStatus(
        String email,
        String status,
        Instant eventAt
) {}
