package com.nhauyen.flower.controller;

import com.nhauyen.flower.dto.ApiDtos.OrderDto;
import com.nhauyen.flower.dto.ApiMappers;
import com.nhauyen.flower.dto.ProfileUpdateForm;
import com.nhauyen.flower.entity.User;
import com.nhauyen.flower.service.OrderService;
import com.nhauyen.flower.service.UserService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/profile")
public class ProfileApiController {

    private final UserService userService;
    private final OrderService orderService;

    public ProfileApiController(UserService userService, OrderService orderService) {
        this.userService = userService;
        this.orderService = orderService;
    }

    @GetMapping
    public ResponseEntity<Map<String, Object>> getProfile(Authentication authentication) {
        User user = userService.findByUsername(authentication.getName());
        if (user == null) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(Map.of("error", "Phiên đăng nhập không hợp lệ."));
        }
        List<OrderDto> orders = orderService.getOrderHistoryForUser(user).stream()
                .map(o -> ApiMappers.toOrderDto(o, true))
                .toList();
        return ResponseEntity.ok(Map.of(
                "user", ApiMappers.toUserDto(user),
                "orders", orders
        ));
    }

    @PutMapping
    public ResponseEntity<Map<String, Object>> updateProfile(@Valid @RequestBody ProfileUpdateForm form,
                                                             Authentication authentication) {
        userService.updateProfile(authentication.getName(), form);
        User updated = userService.findByUsername(authentication.getName());
        return ResponseEntity.ok(Map.of(
                "success", true,
                "message", "Đã cập nhật thành công!",
                "user", ApiMappers.toUserDto(updated)
        ));
    }
}
