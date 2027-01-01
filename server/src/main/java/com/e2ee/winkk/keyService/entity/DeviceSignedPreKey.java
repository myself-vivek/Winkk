/*
    Stores the new device's X25519 signed prekey,
    used for establishing E2EE sessions with that device.
 */
package com.e2ee.winkk.keyService.entity;

import com.e2ee.winkk.common.entity.BaseEntity;
import com.e2ee.winkk.deviceService.entity.Device;
import jakarta.persistence.*;
import lombok.*;

import java.time.Instant;
import java.util.UUID;

@Entity
@Table(
        name = "device_signed_prekeys",
        uniqueConstraints = {
                @UniqueConstraint(
                        name = "uk_device_signed_prekey",
                        columnNames = {"device_id", "key_id"}
                )
        }
)
@Getter
@Setter
@AllArgsConstructor
@NoArgsConstructor
@Builder
public class DeviceSignedPreKey extends BaseEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "device_id", nullable = false)
    private Device device;

    @Column(name = "key_id", nullable = false)
    private Integer keyId;

    @Column(name = "public_key", nullable = false, length = 128)
    private String publicKey;

    @Column(nullable = false, length = 128)
    private String signature;

    private Instant expireAt;

    @Column(nullable = false)
    @Builder.Default
    private boolean active = true;
}
