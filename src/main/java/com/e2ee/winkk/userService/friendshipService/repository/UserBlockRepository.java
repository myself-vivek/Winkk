package com.e2ee.winkk.userService.friendshipService.repository;

import com.e2ee.winkk.userService.friendshipService.entity.UserBlock;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface UserBlockRepository extends JpaRepository<UserBlock, UUID> {

    boolean existsByBlocker_IdAndBlocked_Id(
            UUID blockerId,
            UUID blockedId
    );

    Optional<UserBlock> findByBlocker_IdAndBlocked_Id(UUID blockerId, UUID blockedId);

    boolean existsByBlocker_IdAndBlocked_IdOrBlocker_IdAndBlocked_Id(
            UUID blockerId,
            UUID blockedId,
            UUID reverseBlockerId,
            UUID reverseBlockedId
    );

    List<UserBlock> findAllByBlocker_Id(UUID blockerId);

    void deleteByBlocker_IdAndBlocked_Id(
            UUID blockerId,
            UUID blockedId
    );
}
