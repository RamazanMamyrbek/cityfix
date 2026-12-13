package com.cityfix.backend.users.service.impl;

import com.cityfix.backend.auth.security.AuthenticatedUser;
import com.cityfix.backend.common.dto.PageResponseDto;
import com.cityfix.backend.common.exception.BadRequestException;
import com.cityfix.backend.common.exception.ConflictException;
import com.cityfix.backend.common.exception.ForbiddenException;
import com.cityfix.backend.common.exception.ResourceNotFoundException;
import com.cityfix.backend.requests.repository.RequestStatusHistoryRepository;
import com.cityfix.backend.requests.repository.ServiceRequestRepository;
import com.cityfix.backend.users.dto.CreateUserRequestDto;
import com.cityfix.backend.users.dto.ResetUserPasswordRequestDto;
import com.cityfix.backend.users.dto.UpdateUserRequestDto;
import com.cityfix.backend.users.dto.UserProfileResponseDto;
import com.cityfix.backend.users.entity.Role;
import com.cityfix.backend.users.entity.User;
import com.cityfix.backend.users.repository.UserRepository;
import com.cityfix.backend.users.service.AdminUserService;
import java.util.Locale;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional(readOnly = true)
public class AdminUserServiceImpl implements AdminUserService {

    private static final int MAX_PAGE_SIZE = 100;

    private final UserRepository userRepository;
    private final ServiceRequestRepository serviceRequestRepository;
    private final RequestStatusHistoryRepository statusHistoryRepository;
    private final PasswordEncoder passwordEncoder;

    public AdminUserServiceImpl(
            UserRepository userRepository,
            ServiceRequestRepository serviceRequestRepository,
            RequestStatusHistoryRepository statusHistoryRepository,
            PasswordEncoder passwordEncoder
    ) {
        this.userRepository = userRepository;
        this.serviceRequestRepository = serviceRequestRepository;
        this.statusHistoryRepository = statusHistoryRepository;
        this.passwordEncoder = passwordEncoder;
    }

    @Override
    public PageResponseDto<UserProfileResponseDto> listUsers(
            Role role,
            String search,
            int page,
            int size,
            AuthenticatedUser currentUser
    ) {
        enforceAdmin(currentUser);
        if (page < 0) {
            throw new BadRequestException("Page index must not be negative");
        }
        if (size < 1 || size > MAX_PAGE_SIZE) {
            throw new BadRequestException("Page size must be between 1 and " + MAX_PAGE_SIZE);
        }

        Specification<User> spec = (root, query, cb) -> cb.conjunction();
        if (role != null) {
            spec = spec.and((root, query, cb) -> cb.equal(root.get("role"), role));
        }
        if (search != null && !search.isBlank()) {
            String pattern = "%" + search.trim().toLowerCase(Locale.ROOT) + "%";
            spec = spec.and((root, query, cb) -> cb.or(
                    cb.like(cb.lower(root.get("name")), pattern),
                    cb.like(cb.lower(root.get("email")), pattern)
            ));
        }

        Pageable pageable = PageRequest.of(page, size, Sort.by(Sort.Direction.ASC, "id"));
        Page<UserProfileResponseDto> result = userRepository.findAll(spec, pageable)
                .map(UserProfileResponseDto::from);
        return PageResponseDto.from(result);
    }

    @Override
    @Transactional
    public UserProfileResponseDto createUser(CreateUserRequestDto request, AuthenticatedUser currentUser) {
        enforceAdmin(currentUser);
        if (request.role() == Role.ADMIN) {
            throw new ConflictException("Only a single administrator account is allowed");
        }

        String normalizedEmail = request.email().toLowerCase(Locale.ROOT);
        if (userRepository.existsByEmail(normalizedEmail)) {
            throw new ConflictException("A user with this email already exists");
        }

        User user = new User(
                request.name(),
                normalizedEmail,
                passwordEncoder.encode(request.password()),
                request.role()
        );
        User saved = userRepository.saveAndFlush(user);
        return UserProfileResponseDto.from(saved);
    }

    @Override
    @Transactional
    public UserProfileResponseDto updateUser(Long id, UpdateUserRequestDto request, AuthenticatedUser currentUser) {
        enforceAdmin(currentUser);
        User target = findUserOrThrow(id);

        if (target.getRole() == Role.ADMIN) {
            throw new ConflictException("The single administrator account cannot be modified");
        }
        if (request.role() == Role.ADMIN) {
            throw new ConflictException("Only a single administrator account is allowed");
        }

        String normalizedEmail = request.email().toLowerCase(Locale.ROOT);
        if (userRepository.existsByEmailAndIdNot(normalizedEmail, target.getId())) {
            throw new ConflictException("A user with this email already exists");
        }

        target.setName(request.name());
        target.setEmail(normalizedEmail);
        target.setRole(request.role());

        User saved = userRepository.saveAndFlush(target);
        return UserProfileResponseDto.from(saved);
    }

    @Override
    @Transactional
    public void resetPassword(Long id, ResetUserPasswordRequestDto request, AuthenticatedUser currentUser) {
        enforceAdmin(currentUser);
        User target = findUserOrThrow(id);
        target.setPasswordHash(passwordEncoder.encode(request.newPassword()));
        userRepository.saveAndFlush(target);
    }

    @Override
    @Transactional
    public void deleteUser(Long id, AuthenticatedUser currentUser) {
        enforceAdmin(currentUser);
        User target = findUserOrThrow(id);

        if (target.getRole() == Role.ADMIN || target.getId().equals(currentUser.id())) {
            throw new ConflictException("The single administrator account cannot be deleted");
        }
        if (serviceRequestRepository.existsByCitizenIdOrEmployeeId(target.getId(), target.getId())
                || statusHistoryRepository.existsByChangedById(target.getId())) {
            throw new ConflictException("Cannot delete user with existing service requests or status history");
        }

        userRepository.delete(target);
        userRepository.flush();
    }

    private void enforceAdmin(AuthenticatedUser currentUser) {
        if (currentUser == null || !currentUser.isAdmin()) {
            throw new ForbiddenException("Only the administrator can manage users");
        }
    }

    private User findUserOrThrow(Long id) {
        return userRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("User not found"));
    }
}
