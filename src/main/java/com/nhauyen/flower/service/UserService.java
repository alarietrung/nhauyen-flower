package com.nhauyen.flower.service;

import com.nhauyen.flower.dto.ProfileUpdateForm;
import com.nhauyen.flower.dto.RegisterForm;
import com.nhauyen.flower.entity.User;
import com.nhauyen.flower.repository.UserRepository;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.time.LocalDateTime;
import java.util.Base64;
import java.util.HexFormat;
import java.util.Locale;

@Service
public class UserService {

    public static final int OTP_EXPIRY_MINUTES = 5;
    public static final int RESET_TOKEN_EXPIRY_MINUTES = 10;
    public static final int MAX_OTP_ATTEMPTS = 5;

    private final SecureRandom secureRandom = new SecureRandom();

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final EmailService emailService;

    public UserService(UserRepository userRepository,
                       PasswordEncoder passwordEncoder,
                       EmailService emailService) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
        this.emailService = emailService;
    }

    public record OtpVerificationResult(boolean verified, String resetToken, String errorMessage) {}

    @Transactional(readOnly = true)
    public User findByUsername(String username) {
        return userRepository.findByUsername(username);
    }

    @Transactional
    public void register(RegisterForm form) {
        String username = form.getUsername().trim();
        String email = form.getEmail().trim().toLowerCase(Locale.ROOT);

        if (userRepository.findByUsername(username) != null) {
            throw new IllegalArgumentException("Tên đăng nhập này đã có người dùng!");
        }
        if (userRepository.existsByEmailIgnoreCase(email)) {
            throw new IllegalArgumentException("Email này đã được đăng ký cho một tài khoản khác!");
        }
        if (!form.getPassword().equals(form.getConfirmPassword())) {
            throw new IllegalArgumentException("Mật khẩu nhập lại không khớp!");
        }

        User newUser = new User();
        newUser.setUsername(username);
        newUser.setEmail(email);
        newUser.setFullName(form.getFullName().trim());
        newUser.setPassword(passwordEncoder.encode(form.getPassword()));
        newUser.setRole("USER");
        userRepository.save(newUser);
    }

    @Transactional
    public void updateProfile(String username, ProfileUpdateForm form) {
        User currentUser = userRepository.findByUsername(username);
        if (currentUser == null) {
            throw new IllegalStateException("Không tìm thấy người dùng.");
        }
        currentUser.setFullName(form.getFullName().trim());
        userRepository.save(currentUser);
    }

    @Transactional
    public void requestPasswordResetOtp(String normalizedEmail) {
        User user = userRepository.findByEmailIgnoreCase(normalizedEmail);
        if (user != null) {
            String otp = String.valueOf(100000 + secureRandom.nextInt(900000));
            user.setResetPasswordToken(passwordEncoder.encode(otp));
            user.setResetTokenExpiresAt(LocalDateTime.now().plusMinutes(OTP_EXPIRY_MINUTES));
            user.setResetOtpAttempts(0);
            user.setResetVerifiedToken(null);
            userRepository.save(user);
            emailService.sendOtpEmail(user.getEmail(), otp);
        }
    }

    @Transactional
    public OtpVerificationResult verifyPasswordResetOtp(String normalizedEmail, String otp) {
        User user = StringUtils.hasText(normalizedEmail) ? userRepository.findByEmailIgnoreCase(normalizedEmail) : null;

        if (user == null || user.getResetPasswordToken() == null || user.getResetTokenExpiresAt() == null) {
            return new OtpVerificationResult(false, null, "Yêu cầu OTP không hợp lệ hoặc đã hết hạn. Vui lòng thử lại.");
        }
        if (user.getResetTokenExpiresAt().isBefore(LocalDateTime.now())) {
            clearResetState(user);
            userRepository.save(user);
            return new OtpVerificationResult(false, null, "Mã OTP đã hết hạn (quá 5 phút). Vui lòng yêu cầu mã mới.");
        }
        if (user.getResetOtpAttempts() >= MAX_OTP_ATTEMPTS) {
            clearResetState(user);
            userRepository.save(user);
            return new OtpVerificationResult(false, null, "Bạn đã nhập sai OTP quá " + MAX_OTP_ATTEMPTS + " lần. Vui lòng yêu cầu mã mới.");
        }

        String trimmedOtp = otp != null ? otp.trim() : "";
        if (!StringUtils.hasText(trimmedOtp) || !passwordEncoder.matches(trimmedOtp, user.getResetPasswordToken())) {
            int attempts = user.getResetOtpAttempts() + 1;
            user.setResetOtpAttempts(attempts);
            if (attempts >= MAX_OTP_ATTEMPTS) {
                clearResetState(user);
                userRepository.save(user);
                return new OtpVerificationResult(false, null, "Bạn đã nhập sai OTP quá " + MAX_OTP_ATTEMPTS + " lần. Vui lòng yêu cầu mã mới.");
            }
            userRepository.save(user);
            return new OtpVerificationResult(false, null, "Mã OTP không chính xác! Còn " + (MAX_OTP_ATTEMPTS - attempts) + " lần thử.");
        }

        String resetToken = generateResetToken();
        user.setResetPasswordToken(null);
        user.setResetOtpAttempts(0);
        user.setResetVerifiedToken(sha256Hex(resetToken));
        user.setResetTokenExpiresAt(LocalDateTime.now().plusMinutes(RESET_TOKEN_EXPIRY_MINUTES));
        userRepository.save(user);
        return new OtpVerificationResult(true, resetToken, null);
    }

    @Transactional
    public void completePasswordReset(String normalizedEmail, String token, String newPassword) {
        User user = StringUtils.hasText(normalizedEmail) ? userRepository.findByEmailIgnoreCase(normalizedEmail) : null;
        if (user == null
                || !StringUtils.hasText(token)
                || user.getResetVerifiedToken() == null
                || user.getResetTokenExpiresAt() == null
                || user.getResetTokenExpiresAt().isBefore(LocalDateTime.now())
                || !constantTimeEquals(sha256Hex(token), user.getResetVerifiedToken())) {
            throw new IllegalStateException("Phiên đặt lại mật khẩu không hợp lệ hoặc đã hết hạn. Vui lòng thực hiện lại từ đầu.");
        }

        user.setPassword(passwordEncoder.encode(newPassword));
        clearResetState(user);
        userRepository.save(user);
    }

    public boolean constantTimeEquals(String a, String b) {
        if (a == null || b == null) {
            return false;
        }
        return MessageDigest.isEqual(
                a.getBytes(StandardCharsets.UTF_8),
                b.getBytes(StandardCharsets.UTF_8)
        );
    }

    private void clearResetState(User user) {
        user.setResetPasswordToken(null);
        user.setResetVerifiedToken(null);
        user.setResetTokenExpiresAt(null);
        user.setResetOtpAttempts(0);
    }

    private String generateResetToken() {
        byte[] bytes = new byte[32];
        secureRandom.nextBytes(bytes);
        return Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
    }

    private String sha256Hex(String input) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            byte[] hash = digest.digest(input.getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(hash);
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException("SHA-256 unavailable", e);
        }
    }
}
