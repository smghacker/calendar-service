package com.acme.invites.web.dto;

import com.fasterxml.jackson.annotation.JsonProperty;

import java.util.Map;

public record SendGridEvent(
        String email,
        String event,
        @JsonProperty("smtp-id") String smtpId,
        @JsonProperty("sg_message_id") String sgMessageId,
        long timestamp,
        @JsonProperty("meetingId") String meetingId
) {}

