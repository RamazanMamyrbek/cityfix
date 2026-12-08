package com.cityfix.backend.auth.service.impl;

import com.cityfix.backend.auth.dto.LoginRequestDto;
import com.cityfix.backend.auth.dto.LoginResponseDto;
import com.cityfix.backend.auth.dto.RegisterRequestDto;
import com.cityfix.backend.auth.security.JwtService;
import com.cityfix.backend.auth.service.AuthService;
import com.cityfix.backend.common.exception.ConflictException;
import com.cityfix.backend.common.exception.UnauthorizedException;
import com.cityfix.backend.users.dto.UserProfileResponseDto;
import com.cityfix.backend.users.entity.Role;
import com.cityfix.backend.users.entity.User;
import com.cityfix.backend.users.repository.UserRepository;
import java.util.Locale;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional(readOnly = true)
public class AuthServiceImpl implements AuthService {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;

    public AuthServiceImpl(
            UserRepository userRepository,
            PasswordEncoder passwordEncoder,
            JwtService jwtService
    ) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
        this.jwtService = jwtService;
    }

    @Override
    @Transactional
    public UserProfileResponseDto register(RegisterRequestDto request) {
        String normalizedEmail = normalizeEmail(request.email());
        if (userRepository.existsByEmail(normalizedEmail)) {
            throw new ConflictException("User with this email already exists");
        }

        User user = new User(
                request.name().trim(),
                normalizedEmail,
                passwordEncoder.encode(request.password()),
                Role.CITIZEN
        );

        try {
            User saved = userRepository.saveAndFlush(user);
            return UserProfileResponseDto.from(saved);
        } catch (DataIntegrityViolationException ex) {
            throw new ConflictException("User with this email already exists");
        }
    }

    @Override
    public LoginResponseDto login(LoginRequestDto request) {
        String normalizedEmail = normalizeEmail(request.email());
        User user = userRepository.findByEmail(normalizedEmail)
                .orElseThrow(() -> new UnauthorizedException("Invalid email or password"));

        if (!passwordEncoder.matches(request.password(), user.getPasswordHash())) {
            throw new UnauthorizedException("Invalid email or password");
        }

        String token = jwtService.generateToken(user);
        return new LoginResponseDto(
                token,
                "Bearer",
                jwtService.getExpirationSeconds(),
                UserProfileResponseDto.from(user)
        );
    }

    private String normalizeEmail(String email) {
        return email.trim().toLowerCase(Locale.ROOT);
    }
}
