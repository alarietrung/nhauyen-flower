package com.nhauyen.flower.controller;

import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;

@Controller
public class SpaForwardController {

    @GetMapping({
            "/",
            "/login",
            "/register",
            "/forgot_password",
            "/forgot-password",
            "/cart",
            "/checkout",
            "/order-success",
            "/profile",
            "/search",
            "/product/{id}",
            "/category/{id}",
            "/admin",
            "/admin/{path:[^\\.]*}",
            "/admin/{path:[^\\.]*}/{sub:[^\\.]*}",
            "/admin/{path:[^\\.]*}/{sub:[^\\.]*}/{id:[^\\.]*}",
            "/403"
    })
    public String forwardToSpa() {
        return "forward:/index.html";
    }
}
