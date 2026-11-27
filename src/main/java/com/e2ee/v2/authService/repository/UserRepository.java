package com.e2ee.v2.authService.repository;

import com.e2ee.v2.authService.entity.Users;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.UUID;

@Repository
public interface UserRepository extends JpaRepository<Users, UUID> {

    boolean existsByUsername(String username);

    boolean existsByEmail(String email);
}
