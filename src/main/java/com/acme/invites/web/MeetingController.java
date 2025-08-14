package com.acme.invites.web;

import com.acme.invites.repository.MeetingRepository;
import com.acme.invites.repository.ParticipantRepository;
import com.acme.invites.service.MeetingService;
import com.acme.invites.web.dto.CreateMeetingRequest;
import com.acme.invites.web.dto.MeetingDetailsResponse;
import jakarta.validation.Valid;
import lombok.AllArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.net.URI;
import java.util.List;
import java.util.UUID;

/**
 * REST controller exposing endpoints for creating meetings and retrieving
 * participant statuses. All responses are JSON encoded.
 */
@RestController
@RequestMapping("/meetings")
@AllArgsConstructor
public class MeetingController {
  private final MeetingService meetingService;
  private final MeetingRepository meetingRepository;

  private final ParticipantRepository participantRepository;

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
    return ResponseEntity.created(URI.create("/meetings/" + meeting.getUid()))
            .body(new CreateMeetingResponse(meeting.getId(), meeting.getParticipants().size()));
  }

  @GetMapping("/meetings/{uid}")
  public ResponseEntity<MeetingDetailsResponse> getMeeting(@PathVariable UUID uid) {
    return meetingRepository.findByUid(uid)
            .map(meeting -> {
              List<MeetingDetailsResponse.ParticipantDto> participants =
                      participantRepository.findByMeetingId(meeting.getId()).stream()
                              .map(p -> new MeetingDetailsResponse.ParticipantDto(p.getEmail(), p.getStatus()))
                              .toList();

              return ResponseEntity.ok(new MeetingDetailsResponse(
                      meeting.getUid(),
                      meeting.getSubject(),
                      meeting.getDescription(),
                      meeting.getStartsAtUtc(),
                      meeting.getEndsAtUtc(),
                      meeting.getOrganizerEmail(),
                      participants
              ));
            })
            .orElse(ResponseEntity.notFound().build());
  }


  /**
   * Response payload after creating a meeting.
   */
  private record CreateMeetingResponse(Long meetingId, int participantCount) {
  }
}