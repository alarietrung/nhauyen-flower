package com.nhauyen.flower.security;

import com.nhauyen.flower.entity.User;
import com.nhauyen.flower.repository.OrderDetailRepository;
import com.nhauyen.flower.repository.OrderRepository;
import com.nhauyen.flower.repository.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
class P0SecurityTests {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private OrderDetailRepository orderDetailRepository;

    @Autowired
    private OrderRepository orderRepository;

    @Autowired
    private PasswordEncoder passwordEncoder;

    private User victim;

    @BeforeEach
    void setUp() {
        orderDetailRepository.deleteAll();
        orderRepository.deleteAll();
        userRepository.findAll().stream()
                .filter(u -> !"admin".equals(u.getUsername()))
                .forEach(u -> userRepository.deleteById(u.getId()));

        victim = new User();
        victim.setUsername("victim_user");
        victim.setEmail("victim@example.com");
        victim.setFullName("Victim User");
        victim.setPassword(passwordEncoder.encode("OriginalPass123"));
        victim.setRole("USER");
        victim = userRepository.save(victim);
    }

    @Test
    void resetPasswordBypassWithoutVerifiedOtpIsRejected() throws Exception {
        String body = """
                {
                  "email": "victim@example.com",
                  "token": "fake-token",
                  "password": "Hacked123",
                  "confirmPassword": "Hacked123"
                }
                """;
        mockMvc.perform(post("/api/auth/reset-password")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error").exists());

        User unchanged = userRepository.findByUsername("victim_user");
        assertTrue(passwordEncoder.matches("OriginalPass123", unchanged.getPassword()));
        assertFalse(passwordEncoder.matches("Hacked123", unchanged.getPassword()));
    }

    @Test
    void expiredAndBruteForcedOtpAreRejectedAndValidFlowWorksOnce() throws Exception {
        // 1. Expired OTP rejected
        victim.setResetPasswordToken(passwordEncoder.encode("123456"));
        victim.setResetTokenExpiresAt(LocalDateTime.now().minusMinutes(1));
        victim.setResetOtpAttempts(0);
        userRepository.save(victim);

        mockMvc.perform(post("/api/auth/verify-otp")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"victim@example.com\",\"otp\":\"123456\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error").exists());

        // 2. Brute force 5 wrong attempts locks OTP
        victim = userRepository.findByUsername("victim_user");
        victim.setResetPasswordToken(passwordEncoder.encode("654321"));
        victim.setResetTokenExpiresAt(LocalDateTime.now().plusMinutes(5));
        victim.setResetOtpAttempts(0);
        userRepository.save(victim);

        for (int i = 0; i < 5; i++) {
            mockMvc.perform(post("/api/auth/verify-otp")
                            .with(csrf())
                            .contentType(MediaType.APPLICATION_JSON)
                            .content("{\"email\":\"victim@example.com\",\"otp\":\"000000\"}"))
                    .andExpect(status().isBadRequest());
        }

        User locked = userRepository.findByUsername("victim_user");
        assertNull(locked.getResetPasswordToken());

        // 3. Valid OTP issues single-use token in session + DB
        locked.setResetPasswordToken(passwordEncoder.encode("777888"));
        locked.setResetTokenExpiresAt(LocalDateTime.now().plusMinutes(5));
        locked.setResetOtpAttempts(0);
        userRepository.save(locked);

        MockHttpSession session = new MockHttpSession();
        MvcResult verifyResult = mockMvc.perform(post("/api/auth/verify-otp")
                        .session(session)
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"victim@example.com\",\"otp\":\"777888\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.verified").value(true))
                .andExpect(jsonPath("$.resetToken").exists())
                .andReturn();

        String responseBody = verifyResult.getResponse().getContentAsString();
        Matcher matcher = Pattern.compile("\"resetToken\":\"([^\"]+)\"").matcher(responseBody);
        assertTrue(matcher.find());
        String resetToken = matcher.group(1);

        String resetBody = String.format(
                "{\"email\":\"victim@example.com\",\"token\":\"%s\",\"password\":\"NewStrongPass1\",\"confirmPassword\":\"NewStrongPass1\"}",
                resetToken
        );

        mockMvc.perform(post("/api/auth/reset-password")
                        .session(session)
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(resetBody))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true));

        User updated = userRepository.findByUsername("victim_user");
        assertTrue(passwordEncoder.matches("NewStrongPass1", updated.getPassword()));
        assertNull(updated.getResetVerifiedToken());

        // Replay of the same token fails
        mockMvc.perform(post("/api/auth/reset-password")
                        .session(session)
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(resetBody))
                .andExpect(status().isBadRequest());
    }

    @Test
    void duplicateEmailRegistrationIsRejected() throws Exception {
        String body = """
                {
                  "fullName": "Another User",
                  "email": "VICTIM@example.com",
                  "username": "another_user",
                  "password": "Pass1234",
                  "confirmPassword": "Pass1234"
                }
                """;
        mockMvc.perform(post("/api/auth/register")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error").exists());

        assertNull(userRepository.findByUsername("another_user"));
    }

    @Test
    void apiMutationsRequireCsrfAndAdminEndpointsEnforceRoleAndReturnJson() throws Exception {
        // Unauthenticated admin API call returns 401 JSON (not HTML redirect)
        mockMvc.perform(get("/api/admin/dashboard"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.error").exists());

        // GET mutation blocked (405)
        mockMvc.perform(get("/api/cart/items/1"))
                .andExpect(status().isMethodNotAllowed());

        // POST without CSRF blocked (403)
        mockMvc.perform(post("/api/cart/items/1"))
                .andExpect(status().isForbidden());

        // Non-admin user cannot delete admin resource
        mockMvc.perform(delete("/api/admin/products/1")
                        .with(user("victim_user").roles("USER"))
                        .with(csrf()))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.error").exists());
    }

    @Test
    void adminUploadRejectsFakeImageFile() throws Exception {
        MockMultipartFile fakeFile = new MockMultipartFile(
                "imageFile", "evil.png", "image/png", "not-an-image".getBytes(StandardCharsets.UTF_8)
        );

        mockMvc.perform(multipart("/api/admin/products")
                        .file(fakeFile)
                        .param("name", "Test Hoa")
                        .param("price", "100000")
                        .with(user("admin").roles("ADMIN"))
                        .with(csrf()))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error").exists());
    }
}
