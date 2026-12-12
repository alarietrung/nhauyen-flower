package com.nhauyen.flower.controller;

import com.nhauyen.flower.dto.ApiMappers;
import com.nhauyen.flower.dto.CheckoutForm;
import com.nhauyen.flower.entity.Order;
import com.nhauyen.flower.service.CartService;
import com.nhauyen.flower.service.OrderService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.authentication.AnonymousAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/api/orders")
public class OrderApiController {

    private final CartService cartService;
    private final OrderService orderService;

    public OrderApiController(CartService cartService, OrderService orderService) {
        this.cartService = cartService;
        this.orderService = orderService;
    }

    @PostMapping("/checkout")
    public ResponseEntity<Map<String, Object>> submitCheckout(@Valid @RequestBody CheckoutForm form) {
        if (cartService.getAllItems().isEmpty()) {
            return ResponseEntity.badRequest().body(Map.of("error", "Giỏ hàng của bạn đang trống."));
        }

        Order savedOrder = orderService.placeOrder(form, cartService.getAllItems(), resolveAuthenticatedUsername());
        cartService.clear();
        return ResponseEntity.status(HttpStatus.CREATED).body(Map.of(
                "success", true,
                "order", ApiMappers.toOrderDto(savedOrder, true)
        ));
    }

    private String resolveAuthenticatedUsername() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth != null && auth.isAuthenticated() && !(auth instanceof AnonymousAuthenticationToken)) {
            return auth.getName();
        }
        return null;
    }
}
