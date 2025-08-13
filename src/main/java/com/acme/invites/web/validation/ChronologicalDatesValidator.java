package com.acme.invites.web.validation;

import com.acme.invites.web.dto.CreateMeetingRequest;
import jakarta.validation.ConstraintValidator;
import jakarta.validation.ConstraintValidatorContext;

public class ChronologicalDatesValidator implements ConstraintValidator<ChronologicalDates, CreateMeetingRequest> {

    @Override
    public boolean isValid(CreateMeetingRequest req, ConstraintValidatorContext ctx) {
        if (req.startsAt() == null || req.endsAt() == null) return true;
        return req.endsAt().isAfter(req.startsAt());
    }
}
