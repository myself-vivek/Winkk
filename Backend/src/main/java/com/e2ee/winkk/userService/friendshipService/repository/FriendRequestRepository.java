package com.e2ee.winkk.userService.friendshipService.repository;

import com.e2ee.winkk.userService.friendshipService.entity.FriendRequest;
import com.e2ee.winkk.userService.friendshipService.enums.FriendRequestStatus;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface FriendRequestRepository extends JpaRepository<FriendRequest, UUID> {

    boolean existsBySender_IdAndReceiver_IdAndStatus
            (UUID senderId, UUID receiverId, FriendRequestStatus status);

    Optional<FriendRequest> findByIdAndReceiver_Id(UUID requestId, UUID receiverId);

    List<FriendRequest> findAllByReceiver_IdAndStatusOrderByCreatedAtDesc(UUID receiverId, FriendRequestStatus status);

    List<FriendRequest> findAllBySender_IdAndStatusOrderByCreatedAtDesc(
            UUID senderId,
            FriendRequestStatus status
    );

}
