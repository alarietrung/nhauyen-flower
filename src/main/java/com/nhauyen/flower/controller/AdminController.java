package com.nhauyen.flower.controller;

import com.nhauyen.flower.dto.CategoryForm;
import com.nhauyen.flower.dto.DashboardStats;
import com.nhauyen.flower.dto.ProductForm;
import com.nhauyen.flower.entity.Order;
import com.nhauyen.flower.entity.OrderStatus;
import com.nhauyen.flower.entity.Product;
import com.nhauyen.flower.service.CategoryService;
import com.nhauyen.flower.service.OrderService;
import com.nhauyen.flower.service.ProductService;
import jakarta.validation.Valid;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.Page;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.io.IOException;

@Controller
@RequestMapping("/admin")
public class AdminController {

    private final ProductService productService;
    private final CategoryService categoryService;
    private final OrderService orderService;

    public AdminController(ProductService productService,
                           CategoryService categoryService,
                           OrderService orderService) {
        this.productService = productService;
        this.categoryService = categoryService;
        this.orderService = orderService;
    }

    @GetMapping("/dashboard")
    public String dashboard(Model model) {
        DashboardStats stats = orderService.getDashboardStats();
        model.addAttribute("productCount", stats.productCount());
        model.addAttribute("categoryCount", stats.categoryCount());
        model.addAttribute("orderCount", stats.orderCount());
        model.addAttribute("pendingOrderCount", stats.pendingOrderCount());
        model.addAttribute("totalRevenue", stats.totalRevenue());
        return "admin/dashboard";
    }

    // --- Quản lý Sản phẩm ---
    @GetMapping("/products")
    public String listProducts(@RequestParam(value = "keyword", defaultValue = "") String keyword,
                               @RequestParam(defaultValue = "0") int page,
                               Model model) {
        Page<Product> productPage = productService.getAdminProducts(keyword, page);
        model.addAttribute("products", productPage.getContent());
        model.addAttribute("currentPage", productPage.getNumber());
        model.addAttribute("totalPages", productPage.getTotalPages());
        model.addAttribute("totalElements", productPage.getTotalElements());
        model.addAttribute("keyword", keyword != null ? keyword.trim() : "");
        return "admin/product-list";
    }

    @GetMapping("/products/new")
    public String showAddForm(Model model) {
        model.addAttribute("product", new ProductForm());
        model.addAttribute("categories", categoryService.findAll());
        return "admin/product-form";
    }

    @PostMapping("/products/save")
    public String saveProduct(@Valid @ModelAttribute("product") ProductForm productForm,
                              BindingResult bindingResult,
                              @RequestParam(value = "imageFile", required = false) MultipartFile imageFile,
                              Model model,
                              RedirectAttributes redirectAttributes) {
        if (bindingResult.hasErrors()) {
            model.addAttribute("error", bindingResult.getAllErrors().get(0).getDefaultMessage());
            model.addAttribute("categories", categoryService.findAll());
            return "admin/product-form";
        }
        try {
            productService.saveProduct(productForm, imageFile);
            redirectAttributes.addFlashAttribute("success", "Lưu sản phẩm thành công!");
            return "redirect:/admin/products";
        } catch (IllegalArgumentException | SecurityException e) {
            model.addAttribute("error", e.getMessage());
            model.addAttribute("categories", categoryService.findAll());
            return "admin/product-form";
        } catch (IOException e) {
            model.addAttribute("error", "Không thể lưu tệp hình ảnh. Vui lòng thử lại.");
            model.addAttribute("categories", categoryService.findAll());
            return "admin/product-form";
        }
    }

    @GetMapping("/products/edit/{id}")
    public String showEditForm(@PathVariable("id") Long id, Model model, RedirectAttributes redirectAttributes) {
        ProductForm productForm = productService.getProductForm(id).orElse(null);
        if (productForm == null) {
            redirectAttributes.addFlashAttribute("error", "Không tìm thấy sản phẩm #" + id);
            return "redirect:/admin/products";
        }
        model.addAttribute("product", productForm);
        model.addAttribute("categories", categoryService.findAll());
        return "admin/product-form";
    }

    @PostMapping("/products/delete/{id}")
    public String deleteProduct(@PathVariable("id") Long id, RedirectAttributes redirectAttributes) {
        try {
            String message = productService.deleteOrDeactivateProduct(id);
            redirectAttributes.addFlashAttribute("success", message);
        } catch (IllegalArgumentException e) {
            redirectAttributes.addFlashAttribute("error", e.getMessage());
        }
        return "redirect:/admin/products";
    }

