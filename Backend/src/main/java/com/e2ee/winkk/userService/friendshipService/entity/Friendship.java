package com.e2ee.winkk.userService.friendshipService.entity;


import com.e2ee.winkk.authService.entity.Users;
import com.e2ee.winkk.common.entity.BaseEntity;
import jakarta.persistence.*;
import lombok.*;

import java.util.UUID;

@Entity
@Table(
        name = "friendships",
        uniqueConstraints = {
                @UniqueConstraint(
                        name = "uk_friendship_users",
                        columnNames = {"user1_id", "user2_id"}
                )
        },
        indexes = {
                @Index(
                        name = "idx_friendship_user1",
                        columnList = "user1_id"
                ),
                @Index(
                        name = "idx_friendship_user2",
                        columnList = "user2_id"
                )
        }
)
@Getter
@Setter
@AllArgsConstructor
@NoArgsConstructor
@Builder
public class Friendship extends BaseEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "user1_id", nullable = false)
    private Users user1;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "user2_id", nullable = false)
    private Users user2;


}
