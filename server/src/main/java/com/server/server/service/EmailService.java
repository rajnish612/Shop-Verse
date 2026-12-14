package com.server.server.service;


import com.resend.Resend;
import com.resend.core.exception.ResendException;
import com.resend.services.emails.model.CreateEmailOptions;
import com.resend.services.emails.model.CreateEmailResponse;
import com.server.server.config.OtpConfig;
import com.server.server.entity.EmailChangeToken;
import com.server.server.entity.EmailVerificationToken;
import com.server.server.entity.PasswordResetToken;
import com.server.server.entity.User;
import com.server.server.exception.ApiException;
import com.server.server.repository.EmailChangeTokenRepo;
import com.server.server.repository.EmailVerificationTokenRepo;
import com.server.server.repository.PasswordResetTokenRepo;
import com.server.server.repository.UserRepo;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.mail.SimpleMailMessage;

import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.security.SecureRandom;
import java.time.LocalDateTime;
import java.util.Optional;

@Service
@RequiredArgsConstructor
public class EmailService {

    private final Resend resend;

    @Value("${resend.from}")
    private String senderEmail;
    private final EmailVerificationTokenRepo tokenRepo;
    private final PasswordResetTokenRepo passwordResetTokenRepo;
    private final PasswordEncoder passwordEncoder;
    private final UserRepo userRepo;
    private final EmailChangeTokenRepo emailChangeTokenRepo;
    private static final SecureRandom RANDOM = new SecureRandom();


    // Generate a 6-digit OTP
    private String generateOtp() {
        return String.format("%06d", RANDOM.nextInt(1_000_000));
    }

    // Send email verification OTP message template
    public void sendVerificationOtp(String recipientEmail, String otp) {

        String content =
                "Hello,\n\n" +
                        "Thank you for registering with us.\n\n" +
                        "Your email verification OTP is: " + otp + "\n\n" +
                        "This OTP is valid for 5 minutes.\n\n" +
                        "If you did not create this account, please ignore this email.\n\n" +
                        "Regards,\n" +
                        "Ecommerce Team";

        sendEmail(
                recipientEmail,
                "Verify Your Email - Ecommerce Store",
                content
        );
    }

    // Create and send OTP during registration
    @Transactional
    public void sendVerificationOtp(User user) {

        String otp = generateOtp();
        LocalDateTime now = LocalDateTime.now();

        EmailVerificationToken token = tokenRepo
                .findByUserId(user.getId())
                .orElseGet(() -> EmailVerificationToken.builder()
                        .user(user)
                        .build());

        token.setOtp(passwordEncoder.encode(otp));
        token.setExpiresAt(
                now.plusMinutes(OtpConfig.OTP_EXPIRY_MINUTES)
        );
        token.setLastSentAt(now);
        token.setAttempts(0);

        tokenRepo.save(token);

        sendVerificationOtp(user.getEmail(), otp);
    }

    // Send password reset OTP message template
    public void sendPasswordResetOtp(String recipientEmail, String otp) {
        String content =
                "Hello,\n\n" +
                        "We received a request to reset your password.\n\n" +
                        "Your password reset OTP is: " + otp + "\n\n" +
                        "This OTP is valid for 5 minutes.\n\n" +
                        "If you did not request a password reset, please ignore this email.\n\n" +
                        "Regards,\n" +
                        "Ecommerce Team";

        sendEmail(
                recipientEmail,
                "Password Reset OTP - Ecommerce Store",
                content
        );
    }

    // Send password reset OTP
    @Transactional
    public void sendPasswordResetOtp(String email) {
        Optional<User> optionalUser = userRepo.findByEmail(email);

        // Don't reveal whether an account exists.
        if (optionalUser.isEmpty() || !optionalUser.get()
                .isActive()) {
            return;
        }

        User user = optionalUser.get();
        LocalDateTime now = LocalDateTime.now();

        PasswordResetToken token = passwordResetTokenRepo.findByUser_Email(email)
                .orElseGet(() -> PasswordResetToken.builder()
                        .user(user)
                        .build());

        // Enforce resend cooldown.
        if (token.getLastSentAt() != null &&
                token.getLastSentAt()
                        .plusSeconds(OtpConfig.RESEND_COOLDOWN_SECONDS)
                        .isAfter(now)) {
            throw new ApiException(
                    "Please wait before requesting another OTP",
                    HttpStatus.TOO_MANY_REQUESTS
            );
        }

        String otp = generateOtp();

        token.setOtp(passwordEncoder.encode(otp));
        token.setExpiresAt(now.plusMinutes(OtpConfig.OTP_EXPIRY_MINUTES));
        token.setLastSentAt(now);
        token.setAttempts(0);

        passwordResetTokenRepo.save(token);

        sendPasswordResetOtp(email, otp);
    }

