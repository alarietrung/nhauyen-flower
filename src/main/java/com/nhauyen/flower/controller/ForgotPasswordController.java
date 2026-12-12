package com.nhauyen.flower.controller;

import com.nhauyen.flower.entity.User;
import com.nhauyen.flower.repository.UserRepository;
import com.nhauyen.flower.service.EmailService;
import jakarta.servlet.http.HttpSession;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.util.StringUtils;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.time.LocalDateTime;
import java.util.Base64;
import java.util.HexFormat;
import java.util.Locale;

@Controller
public class ForgotPasswordController {

    private static final int OTP_EXPIRY_MINUTES = 5;
    private static final int RESET_TOKEN_EXPIRY_MINUTES = 10;
    private static final int MAX_OTP_ATTEMPTS = 5;
    private static final String SESSION_RESET_EMAIL = "PW_RESET_EMAIL";
    private static final String SESSION_RESET_TOKEN = "PW_RESET_TOKEN";

    private final SecureRandom secureRandom = new SecureRandom();

    private final UserRepository userRepository;
    private final EmailService emailService;
    private final PasswordEncoder passwordEncoder;

    public ForgotPasswordController(UserRepository userRepository,
                                    EmailService emailService,
                                    PasswordEncoder passwordEncoder) {
        this.userRepository = userRepository;
        this.emailService = emailService;
        this.passwordEncoder = passwordEncoder;
    }

    @GetMapping("/forgot_password")
    public String showForgotPasswordForm() {
        return "forgot_password";
    }

    @PostMapping("/forgot_password")
    public String processForgotPassword(@RequestParam("email") String email,
                                        HttpSession session,
                                        Model model) {
        String normalizedEmail = email != null ? email.trim().toLowerCase(Locale.ROOT) : "";
        if (!StringUtils.hasText(normalizedEmail)) {
            model.addAttribute("error", "Vui lòng nhập địa chỉ email hợp lệ.");
            return "forgot_password";
        }

        // Clear any stale reset authorization from session
        session.removeAttribute(SESSION_RESET_EMAIL);
        session.removeAttribute(SESSION_RESET_TOKEN);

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

        // Return uniform message to avoid user/email enumeration
        model.addAttribute("email", normalizedEmail);
        model.addAttribute("message", "Nếu email tồn tại trong hệ thống, mã OTP 6 số đã được gửi (hiệu lực 5 phút).");
        return "verify_otp";
    }

    @PostMapping("/verify_otp")
    public String verifyOtp(@RequestParam("email") String email,
                            @RequestParam("otp") String otp,
                            HttpSession session,
                            Model model) {
        String normalizedEmail = email != null ? email.trim().toLowerCase(Locale.ROOT) : "";
        User user = StringUtils.hasText(normalizedEmail) ? userRepository.findByEmailIgnoreCase(normalizedEmail) : null;

        if (user == null || user.getResetPasswordToken() == null || user.getResetTokenExpiresAt() == null) {
            model.addAttribute("error", "Yêu cầu OTP không hợp lệ hoặc đã hết hạn. Vui lòng thử lại.");
            model.addAttribute("email", normalizedEmail);
            return "verify_otp";
        }

        if (user.getResetTokenExpiresAt().isBefore(LocalDateTime.now())) {
            clearResetState(user);
            userRepository.save(user);
            model.addAttribute("error", "Mã OTP đã hết hạn (quá 5 phút). Vui lòng yêu cầu mã mới.");
            model.addAttribute("email", normalizedEmail);
            return "verify_otp";
        }

        if (user.getResetOtpAttempts() >= MAX_OTP_ATTEMPTS) {
            clearResetState(user);
            userRepository.save(user);
            model.addAttribute("error", "Bạn đã nhập sai OTP quá " + MAX_OTP_ATTEMPTS + " lần. Vui lòng yêu cầu mã mới.");
            model.addAttribute("email", normalizedEmail);
            return "verify_otp";
        }

        String trimmedOtp = otp != null ? otp.trim() : "";
        if (!StringUtils.hasText(trimmedOtp) || !passwordEncoder.matches(trimmedOtp, user.getResetPasswordToken())) {
            int attempts = user.getResetOtpAttempts() + 1;
            user.setResetOtpAttempts(attempts);
            if (attempts >= MAX_OTP_ATTEMPTS) {
                clearResetState(user);
                userRepository.save(user);
                model.addAttribute("error", "Bạn đã nhập sai OTP quá " + MAX_OTP_ATTEMPTS + " lần. Vui lòng yêu cầu mã mới.");
            } else {
                userRepository.save(user);
                model.addAttribute("error", "Mã OTP không chính xác! Còn " + (MAX_OTP_ATTEMPTS - attempts) + " lần thử.");
            }
            model.addAttribute("email", normalizedEmail);
            return "verify_otp";
        }

        // OTP verified -> issue one-time cryptographic reset token bound to DB + HttpSession
        String resetToken = generateResetToken();
        user.setResetPasswordToken(null);
        user.setResetOtpAttempts(0);
        user.setResetVerifiedToken(sha256Hex(resetToken));
        user.setResetTokenExpiresAt(LocalDateTime.now().plusMinutes(RESET_TOKEN_EXPIRY_MINUTES));
        userRepository.save(user);

        session.setAttribute(SESSION_RESET_EMAIL, normalizedEmail);
        session.setAttribute(SESSION_RESET_TOKEN, resetToken);

        model.addAttribute("email", normalizedEmail);
        model.addAttribute("resetToken", resetToken);
        return "reset_password_form";
    }

