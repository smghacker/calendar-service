package com.acme.invites.ics;

import com.acme.invites.domain.Meeting;
import com.acme.invites.domain.Participant;
import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.time.ZoneOffset;
import java.util.UUID;
import net.fortuna.ical4j.model.Calendar;
import net.fortuna.ical4j.model.DateTime;
import net.fortuna.ical4j.model.ParameterList;
import net.fortuna.ical4j.model.component.VEvent;
import net.fortuna.ical4j.model.parameter.Cn;
import net.fortuna.ical4j.model.parameter.Role;
import net.fortuna.ical4j.model.parameter.Rsvp;
import net.fortuna.ical4j.model.property.Attendee;
import net.fortuna.ical4j.model.property.CalScale;
import net.fortuna.ical4j.model.property.Description;
import net.fortuna.ical4j.model.property.DtEnd;
import net.fortuna.ical4j.model.property.DtStart;
import net.fortuna.ical4j.model.property.Method;
import net.fortuna.ical4j.model.property.Organizer;
import net.fortuna.ical4j.model.property.ProdId;
import net.fortuna.ical4j.model.property.Sequence;
import net.fortuna.ical4j.model.property.Summary;
import net.fortuna.ical4j.model.property.Uid;
import net.fortuna.ical4j.model.property.Version;

public final class IcsBuilder {

  private IcsBuilder() {}

  public static byte[] buildInvite(Meeting meeting) {
    // UID
    String uid = meeting.getUid() != null ? meeting.getUid() : UUID.randomUUID() + "@invites";

    // Times in UTC
    var startUtc = meeting.getStartsAtUtc().withZoneSameInstant(ZoneOffset.UTC);
    var endUtc = meeting.getEndsAtUtc().withZoneSameInstant(ZoneOffset.UTC);
    var dtStart = new DtStart(new DateTime(java.util.Date.from(startUtc.toInstant())));
    var dtEnd = new DtEnd(new DateTime(java.util.Date.from(endUtc.toInstant())));

    // VEVENT
    VEvent event = new VEvent();
    event.getProperties().add(new Uid(uid));
    event.getProperties().add(new Summary(nullSafe(meeting.getSubject())));
    if (meeting.getDescription() != null) {
      event.getProperties().add(new Description(meeting.getDescription()));
    }
    event.getProperties().add(dtStart);
    event.getProperties().add(dtEnd);
    event.getProperties().add(new Organizer(URI.create("mailto:" + meeting.getOrganizerEmail())));
    event.getProperties().add(new Sequence(meeting.getSequence()));

    // Attendees
    for (Participant p : meeting.getParticipants()) {
      var params = new ParameterList();
      params.add(Role.REQ_PARTICIPANT);
      params.add(Rsvp.TRUE);
      params.add(new Cn(p.getEmail())); // you can use display name here if you store it
      var attendee = new Attendee(params, URI.create("mailto:" + p.getEmail()));
      event.getProperties().add(attendee);
    }

    // VCALENDAR
    Calendar calendar = new Calendar();
    calendar.getProperties().add(new ProdId("-//acme//meeting-invites//EN"));
    calendar.getProperties().add(Version.VERSION_2_0);
    calendar.getProperties().add(CalScale.GREGORIAN);
    calendar.getProperties().add(Method.REQUEST); // important for invites
    calendar.getComponents().add(event);

    return calendar.toString().getBytes(StandardCharsets.UTF_8);
  }

  private static String nullSafe(String s) {
    return s == null ? "" : s;
  }
}
