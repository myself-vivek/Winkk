package com.e2ee.v2.authService.service;

import com.e2ee.v2.authService.dto.request.AccountCreationRequest;
import com.e2ee.v2.authService.dto.request.UsernameCheckRequest;
import com.e2ee.v2.authService.dto.response.AccountCreationResponse;
import com.e2ee.v2.authService.dto.response.UserNameResponse;

public interface UserService {
    UserNameResponse getUsernameCheckRequest(UsernameCheckRequest usernameCheckRequest);

    AccountCreationResponse createAccount(AccountCreationRequest accountCreationRequest);
}
