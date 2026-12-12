package com.nhauyen.flower.dto;

import com.nhauyen.flower.dto.ApiDtos.*;
import com.nhauyen.flower.entity.Category;
import com.nhauyen.flower.entity.Order;
import com.nhauyen.flower.entity.OrderDetail;
import com.nhauyen.flower.entity.Product;
import com.nhauyen.flower.entity.User;
import com.nhauyen.flower.model.CartItem;
import com.nhauyen.flower.service.CartService;
import org.springframework.data.domain.Page;

import java.math.BigDecimal;
import java.util.List;

public final class ApiMappers {

    private ApiMappers() {}

    public static CategoryDto toCategoryDto(Category category) {
        if (category == null) {
            return null;
        }
        return new CategoryDto(category.getId(), category.getName());
    }

    public static ProductDto toProductDto(Product product) {
        return new ProductDto(
                product.getId(),
                product.getName(),
                product.getPrice(),
                product.getImage(),
                product.getDescription(),
                product.isActive(),
                toCategoryDto(product.getCategory())
        );
    }

    public static <E, D> PageResponse<D> toPageResponse(Page<E> page, java.util.function.Function<E, D> mapper) {
        return new PageResponse<>(
                page.getContent().stream().map(mapper).toList(),
                page.getNumber(),
                page.getTotalPages(),
                page.getTotalElements()
        );
    }

    public static CartResponse toCartResponse(boolean success, String message, CartService cartService) {
        List<CartItemDto> items = cartService.getAllItems().stream()
                .map(ApiMappers::toCartItemDto)
                .toList();
        return new CartResponse(success, message, items, cartService.getTotalQuantity(), cartService.getAmount());
    }

    private static CartItemDto toCartItemDto(CartItem item) {
        return new CartItemDto(
                item.getId(),
                item.getName(),
                item.getPrice(),
                item.getQuantity(),
                item.getLineTotal(),
                item.getImage()
        );
    }

    public static UserDto toUserDto(User user) {
        if (user == null) {
            return null;
        }
        return new UserDto(user.getUsername(), user.getFullName(), user.getEmail(), user.getRole());
    }

    public static OrderDto toOrderDto(Order order, boolean includeItems) {
        List<OrderItemDto> items = includeItems && order.getOrderDetails() != null
                ? order.getOrderDetails().stream().map(ApiMappers::toOrderItemDto).toList()
                : List.of();
        return new OrderDto(
                order.getId(),
                order.getCustomerName(),
                order.getCustomerPhone(),
                order.getCustomerEmail(),
                order.getCustomerAddress(),
                order.getNote(),
                order.getTotalAmount(),
                order.getStatus().name(),
                order.getStatus().getLabel(),
                order.getStatus().getBadgeClass(),
                order.getCreatedAt(),
                items
        );
    }

    private static OrderItemDto toOrderItemDto(OrderDetail detail) {
        BigDecimal price = detail.getPrice() != null ? detail.getPrice() : BigDecimal.ZERO;
        BigDecimal lineTotal = price.multiply(BigDecimal.valueOf(detail.getQuantity()));
        Product product = detail.getProduct();
        return new OrderItemDto(
                product != null ? product.getId() : null,
                product != null ? product.getName() : "Sản phẩm đã xóa",
                product != null ? product.getImage() : null,
                detail.getQuantity(),
                price,
                lineTotal
        );
    }
}
