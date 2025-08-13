package com.acme.invites.ics;

import com.acme.invites.domain.Meeting;
import com.acme.invites.domain.Participant;
import com.acme.invites.domain.RSVPStatus;
import net.fortuna.ical4j.data.CalendarBuilder;
import net.fortuna.ical4j.model.Calendar;
import net.fortuna.ical4j.model.Component;
import net.fortuna.ical4j.model.Property;
import net.fortuna.ical4j.model.component.VEvent;
import net.fortuna.ical4j.model.property.*;
import org.junit.jupiter.api.Test;

import java.io.ByteArrayInputStream;
import java.time.ZonedDateTime;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertEquals;

class IcsBuilderTest {

    @Test
    void buildsValidInvite_withAllRequiredFields() throws Exception {
        UUID uid = UUID.randomUUID();
        ZonedDateTime start = ZonedDateTime.parse("2025-08-14T09:00:00Z");
        ZonedDateTime end = ZonedDateTime.parse("2025-08-14T10:00:00Z");

        Meeting meeting = Meeting.builder()
                .uid(uid)
                .subject("Team Sync")
                .description("Weekly check-in")
                .startsAtUtc(start)
                .endsAtUtc(end)
                .organizerEmail("organizer@example.com")
                .sequence(3)
                .participants(List.of(
                        Participant.builder()
                                .email("alice@example.com")
                                .status(RSVPStatus.PENDING)
                                .build(),
                        Participant.builder()
                                .email("bob@example.com")
                                .status(RSVPStatus.PENDING)
                                .build()
                ))
                .build();

        byte[] ics = IcsBuilder.buildInvite(meeting);
        Calendar calendar = new CalendarBuilder().build(new ByteArrayInputStream(ics));

        assertEquals(Version.VERSION_2_0, calendar.getProperty(Property.VERSION));
        assertEquals(CalScale.GREGORIAN, calendar.getProperty(Property.CALSCALE));
        assertEquals(Method.REQUEST, calendar.getProperty(Property.METHOD));
        assertThat(calendar.getProperty(Property.PRODID).getValue()).contains("acme");

        VEvent event = calendar.getComponent(Component.VEVENT);
        assertThat(event).isNotNull();

        assertThat(event.getUid().getValue()).isEqualTo(uid.toString());
        assertThat(event.getSummary().getValue()).isEqualTo("Team Sync");
        assertThat(event.getDescription().getValue()).isEqualTo("Weekly check-in");
        assertEquals(Status.VEVENT_CONFIRMED, calendar.getComponent(Component.VEVENT).getProperty(Property.STATUS));
        assertEquals(Transp.OPAQUE, calendar.getComponent(Component.VEVENT).getProperty(Property.TRANSP));
        assertThat(event.getSequence().getSequenceNo()).isEqualTo(3);

        DtStart dtStart = event.getStartDate();
        DtEnd dtEnd = event.getEndDate();
        assertThat(dtStart.getDate().toInstant()).isEqualTo(start.toInstant());
        assertThat(dtEnd.getDate().toInstant()).isEqualTo(end.toInstant());

        Organizer organizer = event.getOrganizer();
        assertThat(organizer.getCalAddress().toString()).isEqualTo("mailto:rsvp@invites.taxassistant.pro");

        List<Attendee> attendees = event.getProperties(Property.ATTENDEE);
        assertThat(attendees.size()).isEqualTo(2);

        String firstAddress = attendees.get(0).getCalAddress().toString();
        assertThat(firstAddress).startsWith("mailto:");

        List<String> attendeeEmails = attendees.stream()
                .map(a -> a.getCalAddress().getSchemeSpecificPart())
                .toList();

        assertThat(attendeeEmails)
                .containsExactlyInAnyOrder("alice@example.com", "bob@example.com");
    }

    @Test
    void allowsNullDescription_andDefaultsToEmpty() throws Exception {
        Meeting meeting = Meeting.builder()
                .uid(UUID.randomUUID())
                .subject("No Description")
                .startsAtUtc(ZonedDateTime.parse("2025-08-14T12:00:00Z"))
                .endsAtUtc(ZonedDateTime.parse("2025-08-14T13:00:00Z"))
                .organizerEmail("organizer@example.com")
                .sequence(1)
                .participants(List.of())
                .build();

        byte[] ics = IcsBuilder.buildInvite(meeting);
        Calendar calendar = new CalendarBuilder().build(new ByteArrayInputStream(ics));
        VEvent event = calendar.getComponent(Component.VEVENT);

        assertThat(event.getDescription()).isNull(); // description should be absent in calendar
    }

    @Test
    void generatesUidIfMissing() throws Exception {
        Meeting meeting = Meeting.builder()
                .uid(null) // No UID
                .subject("Auto UID")
                .startsAtUtc(ZonedDateTime.parse("2025-08-14T12:00:00Z"))
                .endsAtUtc(ZonedDateTime.parse("2025-08-14T13:00:00Z"))
                .organizerEmail("organizer@example.com")
                .sequence(1)
                .participants(List.of())
                .build();

        byte[] ics = IcsBuilder.buildInvite(meeting);
        Calendar calendar = new CalendarBuilder().build(new ByteArrayInputStream(ics));
        VEvent event = calendar.getComponent(Component.VEVENT);

        String generatedUid = event.getUid().getValue();
        assertThat(generatedUid).isNotBlank();
        UUID.fromString(generatedUid); // throws if not valid UUID
    }
}
