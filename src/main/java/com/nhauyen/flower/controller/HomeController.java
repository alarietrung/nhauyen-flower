package com.nhauyen.flower.controller;

import com.nhauyen.flower.entity.Product;
import com.nhauyen.flower.repository.CategoryRepository;
import com.nhauyen.flower.repository.ProductRepository;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.util.StringUtils;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestParam;

@Controller
public class HomeController {

    private static final int PAGE_SIZE = 12;

    private final ProductRepository productRepository;
    private final CategoryRepository categoryRepository;

    public HomeController(ProductRepository productRepository, CategoryRepository categoryRepository) {
        this.productRepository = productRepository;
        this.categoryRepository = categoryRepository;
    }

    @GetMapping("/")
    public String home(Model model, @RequestParam(defaultValue = "0") int page) {
        int safePage = Math.max(page, 0);
        Pageable pageable = PageRequest.of(safePage, PAGE_SIZE);
        Page<Product> productPage = productRepository.findAll(pageable);

        if (productPage.getTotalPages() > 0 && safePage >= productPage.getTotalPages()) {
            safePage = productPage.getTotalPages() - 1;
            productPage = productRepository.findAll(PageRequest.of(safePage, PAGE_SIZE));
        }

        populateCatalogModel(model, productPage, safePage);
        return "index";
    }

    @GetMapping("/search")
    public String search(@RequestParam(value = "keyword", defaultValue = "") String keyword,
                         @RequestParam(defaultValue = "0") int page,
                         Model model) {
        String trimmedKeyword = keyword != null ? keyword.trim() : "";
        int safePage = Math.max(page, 0);
        Pageable pageable = PageRequest.of(safePage, PAGE_SIZE);

        Page<Product> productPage = StringUtils.hasText(trimmedKeyword)
                ? productRepository.findByNameContainingIgnoreCase(trimmedKeyword, pageable)
                : productRepository.findAll(pageable);

        if (productPage.getTotalPages() > 0 && safePage >= productPage.getTotalPages()) {
            safePage = productPage.getTotalPages() - 1;
            Pageable adjusted = PageRequest.of(safePage, PAGE_SIZE);
            productPage = StringUtils.hasText(trimmedKeyword)
                    ? productRepository.findByNameContainingIgnoreCase(trimmedKeyword, adjusted)
                    : productRepository.findAll(adjusted);
        }

        populateCatalogModel(model, productPage, safePage);
        model.addAttribute("keyword", trimmedKeyword);
        return "index";
    }

    @GetMapping("/category/{id}")
    public String filterByCategory(@PathVariable("id") Long id,
                                   @RequestParam(defaultValue = "0") int page,
                                   Model model) {
        int safePage = Math.max(page, 0);
        Pageable pageable = PageRequest.of(safePage, PAGE_SIZE);
        Page<Product> productPage = productRepository.findByCategoryId(id, pageable);

        if (productPage.getTotalPages() > 0 && safePage >= productPage.getTotalPages()) {
            safePage = productPage.getTotalPages() - 1;
            productPage = productRepository.findByCategoryId(id, PageRequest.of(safePage, PAGE_SIZE));
        }

        populateCatalogModel(model, productPage, safePage);
        model.addAttribute("categoryId", id);
        categoryRepository.findById(id).ifPresent(cat -> model.addAttribute("categoryName", cat.getName()));
        return "index";
    }

    @GetMapping("/product/{id}")
    public String productDetail(@PathVariable("id") Long id, Model model, HttpServletResponse response) {
        Product product = productRepository.findById(id).orElse(null);
        if (product == null) {
            response.setStatus(HttpServletResponse.SC_NOT_FOUND);
        }
        model.addAttribute("product", product);
        return "detail";
    }

    private void populateCatalogModel(Model model, Page<Product> productPage, int currentPage) {
        model.addAttribute("products", productPage.getContent());
        model.addAttribute("categories", categoryRepository.findAll());
        model.addAttribute("currentPage", currentPage);
        model.addAttribute("totalPages", productPage.getTotalPages());
    }
}