    // --- Quản lý Danh mục ---
    @GetMapping("/categories")
    public String listCategories(Model model) {
        model.addAttribute("categories", categoryService.findAll());
        return "admin/category-list";
    }

    @GetMapping("/categories/new")
    public String showAddCategoryForm(Model model) {
        model.addAttribute("category", new CategoryForm());
        return "admin/category-form";
    }

    @PostMapping("/categories/save")
    public String saveCategory(@Valid @ModelAttribute("category") CategoryForm categoryForm,
                               BindingResult bindingResult,
                               Model model,
                               RedirectAttributes redirectAttributes) {
        if (bindingResult.hasErrors()) {
            model.addAttribute("error", bindingResult.getAllErrors().get(0).getDefaultMessage());
            return "admin/category-form";
        }
        try {
            categoryService.saveCategory(categoryForm);
            redirectAttributes.addFlashAttribute("success", "Lưu danh mục thành công!");
            return "redirect:/admin/categories";
        } catch (DataIntegrityViolationException e) {
            model.addAttribute("error", "Tên danh mục này đã tồn tại.");
            return "admin/category-form";
        } catch (IllegalArgumentException e) {
            model.addAttribute("error", e.getMessage());
            return "admin/category-form";
        }
    }

    @GetMapping("/categories/edit/{id}")
    public String showEditCategoryForm(@PathVariable("id") Long id, Model model, RedirectAttributes redirectAttributes) {
        CategoryForm categoryForm = categoryService.getCategoryForm(id).orElse(null);
        if (categoryForm == null) {
            redirectAttributes.addFlashAttribute("error", "Không tìm thấy danh mục #" + id);
            return "redirect:/admin/categories";
        }
        model.addAttribute("category", categoryForm);
        return "admin/category-form";
    }

    @PostMapping("/categories/delete/{id}")
    public String deleteCategory(@PathVariable("id") Long id, RedirectAttributes redirectAttributes) {
        try {
            categoryService.deleteCategory(id);
            redirectAttributes.addFlashAttribute("success", "Đã xóa danh mục thành công.");
        } catch (IllegalArgumentException | IllegalStateException e) {
            redirectAttributes.addFlashAttribute("error", e.getMessage());
        } catch (DataIntegrityViolationException e) {
            redirectAttributes.addFlashAttribute("error", "Không thể xóa danh mục đang có sản phẩm.");
        }
        return "redirect:/admin/categories";
    }

    // --- Quản lý Đơn hàng ---
    @GetMapping("/orders")
    public String listOrders(@RequestParam(value = "status", required = false) String statusParam,
                             @RequestParam(value = "keyword", defaultValue = "") String keyword,
                             @RequestParam(defaultValue = "0") int page,
                             Model model) {
        OrderStatus filterStatus = OrderStatus.fromInput(statusParam);
        Page<Order> orderPage = orderService.getAdminOrders(filterStatus, keyword, page);
        model.addAttribute("orders", orderPage.getContent());
        model.addAttribute("currentPage", orderPage.getNumber());
        model.addAttribute("totalPages", orderPage.getTotalPages());
        model.addAttribute("totalElements", orderPage.getTotalElements());
        model.addAttribute("selectedStatus", filterStatus != null ? filterStatus.name() : "");
        model.addAttribute("keyword", keyword != null ? keyword.trim() : "");
        model.addAttribute("statuses", OrderStatus.values());
        return "admin/order-list";
    }

    @GetMapping("/orders/view/{id}")
    public String viewOrder(@PathVariable("id") Long id, Model model, RedirectAttributes redirectAttributes) {
        Order order = orderService.findDetailedById(id).orElse(null);
        if (order == null) {
            redirectAttributes.addFlashAttribute("error", "Không tìm thấy đơn hàng #" + id);
            return "redirect:/admin/orders";
        }
        model.addAttribute("order", order);
        model.addAttribute("statuses", OrderStatus.values());
        return "admin/order-detail";
    }

    @PostMapping("/orders/update-status/{id}")
    public String updateOrderStatus(@PathVariable("id") Long id,
                                    @RequestParam("status") String status,
                                    RedirectAttributes redirectAttributes) {
        try {
            orderService.updateOrderStatus(id, status);
            redirectAttributes.addFlashAttribute("success", "Đã cập nhật trạng thái đơn hàng!");
            return "redirect:/admin/orders/view/" + id;
        } catch (IllegalArgumentException e) {
            redirectAttributes.addFlashAttribute("error", e.getMessage());
            return orderService.findDetailedById(id).isPresent()
                    ? "redirect:/admin/orders/view/" + id
                    : "redirect:/admin/orders";
        }
    }
}
