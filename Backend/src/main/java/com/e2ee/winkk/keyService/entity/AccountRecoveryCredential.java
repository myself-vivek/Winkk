/*
    Proves that the user is authorized to register a new device using their Recovery Key.
 */
package com.e2ee.winkk.keyService.entity;

import com.e2ee.winkk.authService.entity.Users;
import com.e2ee.winkk.common.entity.BaseEntity;
import jakarta.persistence.*;
import lombok.*;
import org.springframework.web.bind.annotation.CookieValue;

import java.util.UUID;

@Entity
@Table(name = "account_recovery_credentials")
@Getter
@Setter
@AllArgsConstructor
@NoArgsConstructor
@Builder
public class AccountRecoveryCredential extends BaseEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @OneToOne(fetch = FetchType.LAZY)
    @JoinColumn(
            name = "user_id",
            nullable = false,
            unique = true
    )
    private Users user;

    @Column(nullable = false, length = 100)
    private String recoveryPublicKey;

    @Column(nullable = false, columnDefinition = "TEXT")
    private String encryptedPrivateKey;

    @Column(nullable = false, length = 64)
    private String encryptionNonce;

    @Column(nullable = false, length = 64)
    private String encryptionSalt;

    @Column(nullable = false)
    private Integer encryptionVersion;
}