    @PostMapping("/reset_password")
    public String processResetPassword(@RequestParam("email") String email,
                                       @RequestParam(value = "token", required = false) String token,
                                       @RequestParam("password") String password,
                                       @RequestParam("confirmPassword") String confirmPassword,
                                       HttpSession session,
                                       Model model) {
        String normalizedEmail = email != null ? email.trim().toLowerCase(Locale.ROOT) : "";
        Object sessionEmail = session.getAttribute(SESSION_RESET_EMAIL);
        Object sessionToken = session.getAttribute(SESSION_RESET_TOKEN);

        User user = StringUtils.hasText(normalizedEmail) ? userRepository.findByEmailIgnoreCase(normalizedEmail) : null;

        if (user == null
                || !StringUtils.hasText(token)
                || sessionEmail == null || sessionToken == null
                || !normalizedEmail.equals(sessionEmail.toString())
                || !constantTimeEquals(token, sessionToken.toString())
                || user.getResetVerifiedToken() == null
                || user.getResetTokenExpiresAt() == null
                || user.getResetTokenExpiresAt().isBefore(LocalDateTime.now())
                || !constantTimeEquals(sha256Hex(token), user.getResetVerifiedToken())) {
            model.addAttribute("error", "Phiên đặt lại mật khẩu không hợp lệ hoặc đã hết hạn. Vui lòng thực hiện lại từ đầu.");
            return "forgot_password";
        }

        if (!StringUtils.hasText(password) || password.length() < 6) {
            model.addAttribute("error", "Mật khẩu mới phải có ít nhất 6 ký tự.");
            model.addAttribute("email", normalizedEmail);
            model.addAttribute("resetToken", token);
            return "reset_password_form";
        }

        if (!password.equals(confirmPassword)) {
            model.addAttribute("error", "Mật khẩu nhập lại không khớp.");
            model.addAttribute("email", normalizedEmail);
            model.addAttribute("resetToken", token);
            return "reset_password_form";
        }

        user.setPassword(passwordEncoder.encode(password));
        clearResetState(user);
        userRepository.save(user);

        session.removeAttribute(SESSION_RESET_EMAIL);
        session.removeAttribute(SESSION_RESET_TOKEN);
        return "redirect:/login?reset_success";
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

    private boolean constantTimeEquals(String a, String b) {
        return MessageDigest.isEqual(
                a.getBytes(StandardCharsets.UTF_8),
                b.getBytes(StandardCharsets.UTF_8)
        );
    }
}
