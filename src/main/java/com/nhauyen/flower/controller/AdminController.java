package com.nhauyen.flower.controller;

import com.nhauyen.flower.entity.Category;
import com.nhauyen.flower.entity.Order;
import com.nhauyen.flower.entity.Product;
import com.nhauyen.flower.repository.CategoryRepository;
import com.nhauyen.flower.repository.OrderRepository;
import com.nhauyen.flower.repository.ProductRepository;
import com.nhauyen.flower.service.ImageStorageService;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.util.List;

@Controller
@RequestMapping("/admin")
public class AdminController {

    private final ProductRepository productRepository;
    private final CategoryRepository categoryRepository;
    private final OrderRepository orderRepository;
    private final ImageStorageService imageStorageService;

    public AdminController(ProductRepository productRepository,
                           CategoryRepository categoryRepository,
                           OrderRepository orderRepository,
                           ImageStorageService imageStorageService) {
        this.productRepository = productRepository;
        this.categoryRepository = categoryRepository;
        this.orderRepository = orderRepository;
        this.imageStorageService = imageStorageService;
    }

    @GetMapping("/dashboard")
    public String dashboard(Model model) {
        long productCount = productRepository.count();
        long categoryCount = categoryRepository.count();
        long orderCount = orderRepository.count();

        List<Order> allOrders = orderRepository.findAll();
        double totalRevenue = 0;
        for (Order order : allOrders) {
            if (!"ĐÃ HỦY".equals(order.getStatus())) {
                totalRevenue += order.getTotalAmount();
            }
        }

        model.addAttribute("productCount", productCount);
        model.addAttribute("categoryCount", categoryCount);
        model.addAttribute("orderCount", orderCount);
        model.addAttribute("totalRevenue", totalRevenue);

        return "admin/dashboard";
    }

    // --- Quản lý Sản phẩm ---
    @GetMapping("/products")
    public String listProducts(Model model) {
        model.addAttribute("products", productRepository.findAll());
        return "admin/product-list";
    }

    @GetMapping("/products/new")
    public String showAddForm(Model model) {
        model.addAttribute("product", new Product());
        model.addAttribute("categories", categoryRepository.findAll());
        return "admin/product-form";
    }

    @PostMapping("/products/save")
    public String saveProduct(@ModelAttribute("product") Product product,
                              @RequestParam("imageFile") MultipartFile imageFile,
                              Model model) {
        try {
            if (imageFile != null && !imageFile.isEmpty()) {
                String storedFilename = imageStorageService.storeImage(imageFile);
                product.setImage(storedFilename);
            }
            productRepository.save(product);
            return "redirect:/admin/products";
        } catch (IllegalArgumentException | SecurityException e) {
            model.addAttribute("error", e.getMessage());
            model.addAttribute("product", product);
            model.addAttribute("categories", categoryRepository.findAll());
            return "admin/product-form";
        } catch (IOException e) {
            model.addAttribute("error", "Không thể lưu tệp hình ảnh. Vui lòng thử lại.");
            model.addAttribute("product", product);
            model.addAttribute("categories", categoryRepository.findAll());
            return "admin/product-form";
        }
    }

    @GetMapping("/products/edit/{id}")
    public String showEditForm(@PathVariable("id") Long id, Model model) {
        Product product = productRepository.findById(id).orElse(null);
        model.addAttribute("product", product);
        model.addAttribute("categories", categoryRepository.findAll());
        return "admin/product-form";
    }

    @PostMapping("/products/delete/{id}")
    public String deleteProduct(@PathVariable("id") Long id) {
        productRepository.deleteById(id);
        return "redirect:/admin/products";
    }

    // --- Quản lý Danh mục ---
    @GetMapping("/categories")
    public String listCategories(Model model) {
        model.addAttribute("categories", categoryRepository.findAll());
        return "admin/category-list";
    }

    @GetMapping("/categories/new")
    public String showAddCategoryForm(Model model) {
        model.addAttribute("category", new Category());
        return "admin/category-form";
    }

    @PostMapping("/categories/save")
    public String saveCategory(@ModelAttribute("category") Category category) {
        categoryRepository.save(category);
        return "redirect:/admin/categories";
    }

    @GetMapping("/categories/edit/{id}")
    public String showEditCategoryForm(@PathVariable("id") Long id, Model model) {
        Category category = categoryRepository.findById(id).orElse(null);
        model.addAttribute("category", category);
        return "admin/category-form";
    }

    @PostMapping("/categories/delete/{id}")
    public String deleteCategory(@PathVariable("id") Long id) {
        try {
            categoryRepository.deleteById(id);
        } catch (Exception e) {
            System.out.println("Không thể xóa danh mục đang có sản phẩm.");
        }
        return "redirect:/admin/categories";
    }

    // --- Quản lý Đơn hàng ---
    @GetMapping("/orders")
    public String listOrders(Model model) {
        model.addAttribute("orders", orderRepository.findAll(Sort.by(Sort.Direction.DESC, "id")));
        return "admin/order-list";
    }

    @GetMapping("/orders/view/{id}")
    public String viewOrder(@PathVariable("id") Long id, Model model) {
        Order order = orderRepository.findById(id).orElse(null);
        model.addAttribute("order", order);
        return "admin/order-detail";
    }

    @PostMapping("/orders/update-status/{id}")
    public String updateOrderStatus(@PathVariable("id") Long id, @RequestParam("status") String status) {
        Order order = orderRepository.findById(id).orElse(null);
        if (order != null) {
            order.setStatus(status);
            orderRepository.save(order);
        }
        return "redirect:/admin/orders/view/" + id;
    }
}
