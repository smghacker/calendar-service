package com.acme.invites.web.dto;

import com.fasterxml.jackson.annotation.JsonProperty;

public record SendGridEvent(
        String email,
        String event,
        @JsonProperty("sg_message_id") String sgMessageId,
        long timestamp,
        @JsonProperty("meetingId") String meetingId
) {}

