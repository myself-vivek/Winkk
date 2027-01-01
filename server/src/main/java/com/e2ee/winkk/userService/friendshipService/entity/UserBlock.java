package com.e2ee.winkk.userService.friendshipService.entity;

import com.e2ee.winkk.authService.entity.Users;
import com.e2ee.winkk.common.entity.BaseEntity;
import jakarta.persistence.*;
import lombok.*;

import java.util.UUID;

@Entity
@Table(
        name = "user_block",
        uniqueConstraints = {
                @UniqueConstraint(
                        name = "uk_user_block",
                        columnNames = {"blocker_id", "blocked_id"}
                )
        },
        indexes = {
                @Index(
                        name = "idx_user_blocked",
                        columnList = "blocked_id"
                )
        }
)
@Getter
@Setter
@AllArgsConstructor
@NoArgsConstructor
@Builder
public class UserBlock extends BaseEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "blocker_id", nullable = false)
    private Users blocker;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "blocked_id", nullable = false)
    private Users blocked;
}
