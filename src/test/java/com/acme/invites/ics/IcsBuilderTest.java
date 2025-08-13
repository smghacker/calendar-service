//package com.acme.invites.ics;
//
//import com.acme.invites.domain.Meeting;
//import com.acme.invites.domain.Participant;
//import net.fortuna.ical4j.data.CalendarBuilder;
//import net.fortuna.ical4j.model.Calendar;
//import net.fortuna.ical4j.model.PropertyList;
//import net.fortuna.ical4j.model.component.VEvent;
//import net.fortuna.ical4j.model.property.*;
//import org.junit.jupiter.api.Test;
//
//import java.io.ByteArrayInputStream;
//import java.nio.charset.StandardCharsets;
//import java.time.ZoneOffset;
//import java.time.ZonedDateTime;
//import java.util.List;
//
//import static org.assertj.core.api.Assertions.assertThat;
//
//class IcsBuilderTest {
//
//    @Test
//    void buildsValidRequestCalendarWithAttendees() throws Exception {
//        // Arrange: meeting with two participants
//        ZonedDateTime start = ZonedDateTime.of(2025, 8, 12, 9, 0, 0, 0, ZoneOffset.UTC);
//        ZonedDateTime end   = ZonedDateTime.of(2025, 8, 12, 10, 0, 0, 0, ZoneOffset.UTC);
//
//        Meeting meeting = Meeting.builder()
//                .uid("test-uid-123@invites")
//                .subject("Project Kickoff")
//                .description("Scope & timelines")
//                .organizerEmail("organizer@example.com")
//                .startsAtUtc(start)
//                .endsAtUtc(end)
//                .sequence(0)
//                .build();
//
//        meeting.addParticipant(Participant.builder().email("alice@example.com").build());
//        meeting.addParticipant(Participant.builder().email("bob@example.com").build());
//
//        // Act: build ICS and parse back with ical4j
//        byte[] icsBytes = IcsBuilder.buildInvite(meeting);
//
//        Calendar cal = new CalendarBuilder().build(new ByteArrayInputStream(icsBytes));
//        // Assert top-level METHOD
//        assertThat(cal.getProperty(Method.METHOD).getValue()).isEqualTo("REQUEST");
//
//        // Assert VEVENT exists and has core properties
//        List<VEvent> events = cal.getComponents(VEvent.VEVENT);
//        assertThat(events).hasSize(1);
//        VEvent evt = events.get(0);
//
//        // UID present and correct
//        Uid uid = (Uid) evt.getProperty(Uid.UID);
//        assertThat(uid).isNotNull();
//        assertThat(uid.getValue()).isEqualTo("test-uid-123@invites");
//
//        // DTSTART / DTEND present
//        assertThat(evt.getStartDate()).isNotNull();
//        assertThat(evt.getEndDate()).isNotNull();
//
//        // SEQUENCE
//        Sequence seq = (Sequence) evt.getProperty(Sequence.SEQUENCE);
//        assertThat(seq).isNotNull();
//        assertThat(seq.getSequenceNo()).isEqualTo(0);
//
//        // ORGANIZER
//        Organizer org = (Organizer) evt.getProperty(Organizer.ORGANIZER);
//        assertThat(org).isNotNull();
//        assertThat(org.getCalAddress().toString()).isEqualTo("mailto:organizer@example.com");
//
//        // ATTENDEES count == participants size
//        @SuppressWarnings("unchecked")
//        PropertyList<Attendee> attendees = evt.getProperties(Attendee.ATTENDEE);
//        assertThat(attendees).hasSize(2);
//        List<String> mails = attendees.stream()
//                .map(a -> a.getCalAddress().toString())
//                .toList();
//        assertThat(mails).containsExactlyInAnyOrder(
//                "mailto:alice@example.com",
//                "mailto:bob@example.com"
//        );
//
//        // Sanity: raw text contains CRLF and ATTENDEE lines
//        String raw = new String(icsBytes, StandardCharsets.UTF_8);
//        assertThat(raw).contains("\r\nEND:VCALENDAR\r\n");
//        assertThat(raw).contains("ATTENDEE");
//    }
//}
