package com.cityfix.backend.users.controller;

import com.cityfix.backend.auth.security.AuthenticatedUser;
import com.cityfix.backend.common.dto.PageResponseDto;
import com.cityfix.backend.users.dto.CreateUserRequestDto;
import com.cityfix.backend.users.dto.ResetUserPasswordRequestDto;
import com.cityfix.backend.users.dto.UpdateUserRequestDto;
import com.cityfix.backend.users.dto.UserProfileResponseDto;
import com.cityfix.backend.users.entity.Role;
import com.cityfix.backend.users.service.AdminUserService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/admin/users")
@PreAuthorize("hasRole('ADMIN')")
@Tag(name = "Admin Users", description = "Single-administrator user management endpoints")
@SecurityRequirement(name = "bearerAuth")
public class AdminUserController {

    private final AdminUserService adminUserService;

    public AdminUserController(AdminUserService adminUserService) {
        this.adminUserService = adminUserService;
    }

    @GetMapping
    @Operation(summary = "List users with optional role filter, search, and pagination (ADMIN only)")
    @ApiResponse(responseCode = "200", description = "Paged list of users")
    @ApiResponse(responseCode = "403", description = "Access denied for non-admin roles")
    public ResponseEntity<PageResponseDto<UserProfileResponseDto>> listUsers(
            @RequestParam(required = false) Role role,
            @RequestParam(required = false) String search,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size,
            @AuthenticationPrincipal AuthenticatedUser currentUser
    ) {
        return ResponseEntity.ok(adminUserService.listUsers(role, search, page, size, currentUser));
    }

    @PostMapping
    @Operation(summary = "Create a new CITIZEN or EMPLOYEE user (ADMIN only; second ADMIN forbidden)")
    @ApiResponse(responseCode = "201", description = "User created")
    @ApiResponse(responseCode = "400", description = "Validation error")
    @ApiResponse(responseCode = "409", description = "Duplicate email or attempt to create a second ADMIN")
    public ResponseEntity<UserProfileResponseDto> createUser(
            @Valid @RequestBody CreateUserRequestDto request,
            @AuthenticationPrincipal AuthenticatedUser currentUser
    ) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(adminUserService.createUser(request, currentUser));
    }

    @PutMapping("/{id}")
    @Operation(summary = "Update user name, email, and role (ADMIN only; ADMIN role immutable)")
    @ApiResponse(responseCode = "200", description = "User updated")
    @ApiResponse(responseCode = "404", description = "User not found")
    @ApiResponse(responseCode = "409", description = "Duplicate email or attempt to modify/assign ADMIN role")
    public ResponseEntity<UserProfileResponseDto> updateUser(
            @PathVariable Long id,
            @Valid @RequestBody UpdateUserRequestDto request,
            @AuthenticationPrincipal AuthenticatedUser currentUser
    ) {
        return ResponseEntity.ok(adminUserService.updateUser(id, request, currentUser));
    }

    @PatchMapping("/{id}/password")
    @Operation(summary = "Reset a user's password (ADMIN only)")
    @ApiResponse(responseCode = "204", description = "Password updated")
    @ApiResponse(responseCode = "400", description = "Invalid password")
    @ApiResponse(responseCode = "404", description = "User not found")
    public ResponseEntity<Void> resetPassword(
            @PathVariable Long id,
            @Valid @RequestBody ResetUserPasswordRequestDto request,
            @AuthenticationPrincipal AuthenticatedUser currentUser
    ) {
        adminUserService.resetPassword(id, request, currentUser);
        return ResponseEntity.noContent().build();
    }

    @DeleteMapping("/{id}")
    @Operation(summary = "Delete a non-admin user without existing requests or status history (ADMIN only)")
    @ApiResponse(responseCode = "204", description = "User deleted")
    @ApiResponse(responseCode = "404", description = "User not found")
    @ApiResponse(responseCode = "409", description = "Cannot delete admin or user referenced by requests")
    public ResponseEntity<Void> deleteUser(
            @PathVariable Long id,
            @AuthenticationPrincipal AuthenticatedUser currentUser
    ) {
        adminUserService.deleteUser(id, currentUser);
        return ResponseEntity.noContent().build();
    }
}
