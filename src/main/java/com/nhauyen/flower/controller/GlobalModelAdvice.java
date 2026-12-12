package com.nhauyen.flower.controller;

import com.nhauyen.flower.service.CartService;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ModelAttribute;

@ControllerAdvice
public class GlobalModelAdvice {

    private final CartService cartService;

    @Value("${app.shop.phone:0900000000}")
    private String shopPhone;

    public GlobalModelAdvice(CartService cartService) {
        this.cartService = cartService;
    }

    @ModelAttribute("shopPhone")
    public String shopPhone() {
        return shopPhone;
    }

    @ModelAttribute("cartCount")
    public int cartCount() {
        return cartService.getTotalQuantity();
    }
}
