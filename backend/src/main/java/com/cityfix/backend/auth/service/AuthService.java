package com.cityfix.backend.auth.service;

import com.cityfix.backend.auth.dto.LoginRequestDto;
import com.cityfix.backend.auth.dto.LoginResponseDto;
import com.cityfix.backend.auth.dto.RegisterRequestDto;
import com.cityfix.backend.users.dto.UserProfileResponseDto;

public interface AuthService {

    UserProfileResponseDto register(RegisterRequestDto request);

    LoginResponseDto login(LoginRequestDto request);
}
