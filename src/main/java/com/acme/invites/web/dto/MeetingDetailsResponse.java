package com.acme.invites.web.dto;

import com.acme.invites.domain.RSVPStatus;
import java.time.ZonedDateTime;
import java.util.List;

public record MeetingDetailsResponse(
        String uid,
        String subject,
        String description,
        ZonedDateTime startsAt,
        ZonedDateTime endsAt,
        String organizerEmail,
        List<ParticipantDto> participants
) {
    public record ParticipantDto(String email, RSVPStatus status) {}
}