    // Reset password using OTP
    @Transactional(noRollbackFor = ApiException.class)
    public void resetPassword(String email, String otp, String newPassword) {

        PasswordResetToken token = passwordResetTokenRepo
                .findByUser_Email(email)
                .orElseThrow(() -> new ApiException(
                        "Invalid or expired OTP",
                        HttpStatus.BAD_REQUEST
                ));

        LocalDateTime now = LocalDateTime.now();

        if (token.getExpiresAt()
                .isBefore(now)) {
            passwordResetTokenRepo.delete(token);
            throw new ApiException(
                    "OTP has expired. Please request a new OTP.",
                    HttpStatus.BAD_REQUEST
            );
        }

        if (token.getAttempts() >= OtpConfig.MAX_ATTEMPTS) {
            throw new ApiException(
                    "Maximum verification attempts exceeded. Please request a new OTP.",
                    HttpStatus.TOO_MANY_REQUESTS
            );
        }

        if (!passwordEncoder.matches(otp, token.getOtp())) {
            token.setAttempts(token.getAttempts() + 1);
            passwordResetTokenRepo.save(token);

            throw new ApiException(
                    "Invalid OTP",
                    HttpStatus.BAD_REQUEST
            );
        }

        User user = token.getUser();

        user.setPassword(passwordEncoder.encode(newPassword));
        userRepo.save(user);

        passwordResetTokenRepo.delete(token);
    }

    // Verify user's email using OTP
    @Transactional(noRollbackFor = ApiException.class)
    public void verifyOtp(String email, String otp) {

        EmailVerificationToken token = tokenRepo
                .findByUser_Email(email)
                .orElseThrow(() -> new ApiException(
                        "No pending email verification found",
                        HttpStatus.NOT_FOUND
                ));

        if (token.getExpiresAt()
                .isBefore(LocalDateTime.now())) {
            tokenRepo.delete(token);

            throw new ApiException(
                    "OTP has expired. Please request a new OTP.",
                    HttpStatus.BAD_REQUEST
            );
        }

        if (token.getAttempts() >= OtpConfig.MAX_ATTEMPTS) {
            throw new ApiException(
                    "Maximum verification attempts exceeded. Please request a new OTP.",
                    HttpStatus.TOO_MANY_REQUESTS
            );
        }

        if (!passwordEncoder.matches(otp, token.getOtp())) {

            token.setAttempts(token.getAttempts() + 1);
            tokenRepo.save(token);

            throw new ApiException(
                    "Invalid OTP",
                    HttpStatus.BAD_REQUEST
            );
        }

        User user = token.getUser();
        user.setEmailVerified(true);

        userRepo.save(user);
        tokenRepo.delete(token);
    }

    // Resend OTP
    @Transactional
    public void resendOtp(String email) {

        EmailVerificationToken token = tokenRepo
                .findByUser_Email(email)
                .orElse(null);

        if (token == null) {
            User user = userRepo.findByEmail(email)
                    .orElseThrow(() -> new ApiException(
                            "User not found",
                            HttpStatus.NOT_FOUND
                    ));

            if (user.isEmailVerified()) {
                throw new ApiException(
                        "Email is already verified",
                        HttpStatus.BAD_REQUEST
                );
            }

            sendVerificationOtp(user);
            return;
        }

        LocalDateTime now = LocalDateTime.now();

        if (token.getUser()
                .isEmailVerified()) {
            throw new ApiException(
                    "Email is already verified",
                    HttpStatus.BAD_REQUEST
            );
        }

        if (token.getLastSentAt()
                .plusSeconds(OtpConfig.RESEND_COOLDOWN_SECONDS)
                .isAfter(now)) {

            throw new ApiException(
                    "Please wait before requesting another OTP",
                    HttpStatus.TOO_MANY_REQUESTS
            );
        }

        String otp = generateOtp();

        token.setOtp(passwordEncoder.encode(otp));
        token.setExpiresAt(
                now.plusMinutes(OtpConfig.OTP_EXPIRY_MINUTES)
        );
        token.setLastSentAt(now);
        token.setAttempts(0);

        tokenRepo.save(token);

        sendVerificationOtp(email, otp);
    }

