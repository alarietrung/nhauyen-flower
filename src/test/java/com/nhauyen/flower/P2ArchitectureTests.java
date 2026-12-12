package com.nhauyen.flower;

import com.nhauyen.flower.dto.CheckoutForm;
import com.nhauyen.flower.dto.DashboardStats;
import com.nhauyen.flower.entity.*;
import com.nhauyen.flower.model.CartItem;
import com.nhauyen.flower.repository.*;
import com.nhauyen.flower.service.OrderService;
import com.nhauyen.flower.service.ProductService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.web.servlet.MockMvc;

import java.math.BigDecimal;
import java.util.List;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
class P2ArchitectureTests {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private CategoryRepository categoryRepository;

    @Autowired
    private ProductRepository productRepository;

    @Autowired
    private OrderRepository orderRepository;

    @Autowired
    private OrderDetailRepository orderDetailRepository;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @Autowired
    private ProductService productService;

    @Autowired
    private OrderService orderService;

    private Product orderedProduct;
    private Product unusedProduct;

    @BeforeEach
    void setUp() {
        orderDetailRepository.deleteAll();
        orderRepository.deleteAll();
        productRepository.deleteAll();
        categoryRepository.deleteAll();
        userRepository.findAll().stream()
                .filter(u -> !"admin".equals(u.getUsername()))
                .forEach(u -> userRepository.deleteById(u.getId()));

        User customer = new User("customer1", passwordEncoder.encode("Secret123"), "Khách Hàng Một", "USER", "cust1@example.com");
        userRepository.save(customer);

        Category category = categoryRepository.save(new Category("Hoa Sinh Nhật"));
        orderedProduct = productRepository.save(new Product("Bó Hoa Hướng Dương", new BigDecimal("450000.00"), "hoasn1.jpg", "Rực rỡ", category));
        unusedProduct = productRepository.save(new Product("Bó Hoa Tạm", new BigDecimal("150000.00"), "hoat1.jpg", "Tạm", category));

        CheckoutForm form1 = new CheckoutForm();
        form1.setName("Khách Hàng Một");
        form1.setPhone("0912345678");
        form1.setAddress("Trảng Bom");
        orderService.placeOrder(form1, List.of(new CartItem(orderedProduct.getId(), orderedProduct.getName(), orderedProduct.getPrice(), 2, orderedProduct.getImage())), "customer1");

        CheckoutForm form2 = new CheckoutForm();
        form2.setName("Khách Bị Hủy");
        form2.setPhone("0987654321");
        form2.setAddress("Biên Hòa");
        Order cancelled = orderService.placeOrder(form2, List.of(new CartItem(orderedProduct.getId(), orderedProduct.getName(), orderedProduct.getPrice(), 1, orderedProduct.getImage())), null);
        orderService.updateOrderStatus(cancelled.getId(), OrderStatus.CANCELLED.name());
    }

    @Test
    void softDeleteHidesOrderedProductFromStorefrontWhilePreservingOrderHistoryAndHardDeletesUnused() throws Exception {
        String orderedMsg = productService.deleteOrDeactivateProduct(orderedProduct.getId());
        assertTrue(orderedMsg.contains("ẩn"));

        Product deactivated = productRepository.findById(orderedProduct.getId()).orElseThrow();
        assertFalse(deactivated.isActive());

        String unusedMsg = productService.deleteOrDeactivateProduct(unusedProduct.getId());
        assertTrue(unusedMsg.contains("xóa"));
        assertFalse(productRepository.existsById(unusedProduct.getId()));

        // Storefront API hides soft-deleted product
        mockMvc.perform(get("/api/products"))
                .andExpect(status().isOk())
                .andExpect(content().string(not(containsString("Bó Hoa Hướng Dương"))));

        // Customer profile API returns historical order even with open-in-view=false
        mockMvc.perform(get("/api/profile").with(user("customer1").roles("USER")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.orders[0].totalAmount").value(900000))
                .andExpect(jsonPath("$.orders[0].items[0].productName").value("Bó Hoa Hướng Dương"));
    }

    @Test
    void dashboardStatsExcludeCancelledOrdersAndAdminFiltersOrders() throws Exception {
        DashboardStats stats = orderService.getDashboardStats();
        assertEquals(2, stats.productCount());
        assertEquals(1, stats.categoryCount());
        assertEquals(2, stats.orderCount());
        assertEquals(1, stats.pendingOrderCount());
        assertEquals(0, new BigDecimal("900000.00").compareTo(stats.totalRevenue()));

        mockMvc.perform(get("/api/admin/orders")
                        .param("status", "CANCELLED")
                        .param("keyword", "Bị Hủy")
                        .with(user("admin").roles("ADMIN")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.items.length()").value(1))
                .andExpect(jsonPath("$.items[0].customerName").value("Khách Bị Hủy"));

        Order pendingOrder = orderRepository.findAll().stream()
                .filter(o -> o.getStatus() == OrderStatus.PENDING)
                .findFirst().orElseThrow();

        mockMvc.perform(patch("/api/admin/orders/" + pendingOrder.getId() + "/status")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"status\":\"COMPLETED\"}")
                        .with(user("admin").roles("ADMIN"))
                        .with(csrf()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.order.status").value("COMPLETED"));

        assertEquals(OrderStatus.COMPLETED, orderRepository.findById(pendingOrder.getId()).orElseThrow().getStatus());
    }
}
