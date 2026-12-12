package com.nhauyen.flower.controller;

import com.nhauyen.flower.service.UserService;
import jakarta.servlet.http.HttpSession;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.util.StringUtils;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;

import java.util.Locale;

@Controller
public class ForgotPasswordController {

    private static final String SESSION_RESET_EMAIL = "PW_RESET_EMAIL";
    private static final String SESSION_RESET_TOKEN = "PW_RESET_TOKEN";

    private final UserService userService;

    public ForgotPasswordController(UserService userService) {
        this.userService = userService;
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

        session.removeAttribute(SESSION_RESET_EMAIL);
        session.removeAttribute(SESSION_RESET_TOKEN);
        userService.requestPasswordResetOtp(normalizedEmail);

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
        UserService.OtpVerificationResult outcome = userService.verifyPasswordResetOtp(normalizedEmail, otp);

        if (!outcome.verified()) {
            model.addAttribute("error", outcome.errorMessage());
            model.addAttribute("email", normalizedEmail);
            return "verify_otp";
        }

        session.setAttribute(SESSION_RESET_EMAIL, normalizedEmail);
        session.setAttribute(SESSION_RESET_TOKEN, outcome.resetToken());

        model.addAttribute("email", normalizedEmail);
        model.addAttribute("resetToken", outcome.resetToken());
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

        if (!StringUtils.hasText(token)
                || sessionEmail == null || sessionToken == null
                || !normalizedEmail.equals(sessionEmail.toString())
                || !userService.constantTimeEquals(token, sessionToken.toString())) {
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

        try {
            userService.completePasswordReset(normalizedEmail, token, password);
        } catch (IllegalStateException e) {
            model.addAttribute("error", e.getMessage());
            return "forgot_password";
        }

        session.removeAttribute(SESSION_RESET_EMAIL);
        session.removeAttribute(SESSION_RESET_TOKEN);
        return "redirect:/login?reset_success";
    }
}
