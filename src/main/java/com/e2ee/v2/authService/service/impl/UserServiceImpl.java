package com.e2ee.v2.authService.service.impl;

import com.e2ee.v2.authService.dto.request.UsernameCheckRequest;
import com.e2ee.v2.authService.dto.response.UserNameResponse;
import com.e2ee.v2.authService.repository.UserRepository;
import com.e2ee.v2.authService.service.UserService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Slf4j
public class UserServiceImpl implements UserService {

    private final UserRepository userRepository;

    @Override
    @Transactional(readOnly = true)
    public UserNameResponse getUsernameCheckRequest(UsernameCheckRequest request) {
        String username = request.Username().trim().toLowerCase();
        boolean available = !userRepository.existsByUsername(username);
        log.debug("Username availability check: {} -> {}", username, available);
        return new UserNameResponse(available);
    }
}
