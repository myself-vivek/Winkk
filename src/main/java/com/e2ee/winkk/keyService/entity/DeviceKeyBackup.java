/*
    Stores encrypted private-key backup material for recovery.
 */

package com.e2ee.winkk.keyService.entity;

import com.e2ee.winkk.common.entity.BaseEntity;
import com.e2ee.winkk.deviceService.entity.Device;
import jakarta.persistence.*;
import lombok.*;

import java.util.UUID;

@Entity
@Table
@Getter
@Setter
@AllArgsConstructor
@NoArgsConstructor
@Builder
public class DeviceKeyBackup extends BaseEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @OneToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "device_id", nullable = false, unique = true)
    private Device device;

    @Column(name = "encrypted_private_key_backup", nullable = false, columnDefinition = "TEXT")
    private String encryptedPrivateKeyBackup;

    @Column(nullable = false, length = 32)
    private String backupNonce;

    @Column(nullable = false, length = 64)
    private String backupSalt;

    @Column(nullable = false)
    private Integer backupVersion;
}
