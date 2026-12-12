package com.nhauyen.flower.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

public final class ApiDtos {

    private ApiDtos() {}

    public record CategoryDto(Long id, String name) {}

    public record ProductDto(
            Long id,
            String name,
            BigDecimal price,
            String image,
            String description,
            boolean active,
            CategoryDto category
    ) {}

    public record PageResponse<T>(
            List<T> items,
            int currentPage,
            int totalPages,
            long totalElements
    ) {}

    public record CartItemDto(
            Long id,
            String name,
            BigDecimal price,
            int quantity,
            BigDecimal lineTotal,
            String image
    ) {}

    public record CartResponse(
            boolean success,
            String message,
            List<CartItemDto> items,
            int totalQuantity,
            BigDecimal totalAmount
    ) {}

    public record UserDto(
            String username,
            String fullName,
            String email,
            String role
    ) {}

    public record OrderItemDto(
            Long productId,
            String productName,
            String productImage,
            int quantity,
            BigDecimal price,
            BigDecimal lineTotal
    ) {}

    public record OrderDto(
            Long id,
            String customerName,
            String customerPhone,
            String customerEmail,
            String customerAddress,
            String note,
            BigDecimal totalAmount,
            String status,
            String statusLabel,
            String badgeClass,
            LocalDateTime createdAt,
            List<OrderItemDto> items
    ) {}

    public record LoginRequest(
            @NotBlank(message = "Vui lòng nhập tên đăng nhập.") String username,
            @NotBlank(message = "Vui lòng nhập mật khẩu.") String password
    ) {}

    public record ForgotPasswordRequest(
            @NotBlank(message = "Vui lòng nhập email.")
            @Email(message = "Địa chỉ email không đúng định dạng.") String email
    ) {}

    public record VerifyOtpRequest(
            @NotBlank(message = "Email không được để trống.") String email,
            @NotBlank(message = "Vui lòng nhập mã OTP.") String otp
    ) {}

    public record ResetPasswordRequest(
            @NotBlank(message = "Email không được để trống.") String email,
            @NotBlank(message = "Token xác thực không hợp lệ.") String token,
            @NotBlank(message = "Mật khẩu mới không được để trống.")
            @Size(min = 6, message = "Mật khẩu mới phải có ít nhất 6 ký tự.") String password,
            @NotBlank(message = "Vui lòng nhập lại mật khẩu.") String confirmPassword
    ) {}

    public record UpdateCartQuantityRequest(int quantity) {}

    public record UpdateOrderStatusRequest(
            @NotBlank(message = "Trạng thái không được để trống.") String status
    ) {}
}
