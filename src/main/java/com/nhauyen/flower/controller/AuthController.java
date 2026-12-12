package com.nhauyen.flower.controller;

import com.nhauyen.flower.entity.User;
import com.nhauyen.flower.repository.UserRepository;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.util.StringUtils;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;

import java.util.Locale;

@Controller
public class AuthController {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;

    public AuthController(UserRepository userRepository, PasswordEncoder passwordEncoder) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
    }

    @GetMapping("/register")
    public String showRegisterForm(Model model) {
        model.addAttribute("user", new User());
        return "register";
    }

    @PostMapping("/register")
    public String registerUser(@ModelAttribute("user") User user,
                               @RequestParam("confirmPassword") String confirmPassword,
                               Model model) {

        String normalizedUsername = user.getUsername() != null ? user.getUsername().trim() : "";
        String normalizedEmail = user.getEmail() != null ? user.getEmail().trim().toLowerCase(Locale.ROOT) : "";

        if (!StringUtils.hasText(normalizedUsername)) {
            model.addAttribute("error", "Tên đăng nhập không được để trống!");
            return "register";
        }
        if (!StringUtils.hasText(normalizedEmail)) {
            model.addAttribute("error", "Email không được để trống!");
            return "register";
        }
        if (userRepository.findByUsername(normalizedUsername) != null) {
            model.addAttribute("error", "Tên đăng nhập này đã có người dùng!");
            return "register";
        }
        if (userRepository.existsByEmailIgnoreCase(normalizedEmail)) {
            model.addAttribute("error", "Email này đã được đăng ký cho một tài khoản khác!");
            return "register";
        }
        if (!StringUtils.hasText(user.getPassword()) || user.getPassword().length() < 6) {
            model.addAttribute("error", "Mật khẩu phải có ít nhất 6 ký tự!");
            return "register";
        }
        if (!user.getPassword().equals(confirmPassword)) {
            model.addAttribute("error", "Mật khẩu nhập lại không khớp!");
            return "register";
        }

        User newUser = new User();
        newUser.setUsername(normalizedUsername);
        newUser.setEmail(normalizedEmail);
        newUser.setFullName(user.getFullName() != null ? user.getFullName().trim() : "");
        newUser.setPassword(passwordEncoder.encode(user.getPassword()));
        newUser.setRole("USER");
        userRepository.save(newUser);

        return "redirect:/login?registered";
    }
}
