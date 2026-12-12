package com.nhauyen.flower.controller;

import com.nhauyen.flower.dto.ApiDtos.CartResponse;
import com.nhauyen.flower.dto.ApiDtos.UpdateCartQuantityRequest;
import com.nhauyen.flower.dto.ApiMappers;
import com.nhauyen.flower.service.CartService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/cart")
public class CartApiController {

    private final CartService cartService;

    public CartApiController(CartService cartService) {
        this.cartService = cartService;
    }

    @GetMapping
    public CartResponse viewCart() {
        return ApiMappers.toCartResponse(true, null, cartService);
    }

    @PostMapping("/items/{id}")
    public ResponseEntity<CartResponse> addItem(@PathVariable("id") Long id) {
        boolean added = cartService.add(id);
        if (!added) {
            return ResponseEntity.badRequest()
                    .body(ApiMappers.toCartResponse(false, "Sản phẩm hiện không khả dụng.", cartService));
        }
        return ResponseEntity.ok(ApiMappers.toCartResponse(true, "Đã thêm sản phẩm vào giỏ hàng!", cartService));
    }

    @PutMapping("/items/{id}")
    public CartResponse updateQuantity(@PathVariable("id") Long id,
                                       @RequestBody UpdateCartQuantityRequest req) {
        cartService.update(id, req.quantity());
        return ApiMappers.toCartResponse(true, "Đã cập nhật giỏ hàng.", cartService);
    }

    @DeleteMapping("/items/{id}")
    public CartResponse removeItem(@PathVariable("id") Long id) {
        cartService.remove(id);
        return ApiMappers.toCartResponse(true, "Đã xóa sản phẩm khỏi giỏ hàng.", cartService);
    }

    @DeleteMapping
    public CartResponse clearCart() {
        cartService.clear();
        return ApiMappers.toCartResponse(true, "Đã xóa toàn bộ giỏ hàng.", cartService);
    }
}