    // Send email change OTP message template
    public void sendEmailChangeOtp(String recipientEmail, String otp) {

        String content =
                "Hello,\n\n" +
                        "We received a request to change your account email.\n" +
                        "Your verification OTP is: " + otp + "\n\n" +
                        "This OTP expires in " + OtpConfig.OTP_EXPIRY_MINUTES + " minutes.\n" +
                        "If you did not request this change, please ignore this email.";

        sendEmail(
                recipientEmail,
                "Email Change Verification - Ecommerce Store",
                content
        );
    }

    // Send email change OTP
    @Transactional
    public void sendEmailChangeOtp(Long userId, String newEmail) {

        newEmail = newEmail.trim()
                .toLowerCase();

        User user = userRepo.findById(userId)
                .orElseThrow(() -> new ApiException("User not found", HttpStatus.NOT_FOUND));

        if (user.getEmail()
                .equalsIgnoreCase(newEmail)) {
            throw new ApiException("This is already your current email", HttpStatus.BAD_REQUEST);
        }

        if (userRepo.existsByEmail(newEmail)) {
            throw new ApiException("This email is already registered", HttpStatus.CONFLICT);
        }

        LocalDateTime now = LocalDateTime.now();

        EmailChangeToken token = emailChangeTokenRepo.findByUserId(userId)
                .orElseGet(() -> EmailChangeToken.builder()
                        .user(user)
                        .build());

        if (token.getLastSentAt() != null &&
                token.getLastSentAt()
                        .plusSeconds(OtpConfig.RESEND_COOLDOWN_SECONDS)
                        .isAfter(now)) {
            throw new ApiException(
                    "Please wait before requesting another OTP",
                    HttpStatus.TOO_MANY_REQUESTS
            );
        }

        String otp = generateOtp();

        token.setNewEmail(newEmail);
        token.setOtp(passwordEncoder.encode(otp));
        token.setExpiresAt(now.plusMinutes(OtpConfig.OTP_EXPIRY_MINUTES));
        token.setLastSentAt(now);
        token.setAttempts(0);

        emailChangeTokenRepo.save(token);

        sendEmailChangeOtp(newEmail, otp);
    }

    // Verify email change OTP
    @Transactional(noRollbackFor = ApiException.class)
    public void verifyEmailChangeOtp(Long userId, String otp) {

        EmailChangeToken token = emailChangeTokenRepo.findByUserId(userId)
                .orElseThrow(() -> new ApiException(
                        "Invalid or expired OTP", HttpStatus.BAD_REQUEST
                ));

        LocalDateTime now = LocalDateTime.now();

        if (token.getExpiresAt()
                .isBefore(now)) {
            emailChangeTokenRepo.delete(token);
            throw new ApiException(
                    "OTP has expired. Please request a new OTP.",
                    HttpStatus.BAD_REQUEST
            );
        }

        if (token.getAttempts() >= OtpConfig.MAX_ATTEMPTS) {
            throw new ApiException(
                    "Maximum verification attempts exceeded. Please request a new OTP.",
                    HttpStatus.TOO_MANY_REQUESTS
            );
        }

        if (!passwordEncoder.matches(otp, token.getOtp())) {
            token.setAttempts(token.getAttempts() + 1);
            emailChangeTokenRepo.save(token);

            throw new ApiException("Invalid OTP", HttpStatus.BAD_REQUEST);
        }

        User user = token.getUser();

        if (userRepo.existsByEmail(token.getNewEmail())) {
            emailChangeTokenRepo.delete(token);
            throw new ApiException(
                    "This email is already registered",
                    HttpStatus.CONFLICT
            );
        }

        user.setEmail(token.getNewEmail());
        userRepo.save(user);

        emailChangeTokenRepo.delete(token);
    }


    private void sendEmail(String recipientEmail, String subject, String content) {

        CreateEmailOptions params = CreateEmailOptions.builder()
                .from(senderEmail)
                .to(recipientEmail)
                .subject(subject)
                .text(content)
                .build();

        try {
            resend.emails()
                    .send(params);
        } catch (ResendException e) {
            throw new ApiException("Failed to send email: " + e.getMessage(), HttpStatus.FAILED_DEPENDENCY);
        }
    }
}