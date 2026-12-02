package com.server.server.controller;


import com.server.server.domain.RoleType;
import com.server.server.dto.UserDTO;
import com.server.server.service.UserService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/user")
@RequiredArgsConstructor
@Slf4j
public class UserController {

    private final UserService userService;


    //Get all users with optional filtering by keyword and role
    @GetMapping
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<Page<UserDTO>> getAllUsers(@RequestParam(required = false) String keyword, @RequestParam(required = false) RoleType role, @RequestParam(required = false) Boolean active, @AuthenticationPrincipal Jwt jwt, @PageableDefault(size = 10, sort = "id", direction = Sort.Direction.DESC)
    Pageable pageable) {
        Long userId = jwt.getClaim("userId");
        return ResponseEntity.ok(userService.getAllUsers(userId, keyword, role, active, pageable));
    }


    //Update role of user
    @PatchMapping("/update-role/{userId}")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<UserDTO> updateRole(@PathVariable Long userId, @RequestBody List<RoleType> roles) {
        return ResponseEntity.ok(userService.updateRole(userId, roles));
    }

    //Update user status
    @PatchMapping("/update-status/{userId}")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<UserDTO> updateStatus(@PathVariable Long userId, @RequestParam boolean active) {
        return ResponseEntity.ok(userService.updateStatus(userId, active));
    }

    // Request email change OTP
    @PostMapping("/change-email/request")
    public ResponseEntity<String> requestEmailChange(
            @RequestParam String newEmail,
            @AuthenticationPrincipal Jwt jwt
    ) {
        Long userId = jwt.getClaim("userId");

        userService.requestEmailChange(userId, newEmail);

        return ResponseEntity.ok(
                "Verification OTP sent to your new email address."
        );
    }

    // Verify email change OTP
    @PostMapping("/change-email/verify")
    public ResponseEntity<String> verifyEmailChange(
            @RequestParam String otp,
            @AuthenticationPrincipal Jwt jwt
    ) {
        Long userId = jwt.getClaim("userId");

        userService.verifyEmailChange(userId, otp);

        return ResponseEntity.ok("Email address updated successfully.");
    }

    // Update current user's avatar
    @PatchMapping("/avatar")
    public ResponseEntity<UserDTO> updateAvatar(
            @RequestBody Map<String, String> request,
            @AuthenticationPrincipal Jwt jwt
    ) {
        Long userId = jwt.getClaim("userId");
        String avatar = request.get("avatar");

        return ResponseEntity.ok(userService.updateAvatar(userId, avatar));
    }
}
