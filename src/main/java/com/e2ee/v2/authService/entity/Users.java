package com.e2ee.v2.authService.entity;

import com.e2ee.v2.common.entity.BaseEntity;
import com.e2ee.v2.common.enums.AccountStatus;
import com.e2ee.v2.common.enums.OnboardingStatus;
import com.e2ee.v2.common.enums.OnboardingStep;
import com.e2ee.v2.common.enums.Provider;
import jakarta.persistence.*;
import lombok.*;

import java.time.LocalDateTime;
import java.util.UUID;

@Entity
@Table(name = "users")
@Getter
@Setter
@AllArgsConstructor
@NoArgsConstructor
@Builder
public class Users extends BaseEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(nullable = false, unique = true)
    private String email;

    private String hashedPassword;

    @Column(nullable = false, unique = true)
    private String username;

    @Column(nullable = false, unique = true)
    private String usernameNormalized;

    @Column(nullable = false)
    private String firstName;

    private String lastName;

    private String userBio;

    @Column(nullable = false)
    private String profilePictureKey;

    @Enumerated(EnumType.STRING)
    @Builder.Default
    private AccountStatus accountStatus = AccountStatus.PENDING;

    @Enumerated(EnumType.STRING)
    @Builder.Default
    private OnboardingStatus onboardingStatus = OnboardingStatus.NOT_STARTED;

    @Enumerated(EnumType.STRING)
    @Builder.Default
    private OnboardingStep onboardingStep = OnboardingStep.PROFILE_SETUP;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private Provider provider;

    private LocalDateTime onboardingCompletedAt;

}
