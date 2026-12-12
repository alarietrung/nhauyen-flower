package com.nhauyen.flower.controller;

import com.nhauyen.flower.entity.Product;
import com.nhauyen.flower.service.CategoryService;
import com.nhauyen.flower.service.ProductService;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.data.domain.Page;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestParam;

@Controller
public class HomeController {

    private final ProductService productService;
    private final CategoryService categoryService;

    public HomeController(ProductService productService, CategoryService categoryService) {
        this.productService = productService;
        this.categoryService = categoryService;
    }

    @GetMapping("/")
    public String home(Model model, @RequestParam(defaultValue = "0") int page) {
        Page<Product> productPage = productService.getActiveCatalog(page);
        populateCatalogModel(model, productPage);
        return "index";
    }

    @GetMapping("/search")
    public String search(@RequestParam(value = "keyword", defaultValue = "") String keyword,
                         @RequestParam(defaultValue = "0") int page,
                         Model model) {
        String trimmedKeyword = keyword != null ? keyword.trim() : "";
        Page<Product> productPage = productService.searchActiveCatalog(trimmedKeyword, page);
        populateCatalogModel(model, productPage);
        model.addAttribute("keyword", trimmedKeyword);
        return "index";
    }

    @GetMapping("/category/{id}")
    public String filterByCategory(@PathVariable("id") Long id,
                                   @RequestParam(defaultValue = "0") int page,
                                   Model model) {
        Page<Product> productPage = productService.getActiveCatalogByCategory(id, page);
        populateCatalogModel(model, productPage);
        model.addAttribute("categoryId", id);
        categoryService.findById(id).ifPresent(cat -> model.addAttribute("categoryName", cat.getName()));
        return "index";
    }

    @GetMapping("/product/{id}")
    public String productDetail(@PathVariable("id") Long id, Model model, HttpServletResponse response) {
        Product product = productService.findActiveProductWithCategory(id).orElse(null);
        if (product == null) {
            response.setStatus(HttpServletResponse.SC_NOT_FOUND);
        }
        model.addAttribute("product", product);
        return "detail";
    }

    private void populateCatalogModel(Model model, Page<Product> productPage) {
        model.addAttribute("products", productPage.getContent());
        model.addAttribute("categories", categoryService.findAll());
        model.addAttribute("currentPage", productPage.getNumber());
        model.addAttribute("totalPages", productPage.getTotalPages());
    }
}
