package com.acme.invites.repository;

import com.acme.invites.domain.Meeting;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;

/**
 * Repository interface for persisting and retrieving {@link Meeting}
 * entities. Spring Data will generate an implementation automatically at
 * runtime.
 */
@Repository
public interface MeetingRepository extends JpaRepository<Meeting, Long> {
  /**
   * Look up a meeting by its calendar UID.
   *
   * @param uid unique identifier for the meeting
   * @return optional meeting, empty if none found
   */
  Optional<Meeting> findByUid(UUID uid);

  @Query("SELECT m FROM Meeting m LEFT JOIN FETCH m.participants")
  List<Meeting> findAllWithParticipants();
}