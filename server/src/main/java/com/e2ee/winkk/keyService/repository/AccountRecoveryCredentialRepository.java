package com.e2ee.winkk.keyService.repository;

import com.e2ee.winkk.keyService.entity.AccountRecoveryCredential;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;
import java.util.UUID;

public interface AccountRecoveryCredentialRepository
        extends JpaRepository<AccountRecoveryCredential, UUID> {
    Optional<AccountRecoveryCredential> findByUser_Id(UUID userId);

    boolean existsByUser_Id(UUID userId);
}
