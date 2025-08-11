package com.acme.invites.repository;

import com.acme.invites.domain.Participant;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ParticipantRepository extends JpaRepository<Participant, Long> {
  Optional<Participant> findByMeetingIdAndEmail(Long meetingId, String email);
}
