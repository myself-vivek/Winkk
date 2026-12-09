package com.e2ee.winkk.authService.entity;

import com.e2ee.winkk.common.entity.BaseEntity;
import com.e2ee.winkk.deviceService.entity.Device;
import jakarta.persistence.*;
import lombok.*;

import java.time.LocalDateTime;
import java.util.UUID;

@Entity
@Table
@Getter
@Setter
@AllArgsConstructor
@NoArgsConstructor
@Builder
public class Session extends BaseEntity {

    @Version
    private Long version;

    @Id
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "user_id", nullable = false)
    private Users user;

    @Column(nullable = false)
    private String hashedRefreshToken;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "device_id", nullable = false)
    private Device device;

    @Column(nullable = false)
    private String browserName;

    private String browserVersion;

    @Column(nullable = false)
    private String osName;

    private String osVersion;

    private String activeTabId;

    @Column(nullable = false)
    @Builder.Default
    private boolean isActive = true;

    LocalDateTime lastActiveTime;

    @Column(nullable = false)
    LocalDateTime expiryTime;

    LocalDateTime revokedTime;

}
