package com.acme.invites.repository;

import com.acme.invites.domain.Participant;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

/**
 * Repository interface for managing {@link Participant} entities.
 */
@Repository
public interface ParticipantRepository extends JpaRepository<Participant, Long> {
  /**
   * Retrieve all participants associated with a given meeting ID.
   *
   * @param meetingId identifier of the meeting
   * @return list of participants for the meeting
   */
  List<Participant> findByMeetingId(Long meetingId);
}