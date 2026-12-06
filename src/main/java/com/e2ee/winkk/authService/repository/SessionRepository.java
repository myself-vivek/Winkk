package com.e2ee.winkk.authService.repository;

import com.e2ee.winkk.authService.entity.Session;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.UUID;

public interface SessionRepository extends JpaRepository<Session, UUID> {
}
