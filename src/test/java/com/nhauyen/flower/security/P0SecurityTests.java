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
import org.springframework.mock.web.MockHttpSession;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;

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
        mockMvc.perform(post("/reset_password")
                        .with(csrf())
                        .param("email", "victim@example.com")
                        .param("password", "Hacked123")
                        .param("confirmPassword", "Hacked123"))
                .andExpect(status().isOk())
                .andExpect(view().name("forgot_password"))
                .andExpect(model().attributeExists("error"));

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

        mockMvc.perform(post("/verify_otp")
                        .with(csrf())
                        .param("email", "victim@example.com")
                        .param("otp", "123456"))
                .andExpect(status().isOk())
                .andExpect(view().name("verify_otp"))
                .andExpect(model().attributeExists("error"));

        // 2. Brute force 5 wrong attempts locks OTP
        victim = userRepository.findByUsername("victim_user");
        victim.setResetPasswordToken(passwordEncoder.encode("654321"));
        victim.setResetTokenExpiresAt(LocalDateTime.now().plusMinutes(5));
        victim.setResetOtpAttempts(0);
        userRepository.save(victim);

        for (int i = 0; i < 5; i++) {
            mockMvc.perform(post("/verify_otp")
                            .with(csrf())
                            .param("email", "victim@example.com")
                            .param("otp", "000000"))
                    .andExpect(status().isOk())
                    .andExpect(view().name("verify_otp"));
        }

        User locked = userRepository.findByUsername("victim_user");
        assertNull(locked.getResetPasswordToken());

        // 3. Valid OTP issues single-use token in session + DB
        locked.setResetPasswordToken(passwordEncoder.encode("777888"));
        locked.setResetTokenExpiresAt(LocalDateTime.now().plusMinutes(5));
        locked.setResetOtpAttempts(0);
        userRepository.save(locked);

        MockHttpSession session = new MockHttpSession();
        MvcResult verifyResult = mockMvc.perform(post("/verify_otp")
                        .session(session)
                        .with(csrf())
                        .param("email", "victim@example.com")
                        .param("otp", "777888"))
                .andExpect(status().isOk())
                .andExpect(view().name("reset_password_form"))
                .andExpect(model().attributeExists("resetToken"))
                .andReturn();

        String resetToken = (String) verifyResult.getModelAndView().getModel().get("resetToken");
        assertNotNull(resetToken);

        mockMvc.perform(post("/reset_password")
                        .session(session)
                        .with(csrf())
                        .param("email", "victim@example.com")
                        .param("token", resetToken)
                        .param("password", "NewStrongPass1")
                        .param("confirmPassword", "NewStrongPass1"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/login?reset_success"));

        User updated = userRepository.findByUsername("victim_user");
        assertTrue(passwordEncoder.matches("NewStrongPass1", updated.getPassword()));
        assertNull(updated.getResetVerifiedToken());

        // Replay of the same token fails
        mockMvc.perform(post("/reset_password")
                        .session(session)
                        .with(csrf())
                        .param("email", "victim@example.com")
                        .param("token", resetToken)
                        .param("password", "AnotherPass1")
                        .param("confirmPassword", "AnotherPass1"))
                .andExpect(status().isOk())
                .andExpect(view().name("forgot_password"));
    }

    @Test
    void duplicateEmailRegistrationIsRejected() throws Exception {
        mockMvc.perform(post("/register")
                        .with(csrf())
                        .param("fullName", "Another User")
                        .param("email", "VICTIM@example.com")
                        .param("username", "another_user")
                        .param("password", "Pass1234")
                        .param("confirmPassword", "Pass1234"))
                .andExpect(status().isOk())
                .andExpect(view().name("register"))
                .andExpect(model().attributeExists("error"));

        assertNull(userRepository.findByUsername("another_user"));
    }

    @Test
    void stateChangingEndpointsRejectGetAndRequireCsrfAndAdminRole() throws Exception {
        // GET mutations blocked (405)
        mockMvc.perform(get("/cart/add/1"))
                .andExpect(status().isMethodNotAllowed());

        mockMvc.perform(get("/admin/products/delete/1").with(user("admin").roles("ADMIN")))
                .andExpect(status().isMethodNotAllowed());

        // POST without CSRF blocked (403)
        mockMvc.perform(post("/cart/add/1"))
                .andExpect(status().isForbidden());

        // POST with CSRF succeeds
        mockMvc.perform(post("/cart/add/1").with(csrf()))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/cart"));

        // Non-admin user cannot delete admin resource
        mockMvc.perform(post("/admin/products/delete/1")
                        .with(user("victim_user").roles("USER"))
                        .with(csrf()))
                .andExpect(status().isForbidden());
    }

    @Test
    void adminUploadRejectsFakeImageFile() throws Exception {
        MockMultipartFile fakeFile = new MockMultipartFile(
                "imageFile", "evil.png", "image/png", "not-an-image".getBytes(StandardCharsets.UTF_8)
        );

        mockMvc.perform(multipart("/admin/products/save")
                        .file(fakeFile)
                        .param("name", "Test Hoa")
                        .param("price", "100000")
                        .with(user("admin").roles("ADMIN"))
                        .with(csrf()))
                .andExpect(status().isOk())
                .andExpect(view().name("admin/product-form"))
                .andExpect(model().attributeExists("error"));
    }
}
