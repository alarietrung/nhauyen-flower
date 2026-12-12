package com.nhauyen.flower.controller;

import com.nhauyen.flower.dto.CheckoutForm;
import com.nhauyen.flower.entity.User;
import com.nhauyen.flower.service.CartService;
import com.nhauyen.flower.service.OrderService;
import com.nhauyen.flower.service.UserService;
import jakarta.validation.Valid;
import org.springframework.security.authentication.AnonymousAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PostMapping;

@Controller
public class OrderController {

    private final CartService cartService;
    private final OrderService orderService;
    private final UserService userService;

    public OrderController(CartService cartService, OrderService orderService, UserService userService) {
        this.cartService = cartService;
        this.orderService = orderService;
        this.userService = userService;
    }

    @GetMapping("/checkout")
    public String checkout(Model model) {
        if (cartService.getAllItems().isEmpty()) {
            return "redirect:/cart";
        }

        CheckoutForm form = new CheckoutForm();
        String username = resolveAuthenticatedUsername();
        if (username != null) {
            User currentUser = userService.findByUsername(username);
            if (currentUser != null) {
                form.setName(currentUser.getFullName());
                form.setEmail(currentUser.getEmail());
            }
        }
        model.addAttribute("checkoutForm", form);
        model.addAttribute("items", cartService.getAllItems());
        model.addAttribute("total", cartService.getAmount());
        return "checkout";
    }

    @PostMapping("/checkout")
    public String submitCheckout(@Valid @ModelAttribute("checkoutForm") CheckoutForm form,
                                 BindingResult bindingResult,
                                 Model model) {
        if (cartService.getAllItems().isEmpty()) {
            return "redirect:/cart";
        }

        if (bindingResult.hasErrors()) {
            model.addAttribute("error", bindingResult.getAllErrors().get(0).getDefaultMessage());
            model.addAttribute("items", cartService.getAllItems());
            model.addAttribute("total", cartService.getAmount());
            return "checkout";
        }

        try {
            orderService.placeOrder(form, cartService.getAllItems(), resolveAuthenticatedUsername());
            cartService.clear();
            return "redirect:/order-success";
        } catch (IllegalArgumentException | IllegalStateException e) {
            model.addAttribute("error", e.getMessage());
            model.addAttribute("items", cartService.getAllItems());
            model.addAttribute("total", cartService.getAmount());
            return "checkout";
        }
    }

    @GetMapping("/order-success")
    public String orderSuccess() {
        return "order-success";
    }

    private String resolveAuthenticatedUsername() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth != null && auth.isAuthenticated() && !(auth instanceof AnonymousAuthenticationToken)) {
            return auth.getName();
        }
        return null;
    }
}
