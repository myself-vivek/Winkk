package com.e2ee.winkk.authService.service;

import com.e2ee.winkk.authService.dto.internal.AccountCreationResult;
import com.e2ee.winkk.authService.dto.request.AccountCreationRequest;
import com.e2ee.winkk.authService.dto.request.UsernameCheckRequest;
import com.e2ee.winkk.authService.dto.response.UserNameResponse;

public interface UserService {
    UserNameResponse getUsernameCheckRequest(UsernameCheckRequest usernameCheckRequest);

    AccountCreationResult createAccount(AccountCreationRequest accountCreationRequest, String userAgent);
}
