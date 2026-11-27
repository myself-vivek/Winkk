package com.e2ee.v2.authService.service.impl;

import com.e2ee.v2.authService.dto.request.AccountCreationRequest;
import com.e2ee.v2.authService.dto.request.UsernameCheckRequest;
import com.e2ee.v2.authService.dto.response.AccountCreationResponse;
import com.e2ee.v2.authService.dto.response.UserNameResponse;
import com.e2ee.v2.authService.repository.UserRepository;
import com.e2ee.v2.authService.service.UserService;
import com.e2ee.v2.authService.store.UsernameReservationStore;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Locale;
import java.util.UUID;

@Service
@RequiredArgsConstructor
@Slf4j
public class UserServiceImpl implements UserService {

    private final UsernameReservationStore store;
    private final UserRepository userRepository;

    @Override
    @Transactional(readOnly = true)
    public UserNameResponse getUsernameCheckRequest(UsernameCheckRequest request) {
        String username = request.Username().trim().toLowerCase(Locale.ROOT);

        if(store.isReserved(username)) {
            return new UserNameResponse(false, null);
        }

        if(userRepository.existsByUsername(username)){
            return new UserNameResponse(false, null);
        }

        String token = UUID.randomUUID().toString();

        boolean reserved = store.reserve(username, token);

        if(!reserved) {
            return new UserNameResponse(false, null);
        }

        return new UserNameResponse(true, token);
    }

    @Override
    public AccountCreationResponse createAccount(AccountCreationRequest accountCreationRequest) {


        return null;
    }
}
