package com.nhauyen.flower.controller;

import com.nhauyen.flower.dto.ProfileUpdateForm;
import com.nhauyen.flower.entity.User;
import com.nhauyen.flower.service.OrderService;
import com.nhauyen.flower.service.UserService;
import jakarta.validation.Valid;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
public class UserController {

    private final UserService userService;
    private final OrderService orderService;

    public UserController(UserService userService, OrderService orderService) {
        this.userService = userService;
        this.orderService = orderService;
    }

    @GetMapping("/profile")
    public String showProfile(Model model) {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        User user = userService.findByUsername(auth.getName());
        if (user == null) {
            return "redirect:/login";
        }
        ProfileUpdateForm profileForm = new ProfileUpdateForm();
        profileForm.setFullName(user.getFullName());

        model.addAttribute("user", user);
        model.addAttribute("profileForm", profileForm);
        model.addAttribute("orders", orderService.getOrderHistoryForUser(user));
        return "profile";
    }

    @PostMapping("/profile/update")
    public String updateProfile(@Valid @ModelAttribute("profileForm") ProfileUpdateForm form,
                                BindingResult bindingResult,
                                RedirectAttributes redirectAttributes) {
        if (bindingResult.hasErrors()) {
            redirectAttributes.addFlashAttribute("error", bindingResult.getAllErrors().get(0).getDefaultMessage());
            return "redirect:/profile";
        }
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        try {
            userService.updateProfile(auth.getName(), form);
            return "redirect:/profile?success";
        } catch (IllegalStateException e) {
            return "redirect:/login";
        }
    }
}
