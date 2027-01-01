package com.e2ee.winkk.authService.repository;

import com.e2ee.winkk.authService.entity.Session;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.Instant;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface SessionRepository extends JpaRepository<Session, UUID> {

    // find a session that belongs to a particular user
    Optional<Session> findByIdAndUser_Id(UUID sessionId, UUID userId);

    // find all active session belongs to a user
    List<Session> findAllByUser_IdAndIsActiveTrue(UUID userId);

    // find all active session belongs to a device
    List<Session> findAllByDevice_IdAndIsActiveTrue(UUID deviceId);

    Optional<Session> findByIdAndUser_IdAndIsActiveTrueAndExpiryTimeAfter(UUID sessionId, UUID userId, LocalDateTime now);

}
