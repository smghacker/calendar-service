package com.acme.invites.web.validation;

import jakarta.validation.Constraint;
import jakarta.validation.Payload;

import java.lang.annotation.*;

@Documented
@Constraint(validatedBy = ChronologicalDatesValidator.class)
@Target({ ElementType.TYPE })
@Retention(RetentionPolicy.RUNTIME)
public @interface ChronologicalDates {
    String message() default "endsAt must be after startsAt";
    Class<?>[] groups() default {};
    Class<? extends Payload>[] payload() default {};
}
