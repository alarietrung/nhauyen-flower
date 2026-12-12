package com.nhauyen.flower.controller;

import com.nhauyen.flower.entity.Category;
import com.nhauyen.flower.entity.Order;
import com.nhauyen.flower.entity.Product;
import com.nhauyen.flower.repository.CategoryRepository;
import com.nhauyen.flower.repository.OrderDetailRepository;
import com.nhauyen.flower.repository.OrderRepository;
import com.nhauyen.flower.repository.ProductRepository;
import com.nhauyen.flower.service.ImageStorageService;
import jakarta.validation.Valid;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.io.IOException;
import java.util.List;
import java.util.Set;

@Controller
@RequestMapping("/admin")
public class AdminController {

    private static final Set<String> ALLOWED_ORDER_STATUSES = Set.of(
            "CHỜ DUYỆT", "ĐANG GIAO", "HOÀN THÀNH", "ĐÃ HỦY"
    );

    private final ProductRepository productRepository;
    private final CategoryRepository categoryRepository;
    private final OrderRepository orderRepository;
    private final OrderDetailRepository orderDetailRepository;
    private final ImageStorageService imageStorageService;

    public AdminController(ProductRepository productRepository,
                           CategoryRepository categoryRepository,
                           OrderRepository orderRepository,
                           OrderDetailRepository orderDetailRepository,
                           ImageStorageService imageStorageService) {
        this.productRepository = productRepository;
        this.categoryRepository = categoryRepository;
        this.orderRepository = orderRepository;
        this.orderDetailRepository = orderDetailRepository;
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
    public String saveProduct(@Valid @ModelAttribute("product") Product product,
                              BindingResult bindingResult,
                              @RequestParam(value = "imageFile", required = false) MultipartFile imageFile,
                              Model model,
                              RedirectAttributes redirectAttributes) {
        if (bindingResult.hasErrors()) {
            model.addAttribute("error", bindingResult.getAllErrors().get(0).getDefaultMessage());
            model.addAttribute("categories", categoryRepository.findAll());
            return "admin/product-form";
        }
        try {
            if (imageFile != null && !imageFile.isEmpty()) {
                String storedFilename = imageStorageService.storeImage(imageFile);
                product.setImage(storedFilename);
            }
            productRepository.save(product);
            redirectAttributes.addFlashAttribute("success", "Lưu sản phẩm thành công!");
            return "redirect:/admin/products";
        } catch (IllegalArgumentException | SecurityException e) {
            model.addAttribute("error", e.getMessage());
            model.addAttribute("categories", categoryRepository.findAll());
            return "admin/product-form";
        } catch (IOException e) {
            model.addAttribute("error", "Không thể lưu tệp hình ảnh. Vui lòng thử lại.");
            model.addAttribute("categories", categoryRepository.findAll());
            return "admin/product-form";
        }
    }

    @GetMapping("/products/edit/{id}")
    public String showEditForm(@PathVariable("id") Long id, Model model, RedirectAttributes redirectAttributes) {
        Product product = productRepository.findById(id).orElse(null);
        if (product == null) {
            redirectAttributes.addFlashAttribute("error", "Không tìm thấy sản phẩm #" + id);
            return "redirect:/admin/products";
        }
        model.addAttribute("product", product);
        model.addAttribute("categories", categoryRepository.findAll());
        return "admin/product-form";
    }

    @PostMapping("/products/delete/{id}")
    public String deleteProduct(@PathVariable("id") Long id, RedirectAttributes redirectAttributes) {
        if (!productRepository.existsById(id)) {
            redirectAttributes.addFlashAttribute("error", "Sản phẩm #" + id + " không tồn tại.");
            return "redirect:/admin/products";
        }
        if (orderDetailRepository.existsByProductId(id)) {
            redirectAttributes.addFlashAttribute("error", "Không thể xóa sản phẩm đã có trong đơn hàng.");
            return "redirect:/admin/products";
        }
        try {
            productRepository.deleteById(id);
            redirectAttributes.addFlashAttribute("success", "Đã xóa sản phẩm thành công.");
        } catch (DataIntegrityViolationException e) {
            redirectAttributes.addFlashAttribute("error", "Không thể xóa sản phẩm đang được sử dụng.");
        }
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
    public String saveCategory(@Valid @ModelAttribute("category") Category category,
                               BindingResult bindingResult,
                               Model model,
                               RedirectAttributes redirectAttributes) {
        if (bindingResult.hasErrors()) {
            model.addAttribute("error", bindingResult.getAllErrors().get(0).getDefaultMessage());
            return "admin/category-form";
        }
        try {
            category.setName(category.getName().trim());
            categoryRepository.save(category);
            redirectAttributes.addFlashAttribute("success", "Lưu danh mục thành công!");
            return "redirect:/admin/categories";
        } catch (DataIntegrityViolationException e) {
            model.addAttribute("error", "Tên danh mục này đã tồn tại.");
            return "admin/category-form";
        }
    }

    @GetMapping("/categories/edit/{id}")
    public String showEditCategoryForm(@PathVariable("id") Long id, Model model, RedirectAttributes redirectAttributes) {
        Category category = categoryRepository.findById(id).orElse(null);
        if (category == null) {
            redirectAttributes.addFlashAttribute("error", "Không tìm thấy danh mục #" + id);
            return "redirect:/admin/categories";
        }
        model.addAttribute("category", category);
        return "admin/category-form";
    }

    @PostMapping("/categories/delete/{id}")
    public String deleteCategory(@PathVariable("id") Long id, RedirectAttributes redirectAttributes) {
        if (!categoryRepository.existsById(id)) {
            redirectAttributes.addFlashAttribute("error", "Danh mục #" + id + " không tồn tại.");
            return "redirect:/admin/categories";
        }
        if (productRepository.countByCategoryId(id) > 0) {
            redirectAttributes.addFlashAttribute("error", "Không thể xóa danh mục đang có sản phẩm.");
            return "redirect:/admin/categories";
        }
        try {
            categoryRepository.deleteById(id);
            redirectAttributes.addFlashAttribute("success", "Đã xóa danh mục thành công.");
        } catch (DataIntegrityViolationException e) {
            redirectAttributes.addFlashAttribute("error", "Không thể xóa danh mục đang có sản phẩm.");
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
    public String viewOrder(@PathVariable("id") Long id, Model model, RedirectAttributes redirectAttributes) {
        Order order = orderRepository.findById(id).orElse(null);
        if (order == null) {
            redirectAttributes.addFlashAttribute("error", "Không tìm thấy đơn hàng #" + id);
            return "redirect:/admin/orders";
        }
        model.addAttribute("order", order);
        return "admin/order-detail";
    }

    @PostMapping("/orders/update-status/{id}")
    public String updateOrderStatus(@PathVariable("id") Long id,
                                    @RequestParam("status") String status,
                                    RedirectAttributes redirectAttributes) {
        Order order = orderRepository.findById(id).orElse(null);
        if (order == null) {
            redirectAttributes.addFlashAttribute("error", "Không tìm thấy đơn hàng #" + id);
            return "redirect:/admin/orders";
        }
        if (!ALLOWED_ORDER_STATUSES.contains(status)) {
            redirectAttributes.addFlashAttribute("error", "Trạng thái đơn hàng không hợp lệ.");
            return "redirect:/admin/orders/view/" + id;
        }
        order.setStatus(status);
        orderRepository.save(order);
        redirectAttributes.addFlashAttribute("success", "Đã cập nhật trạng thái đơn hàng!");
        return "redirect:/admin/orders/view/" + id;
    }
}
