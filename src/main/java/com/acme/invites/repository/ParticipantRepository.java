package com.acme.invites.repository;

import com.acme.invites.domain.Participant;

import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ParticipantRepository extends JpaRepository<Participant, Long> {
  List<Participant> findByMeetingId(Long meetingId);
  Optional<Participant> findByMeetingIdAndEmail(Long meetingId, String email);
}
