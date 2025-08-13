package com.acme.invites.repository;


import com.acme.invites.domain.EmailDeliveryStatusEvent;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.util.Optional;

public interface EmailDeliveryStatusEventRepository extends JpaRepository<EmailDeliveryStatusEvent, Long> {
}
