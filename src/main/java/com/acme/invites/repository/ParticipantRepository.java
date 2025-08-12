package com.acme.invites.repository;

import com.acme.invites.domain.Participant;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface ParticipantRepository extends JpaRepository<Participant, Long> {
  List<Participant> findByMeetingId(Long meetingId);
  Optional<Participant> findByMeetingIdAndEmail(Long meetingId, String email);
}
