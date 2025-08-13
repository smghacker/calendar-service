package com.acme.invites.web.dto;

import com.acme.invites.web.validation.ChronologicalDates;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.Future;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import java.time.ZonedDateTime;
import java.util.List;

/**
 * Request payload for creating a new meeting. This record captures the
 * necessary fields to instantiate a Meeting entity and its participants.
 */
@ChronologicalDates
public record CreateMeetingRequest(
        @NotBlank String subject,
        String description,

        @NotNull @Future ZonedDateTime startsAt,
        @NotNull @Future ZonedDateTime endsAt,

        @Email @NotBlank String organizerEmail,
        @NotEmpty List<@Email String> participants
) {}
