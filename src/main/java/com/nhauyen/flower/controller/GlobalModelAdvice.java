package com.nhauyen.flower.controller;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ModelAttribute;

@ControllerAdvice
public class GlobalModelAdvice {

    @Value("${app.shop.phone:0900000000}")
    private String shopPhone;

    @ModelAttribute("shopPhone")
    public String shopPhone() {
        return shopPhone;
    }
}
