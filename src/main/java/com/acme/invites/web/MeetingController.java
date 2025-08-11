package com.acme.invites.web;

import com.acme.invites.domain.Participant;
import com.acme.invites.repository.MeetingRepository;
import com.acme.invites.service.MeetingService;
import jakarta.validation.Valid;
import java.util.List;
import java.util.stream.Collectors;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * REST controller exposing endpoints for creating meetings and retrieving
 * participant statuses. All responses are JSON encoded.
 */
@RestController
@RequestMapping("/meetings")
public class MeetingController {
  private final MeetingService meetingService;
  private final MeetingRepository meetingRepository;

  public MeetingController(MeetingService meetingService, MeetingRepository meetingRepository) {
    this.meetingService = meetingService;
    this.meetingRepository = meetingRepository;
  }

  /**
   * Create a new meeting and send invitations. Returns the created meeting's
   * identifier and the number of invited participants.
   *
   * @param request validated meeting creation request
   * @return response entity with meeting details
   */
  @PostMapping
  public ResponseEntity<?> createMeeting(@RequestBody @Valid CreateMeetingRequest request) {
    var meeting = meetingService.createMeeting(request);
    return ResponseEntity.ok().body(new CreateMeetingResponse(meeting.getId(), meeting.getParticipants().size()));
  }

  /**
   * Retrieve the list of participants and their current RSVP statuses for the
   * given meeting.
   *
   * @param id meeting identifier
   * @return list of participant statuses or 404 if meeting not found
   */
  @GetMapping("/{id}/participants")
  public ResponseEntity<?> getParticipants(@PathVariable Long id) {
    var meetingOpt = meetingRepository.findById(id);
    if (meetingOpt.isEmpty()) {
      return ResponseEntity.notFound().build();
    }
    List<ParticipantStatusResponse> statuses = meetingOpt.get().getParticipants().stream()
        .map(p -> new ParticipantStatusResponse(p.getEmail(), p.getStatus()))
        .collect(Collectors.toList());
    return ResponseEntity.ok(statuses);
  }

  /** Response payload after creating a meeting. */
  private record CreateMeetingResponse(Long meetingId, int participantCount) {}

  /** DTO representing an attendee's current RSVP status. */
  private record ParticipantStatusResponse(String email, com.acme.invites.domain.RSVPStatus status) {}
}