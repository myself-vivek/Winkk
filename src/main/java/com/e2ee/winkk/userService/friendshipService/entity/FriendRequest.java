package com.e2ee.winkk.userService.friendshipService.entity;

import com.e2ee.winkk.authService.entity.Users;
import com.e2ee.winkk.common.entity.BaseEntity;
import com.e2ee.winkk.userService.friendshipService.enums.FriendRequestStatus;
import jakarta.persistence.*;
import lombok.*;

import java.time.Instant;
import java.util.UUID;

@Entity
@Table(
        name = "friend_requests",
        indexes = {
                @Index(
                        name = "idx_friend_request_sender",
                        columnList = "sender_id"
                ),
                @Index(
                        name = "idx_friend_request_receiver_status",
                        columnList = "receiver_id, status"
                )
        }
)
@Getter
@Setter
@AllArgsConstructor
@NoArgsConstructor
@Builder
public class FriendRequest extends BaseEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "sender_id", nullable = false)
    private Users sender;

    @ManyToOne
    @JoinColumn(name = "receiver_id", nullable = false)
    private Users receiver;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    @Builder.Default
    private FriendRequestStatus status = FriendRequestStatus.PENDING;

    private Instant respondedAt;
}
