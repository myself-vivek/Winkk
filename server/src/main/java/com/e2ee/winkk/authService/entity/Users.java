package com.e2ee.winkk.authService.entity;

import com.e2ee.winkk.common.entity.BaseEntity;
import com.e2ee.winkk.common.enums.AccountStatus;
import com.e2ee.winkk.common.enums.OnboardingStatus;
import com.e2ee.winkk.common.enums.OnboardingStep;
import com.e2ee.winkk.common.enums.Provider;
import jakarta.persistence.*;
import lombok.*;
import org.jspecify.annotations.Nullable;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.UserDetails;

import java.time.LocalDateTime;
import java.util.Collection;
import java.util.List;
import java.util.UUID;

@Entity
@Table(name = "users")
@Getter
@Setter
@AllArgsConstructor
@NoArgsConstructor
@Builder
public class Users extends BaseEntity implements UserDetails {

    public static final String DEFAULT_PROFILE_PICTURE_KEY =
            "profile/default/copy-of-default-avatar.webp";

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(nullable = false, unique = true)
    private String email;

    private String hashedPassword;

    @Column(nullable = false, unique = true)
    private String username;

    private String firstName;

    private String lastName;

    private String userBio;

    @Builder.Default
    private String profilePictureKey =  DEFAULT_PROFILE_PICTURE_KEY;

    @Enumerated(EnumType.STRING)
    @Builder.Default
    @Column(nullable = false)
    private AccountStatus accountStatus = AccountStatus.PENDING;

    @Enumerated(EnumType.STRING)
    @Builder.Default
    @Column(nullable = false)
    private OnboardingStatus onboardingStatus = OnboardingStatus.NOT_STARTED;

    @Enumerated(EnumType.STRING)
    @Builder.Default
    @Column(nullable = false)
    private OnboardingStep onboardingStep = OnboardingStep.PROFILE_SETUP;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private Provider provider;

    private LocalDateTime onboardingCompletedAt;

    @Override
    public Collection<? extends GrantedAuthority> getAuthorities() {
        return List.of(
                new SimpleGrantedAuthority("ROLE_USER")
        );
    }

    @Override
    public @Nullable String getPassword() {
        return hashedPassword;
    }

    @Override
    public String getUsername() {
        return email;
    }
}
