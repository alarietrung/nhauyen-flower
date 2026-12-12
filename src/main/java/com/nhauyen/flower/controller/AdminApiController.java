package com.nhauyen.flower.controller;

import com.nhauyen.flower.dto.ApiDtos.*;
import com.nhauyen.flower.dto.ApiMappers;
import com.nhauyen.flower.dto.CategoryForm;
import com.nhauyen.flower.dto.DashboardStats;
import com.nhauyen.flower.dto.ProductForm;
import com.nhauyen.flower.entity.Category;
import com.nhauyen.flower.entity.Order;
import com.nhauyen.flower.entity.OrderStatus;
import com.nhauyen.flower.entity.Product;
import com.nhauyen.flower.service.CategoryService;
import com.nhauyen.flower.service.OrderService;
import com.nhauyen.flower.service.ProductService;
import jakarta.validation.Valid;
import org.springframework.data.domain.Page;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.util.Arrays;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/admin")
public class AdminApiController {

    private final ProductService productService;
    private final CategoryService categoryService;
    private final OrderService orderService;

    public AdminApiController(ProductService productService,
                              CategoryService categoryService,
                              OrderService orderService) {
        this.productService = productService;
        this.categoryService = categoryService;
        this.orderService = orderService;
    }

    @GetMapping("/dashboard")
    public DashboardStats dashboard() {
        return orderService.getDashboardStats();
    }

    // --- Sản phẩm ---
    @GetMapping("/products")
    public PageResponse<ProductDto> listProducts(@RequestParam(value = "keyword", defaultValue = "") String keyword,
                                                 @RequestParam(defaultValue = "0") int page) {
        Page<Product> productPage = productService.getAdminProducts(keyword, page);
        return ApiMappers.toPageResponse(productPage, ApiMappers::toProductDto);
    }

    @GetMapping("/products/{id}")
    public ResponseEntity<?> getProduct(@PathVariable("id") Long id) {
        return productService.getProductForm(id)
                .<ResponseEntity<?>>map(ResponseEntity::ok)
                .orElseGet(() -> ResponseEntity.status(404).body(Map.of("error", "Không tìm thấy sản phẩm #" + id)));
    }

    @PostMapping(value = "/products", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<?> saveProduct(@Valid @ModelAttribute ProductForm form,
                                         @RequestParam(value = "imageFile", required = false) MultipartFile imageFile) throws IOException {
        Product saved = productService.saveProduct(form, imageFile);
        return ResponseEntity.ok(Map.of(
                "success", true,
                "message", "Lưu sản phẩm thành công!",
                "product", ApiMappers.toProductDto(saved)
        ));
    }

    @DeleteMapping("/products/{id}")
    public Map<String, Object> deleteProduct(@PathVariable("id") Long id) {
        String message = productService.deleteOrDeactivateProduct(id);
        return Map.of("success", true, "message", message);
    }

    // --- Danh mục ---
    @GetMapping("/categories")
    public List<CategoryDto> listCategories() {
        return categoryService.findAll().stream()
                .map(ApiMappers::toCategoryDto)
                .toList();
    }

    @PostMapping("/categories")
    public ResponseEntity<Map<String, Object>> saveCategory(@Valid @RequestBody CategoryForm form) {
        Category saved = categoryService.saveCategory(form);
        return ResponseEntity.ok(Map.of(
                "success", true,
                "message", "Lưu danh mục thành công!",
                "category", ApiMappers.toCategoryDto(saved)
        ));
    }

    @DeleteMapping("/categories/{id}")
    public Map<String, Object> deleteCategory(@PathVariable("id") Long id) {
        categoryService.deleteCategory(id);
        return Map.of("success", true, "message", "Đã xóa danh mục thành công.");
    }

    // --- Đơn hàng ---
    @GetMapping("/orders")
    public Map<String, Object> listOrders(@RequestParam(value = "status", required = false) String statusParam,
                                          @RequestParam(value = "keyword", defaultValue = "") String keyword,
                                          @RequestParam(defaultValue = "0") int page) {
        OrderStatus filterStatus = OrderStatus.fromInput(statusParam);
        Page<Order> orderPage = orderService.getAdminOrders(filterStatus, keyword, page);
        PageResponse<OrderDto> pageDto = ApiMappers.toPageResponse(orderPage, o -> ApiMappers.toOrderDto(o, false));

        List<Map<String, String>> statuses = Arrays.stream(OrderStatus.values())
                .map(st -> Map.of("name", st.name(), "label", st.getLabel(), "badgeClass", st.getBadgeClass()))
                .toList();

        return Map.of(
                "items", pageDto.items(),
                "currentPage", pageDto.currentPage(),
                "totalPages", pageDto.totalPages(),
                "totalElements", pageDto.totalElements(),
                "statuses", statuses
        );
    }

    @GetMapping("/orders/{id}")
    public ResponseEntity<?> viewOrder(@PathVariable("id") Long id) {
        Order order = orderService.findDetailedById(id).orElse(null);
        if (order == null) {
            return ResponseEntity.status(404).body(Map.of("error", "Không tìm thấy đơn hàng #" + id));
        }
        List<Map<String, String>> statuses = Arrays.stream(OrderStatus.values())
                .map(st -> Map.of("name", st.name(), "label", st.getLabel(), "badgeClass", st.getBadgeClass()))
                .toList();
        return ResponseEntity.ok(Map.of(
                "order", ApiMappers.toOrderDto(order, true),
                "statuses", statuses
        ));
    }

    @PatchMapping("/orders/{id}/status")
    public Map<String, Object> updateOrderStatus(@PathVariable("id") Long id,
                                                 @Valid @RequestBody UpdateOrderStatusRequest req) {
        orderService.updateOrderStatus(id, req.status());
        Order updated = orderService.findDetailedById(id).orElseThrow();
        return Map.of(
                "success", true,
                "message", "Đã cập nhật trạng thái đơn hàng!",
                "order", ApiMappers.toOrderDto(updated, true)
        );
    }
}
