package com.acme.invites.repository;

import com.acme.invites.domain.RsvpEvent;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

/**
 * Repository for {@link RsvpEvent} persistence and deduplication lookup.
 */
@Repository
public interface RsvpEventRepository extends JpaRepository<RsvpEvent, Long> {
}