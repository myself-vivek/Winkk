package com.e2ee.winkk.common.audit;

import com.e2ee.winkk.common.security.UserContext;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.support.ScopeNotActiveException;
import org.springframework.data.domain.AuditorAware;
import org.springframework.stereotype.Component;

import java.util.Optional;
import java.util.UUID;

@Component("auditorAware")
@RequiredArgsConstructor
public class AuditorAwareImpl implements AuditorAware<String> {

    private final UserContext userContext;

    @Override
    public Optional<String> getCurrentAuditor() {
        try{
            UUID userId = userContext.getUserId();

            return Optional.ofNullable(userId).map(UUID::toString)
                    .or(()-> Optional.of("SYSTEM"));
        } catch (ScopeNotActiveException e){
            return Optional.of("SYSTEM");
        }
    }
}
