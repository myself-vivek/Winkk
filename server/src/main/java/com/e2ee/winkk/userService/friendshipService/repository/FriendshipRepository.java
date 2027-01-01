package com.e2ee.winkk.userService.friendshipService.repository;

import com.e2ee.winkk.userService.friendshipService.entity.Friendship;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface FriendshipRepository extends JpaRepository<Friendship, UUID> {

    Optional<Friendship> findByUser1_IdAndUser2_Id(UUID user1Id, UUID user2Id);

    boolean existsByUser1_IdAndUser2_Id(UUID user1Id, UUID user2Id);

    List<Friendship> findAllByUser1_IdOrUser2_IdOrderByCreatedAtDesc(
            UUID user1Id,
            UUID user2Id
    );

    void deleteByUser1_IdAndUser2_Id(
            UUID user1Id,
            UUID user2Id
    );
}
