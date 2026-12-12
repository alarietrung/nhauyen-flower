package com.nhauyen.flower.controller;

import com.nhauyen.flower.dto.ApiDtos.*;
import com.nhauyen.flower.dto.ApiMappers;
import com.nhauyen.flower.dto.RegisterForm;
import com.nhauyen.flower.entity.User;
import com.nhauyen.flower.service.UserService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.authentication.AnonymousAuthenticationToken;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.web.authentication.logout.SecurityContextLogoutHandler;
import org.springframework.security.web.context.SecurityContextRepository;
import org.springframework.security.web.csrf.CsrfToken;
import org.springframework.util.StringUtils;
import org.springframework.web.bind.annotation.*;

import java.util.Locale;
import java.util.Map;

@RestController
@RequestMapping("/api/auth")
public class AuthApiController {

    private static final String SESSION_RESET_EMAIL = "PW_RESET_EMAIL";
    private static final String SESSION_RESET_TOKEN = "PW_RESET_TOKEN";

    private final AuthenticationManager authenticationManager;
    private final SecurityContextRepository securityContextRepository;
    private final UserService userService;

    public AuthApiController(AuthenticationManager authenticationManager,
                             SecurityContextRepository securityContextRepository,
                             UserService userService) {
        this.authenticationManager = authenticationManager;
        this.securityContextRepository = securityContextRepository;
        this.userService = userService;
    }

    @GetMapping("/csrf")
    public Map<String, String> csrf(CsrfToken token) {
        return Map.of(
                "token", token.getToken(),
                "headerName", token.getHeaderName()
        );
    }

    @GetMapping("/me")
    public ResponseEntity<Map<String, Object>> me(Authentication authentication) {
        if (authentication == null || !authentication.isAuthenticated() || authentication instanceof AnonymousAuthenticationToken) {
            return ResponseEntity.ok(Map.of("authenticated", false));
        }
        User user = userService.findByUsername(authentication.getName());
        if (user == null) {
            return ResponseEntity.ok(Map.of("authenticated", false));
        }
        return ResponseEntity.ok(Map.of(
                "authenticated", true,
                "user", ApiMappers.toUserDto(user)
        ));
    }

    @PostMapping("/login")
    public ResponseEntity<Map<String, Object>> login(@Valid @RequestBody LoginRequest req,
                                                     HttpServletRequest request,
                                                     HttpServletResponse response) {
        try {
            Authentication auth = authenticationManager.authenticate(
                    new UsernamePasswordAuthenticationToken(req.username().trim(), req.password())
            );
            SecurityContext context = SecurityContextHolder.createEmptyContext();
            context.setAuthentication(auth);
            SecurityContextHolder.setContext(context);
            securityContextRepository.saveContext(context, request, response);

            User user = userService.findByUsername(auth.getName());
            return ResponseEntity.ok(Map.of(
                    "authenticated", true,
                    "user", ApiMappers.toUserDto(user)
            ));
        } catch (BadCredentialsException ex) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                    .body(Map.of("error", "Sai tên đăng nhập hoặc mật khẩu!"));
        } catch (AuthenticationException ex) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                    .body(Map.of("error", "Đăng nhập không thành công."));
        }
    }

    @PostMapping("/logout")
    public ResponseEntity<Map<String, Object>> logout(HttpServletRequest request,
                                                      HttpServletResponse response,
                                                      Authentication authentication) {
        new SecurityContextLogoutHandler().logout(request, response, authentication);
        return ResponseEntity.ok(Map.of("success", true, "message", "Đăng xuất thành công!"));
    }

    @PostMapping("/register")
    public ResponseEntity<Map<String, Object>> register(@Valid @RequestBody RegisterForm form) {
        userService.register(form);
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(Map.of("success", true, "message", "Đăng ký thành công! Vui lòng đăng nhập."));
    }

    @PostMapping("/forgot-password")
    public ResponseEntity<Map<String, Object>> forgotPassword(@Valid @RequestBody ForgotPasswordRequest req,
                                                              HttpSession session) {
        String normalizedEmail = req.email().trim().toLowerCase(Locale.ROOT);
        session.removeAttribute(SESSION_RESET_EMAIL);
        session.removeAttribute(SESSION_RESET_TOKEN);
        userService.requestPasswordResetOtp(normalizedEmail);

        return ResponseEntity.ok(Map.of(
                "success", true,
                "email", normalizedEmail,
                "message", "Nếu email tồn tại trong hệ thống, mã OTP 6 số đã được gửi (hiệu lực 5 phút)."
        ));
    }

    @PostMapping("/verify-otp")
    public ResponseEntity<Map<String, Object>> verifyOtp(@Valid @RequestBody VerifyOtpRequest req,
                                                         HttpSession session) {
        String normalizedEmail = req.email().trim().toLowerCase(Locale.ROOT);
        UserService.OtpVerificationResult outcome = userService.verifyPasswordResetOtp(normalizedEmail, req.otp());
        if (!outcome.verified()) {
            return ResponseEntity.badRequest().body(Map.of("error", outcome.errorMessage()));
        }

        session.setAttribute(SESSION_RESET_EMAIL, normalizedEmail);
        session.setAttribute(SESSION_RESET_TOKEN, outcome.resetToken());
        return ResponseEntity.ok(Map.of(
                "verified", true,
                "email", normalizedEmail,
                "resetToken", outcome.resetToken()
        ));
    }

    @PostMapping("/reset-password")
    public ResponseEntity<Map<String, Object>> resetPassword(@Valid @RequestBody ResetPasswordRequest req,
                                                             HttpSession session) {
        String normalizedEmail = req.email().trim().toLowerCase(Locale.ROOT);
        Object sessionEmail = session.getAttribute(SESSION_RESET_EMAIL);
        Object sessionToken = session.getAttribute(SESSION_RESET_TOKEN);

        if (!StringUtils.hasText(req.token())
                || sessionEmail == null || sessionToken == null
                || !normalizedEmail.equals(sessionEmail.toString())
                || !userService.constantTimeEquals(req.token(), sessionToken.toString())) {
            return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                    .body(Map.of("error", "Phiên đặt lại mật khẩu không hợp lệ hoặc đã hết hạn. Vui lòng thực hiện lại từ đầu."));
        }

        if (!req.password().equals(req.confirmPassword())) {
            return ResponseEntity.badRequest().body(Map.of("error", "Mật khẩu nhập lại không khớp."));
        }

        userService.completePasswordReset(normalizedEmail, req.token(), req.password());
        session.removeAttribute(SESSION_RESET_EMAIL);
        session.removeAttribute(SESSION_RESET_TOKEN);
        return ResponseEntity.ok(Map.of("success", true, "message", "Đổi mật khẩu thành công! Vui lòng đăng nhập."));
    }
}
