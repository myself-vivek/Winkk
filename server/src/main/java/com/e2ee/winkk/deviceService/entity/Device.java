package com.e2ee.winkk.deviceService.entity;

import com.e2ee.winkk.authService.entity.Users;
import com.e2ee.winkk.common.entity.BaseEntity;
import jakarta.persistence.*;
import lombok.*;

import java.time.Instant;
import java.time.LocalDateTime;
import java.util.UUID;

@Entity
@Table
@Getter
@Setter
@AllArgsConstructor
@NoArgsConstructor
@Builder
public class Device extends BaseEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "user_id", nullable = false)
    private Users user;

    @Column(nullable = false)
    private String deviceName;

    @Column(nullable = false)
    private String platform;

    @Column(nullable = false, length = 100)
    private String identityPublicKey;

    @Column(nullable = false)
    @Builder.Default
    private Instant registrationAt = Instant.now();

    @Column(nullable = false)
    @Builder.Default
    private Instant lastSeenAt =  Instant.now();

    @Column(nullable = false)
    @Builder.Default
    private boolean revoked = false;

    private Instant revokedAt;

}
