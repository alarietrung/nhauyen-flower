package com.nhauyen.flower.controller;

import com.nhauyen.flower.entity.User;
import com.nhauyen.flower.repository.OrderRepository;
import com.nhauyen.flower.repository.UserRepository;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.util.StringUtils;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
public class UserController {

    private final UserRepository userRepository;
    private final OrderRepository orderRepository;

    public UserController(UserRepository userRepository, OrderRepository orderRepository) {
        this.userRepository = userRepository;
        this.orderRepository = orderRepository;
    }

    @GetMapping("/profile")
    public String showProfile(Model model) {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        String username = auth.getName();

        User user = userRepository.findByUsername(username);
        if (user == null) {
            return "redirect:/login";
        }
        model.addAttribute("user", user);
        model.addAttribute("orders", orderRepository.findByAccountUsernameOrderByIdDesc(username));

        return "profile";
    }

    @PostMapping("/profile/update")
    public String updateProfile(@ModelAttribute("user") User updatedUser, RedirectAttributes redirectAttributes) {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        User currentUser = userRepository.findByUsername(auth.getName());
        if (currentUser == null) {
            return "redirect:/login";
        }
        if (updatedUser == null || !StringUtils.hasText(updatedUser.getFullName())) {
            redirectAttributes.addFlashAttribute("error", "Họ và tên không được để trống.");
            return "redirect:/profile";
        }

        currentUser.setFullName(updatedUser.getFullName().trim());
        userRepository.save(currentUser);
        return "redirect:/profile?success";
    }
}
