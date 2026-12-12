package com.nhauyen.flower.controller;

import com.nhauyen.flower.dto.ApiDtos.CategoryDto;
import com.nhauyen.flower.dto.ApiDtos.PageResponse;
import com.nhauyen.flower.dto.ApiDtos.ProductDto;
import com.nhauyen.flower.dto.ApiMappers;
import com.nhauyen.flower.entity.Product;
import com.nhauyen.flower.service.CategoryService;
import com.nhauyen.flower.service.ProductService;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.domain.Page;
import org.springframework.http.ResponseEntity;
import org.springframework.util.StringUtils;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api")
public class CatalogApiController {

    private final ProductService productService;
    private final CategoryService categoryService;

    @Value("${app.shop.phone:0900000000}")
    private String shopPhone;

    public CatalogApiController(ProductService productService, CategoryService categoryService) {
        this.productService = productService;
        this.categoryService = categoryService;
    }

    @GetMapping("/config")
    public Map<String, String> config() {
        return Map.of("shopPhone", shopPhone);
    }

    @GetMapping("/categories")
    public List<CategoryDto> listCategories() {
        return categoryService.findAll().stream()
                .map(ApiMappers::toCategoryDto)
                .toList();
    }

    @GetMapping("/products")
    public Map<String, Object> listProducts(
            @RequestParam(value = "keyword", required = false) String keyword,
            @RequestParam(value = "categoryId", required = false) Long categoryId,
            @RequestParam(defaultValue = "0") int page) {

        Page<Product> productPage;
        String categoryName = null;
        if (StringUtils.hasText(keyword)) {
            productPage = productService.searchActiveCatalog(keyword, page);
        } else if (categoryId != null) {
            productPage = productService.getActiveCatalogByCategory(categoryId, page);
            categoryName = categoryService.findById(categoryId).map(c -> c.getName()).orElse(null);
        } else {
            productPage = productService.getActiveCatalog(page);
        }

        PageResponse<ProductDto> pageDto = ApiMappers.toPageResponse(productPage, ApiMappers::toProductDto);
        return Map.of(
                "items", pageDto.items(),
                "currentPage", pageDto.currentPage(),
                "totalPages", pageDto.totalPages(),
                "totalElements", pageDto.totalElements(),
                "categoryName", categoryName != null ? categoryName : ""
        );
    }

    @GetMapping("/products/{id}")
    public ResponseEntity<?> getProduct(@PathVariable("id") Long id) {
        return productService.findActiveProductWithCategory(id)
                .<ResponseEntity<?>>map(p -> ResponseEntity.ok(ApiMappers.toProductDto(p)))
                .orElseGet(() -> ResponseEntity.status(404).body(Map.of("error", "Không tìm thấy sản phẩm.")));
    }
}
