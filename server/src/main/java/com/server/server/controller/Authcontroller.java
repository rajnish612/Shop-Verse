package com.server.server.controller;


import com.server.server.dto.*;
import com.server.server.entity.User;
import com.server.server.repository.UserRepo;
import com.server.server.service.AuthService;
import com.server.server.service.CustomUserDetails;
import com.server.server.service.JwtService;
import com.server.server.service.UserService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpSession;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseCookie;
import org.springframework.http.ResponseEntity;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.DisabledException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

//Controller to handle authentication flow
@Slf4j
@RestController
@RequestMapping("/api/auth")
@RequiredArgsConstructor
public class Authcontroller {
    @Value("${app.cookie.secure}")
    private boolean cookieSecure;

    @Value("${app.cookie.same-site}")
    private String cookieSameSite;
    private final AuthService authService;
    private final AuthenticationManager authenticationManager;
    private final JwtService jwtService;
    private final UserRepo userRepo;
    private final UserService userService;

    //Register user using local auth provider
    @PostMapping("/register")
    public ResponseEntity<Void> register(@Valid @RequestBody RegisterUserDTO registerUserDTO) {
        authService.registerUser(registerUserDTO);
        return ResponseEntity.status(HttpStatus.CREATED)
                .build();
    }

    //Login user using local auth provider
    @PostMapping("/login")
    public ResponseEntity<LoginResponseDTO> login(@Valid @RequestBody LoginRequestDTO loginRequestDTO) {

        User user = userRepo.findByEmail(loginRequestDTO.getEmail())
                .orElseThrow(() -> new BadCredentialsException("Invalid email or password."));

        if (!user.isEmailVerified()) {
            authService.resendOtp(user.getEmail());

            return ResponseEntity.ok(
                    new LoginResponseDTO(
                            false,
                            "Please verify your email. OTP sent successfully."
                    )
            );
        }

        if (!user.isActive()) {
            throw new DisabledException("Your account has been disabled. Please contact support.");
        }
        Authentication authentication = authenticationManager.authenticate(new UsernamePasswordAuthenticationToken(loginRequestDTO.getEmail(), loginRequestDTO.getPassword()));

        CustomUserDetails userDetails = (CustomUserDetails) authentication.getPrincipal();

        String token = jwtService.generateToken(userDetails.getUser());

        ResponseCookie cookie = ResponseCookie.from("jwt", token)
                .httpOnly(true)
                .secure(false) // true in production with HTTPS
                .path("/")
                .maxAge(24 * 60 * 60) // 1 day
                .sameSite("Lax")
                .build();


        return ResponseEntity.ok()
                .header(HttpHeaders.SET_COOKIE, cookie.toString())
                .body(new LoginResponseDTO(true, "Login successful"));

    }

    //Get current user details
    @GetMapping("/me")
    public ResponseEntity<UserDTO> getCurrentUser(@AuthenticationPrincipal Jwt jwt) {
        if (jwt == null) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                    .build();
        }

        return ResponseEntity.ok(userService.getCurrentUserDetails(jwt.getClaim("userId")));
    }

    // Verify email
    @PostMapping("/verify-email")
    public ResponseEntity<String> verifyEmail(
            @Valid @RequestBody VerifyEmailDTO request
    ) {
        authService.verifyEmail(request.getEmail(), request.getOtp());

        return ResponseEntity.ok("Email verified successfully");
    }

    // Resend OTP
    @PostMapping("/resend-otp")
    public ResponseEntity<String> resendOtp(
            @Valid @RequestBody ResendOtpDTO request
    ) {
        authService.resendOtp(request.getEmail());

        return ResponseEntity.ok("OTP sent successfully");
    }

    // Forgot password
    @PostMapping("/forgot-password")
    public ResponseEntity<Void> forgotPassword(@RequestParam String email) {
        authService.forgotPassword(email);
        return ResponseEntity.ok()
                .build();
    }

    //Reset password
    @PostMapping("/reset-password")
    public ResponseEntity<Void> resetPassword(
            @Valid @RequestBody ResetPasswordDTO dto
    ) {
        authService.resetPassword(dto);

        return ResponseEntity.ok()
                .build();
    }

    // Logout user
    @PostMapping("/logout")
    public ResponseEntity<Void> logout(HttpServletRequest request) {

        // Invalidate existing session, if present (Google OAuth2)
        HttpSession session = request.getSession(false);

        if (session != null) {
            session.invalidate();
        }

        // Clear Spring Security authentication
        SecurityContextHolder.clearContext();

        // Expire JWT cookie
        ResponseCookie cookie = ResponseCookie.from("jwt", "")
                .httpOnly(true)
                .secure(cookieSecure) // true in production with HTTPS
                .path("/")
                .maxAge(24 * 60 * 60)
                .sameSite(cookieSameSite)
                .build();

        return ResponseEntity.noContent()
                .header(HttpHeaders.SET_COOKIE, cookie.toString())
                .build();
    }
}
