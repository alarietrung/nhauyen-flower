package com.nhauyen.flower;

import com.nhauyen.flower.entity.Category;
import com.nhauyen.flower.entity.Order;
import com.nhauyen.flower.entity.OrderDetail;
import com.nhauyen.flower.entity.Product;
import com.nhauyen.flower.repository.CategoryRepository;
import com.nhauyen.flower.repository.OrderDetailRepository;
import com.nhauyen.flower.repository.OrderRepository;
import com.nhauyen.flower.repository.ProductRepository;
import com.nhauyen.flower.service.EmailService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.test.web.servlet.MockMvc;

import java.math.BigDecimal;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
class P1FunctionalTests {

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
    private EmailService emailService;

    private Category rosesCategory;

    @BeforeEach
    void setUp() {
        orderDetailRepository.deleteAll();
        orderRepository.deleteAll();
        productRepository.deleteAll();
        categoryRepository.deleteAll();

        rosesCategory = categoryRepository.save(new Category("Hoa Hồng"));
        for (int i = 1; i <= 15; i++) {
            productRepository.save(new Product("Hoa Hồng Đỏ " + i, new BigDecimal("250000.00"), "hoa1.png", "Mô tả " + i, rosesCategory));
        }
    }

    @Test
    void searchAndCategoryPaginationPreserveFilterParametersAndClampNegativePage() throws Exception {
        mockMvc.perform(get("/api/products").param("keyword", "Hồng").param("page", "1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.currentPage").value(1))
                .andExpect(jsonPath("$.totalPages").value(2))
                .andExpect(jsonPath("$.items.length()").value(3));

        mockMvc.perform(get("/api/products").param("categoryId", String.valueOf(rosesCategory.getId())).param("page", "-3"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.currentPage").value(0))
                .andExpect(jsonPath("$.categoryName").value("Hoa Hồng"));
    }

    @Test
    void cartRejectsNegativeQuantityAndCheckoutUsesAuthoritativeDbPrice() throws Exception {
        Product product = productRepository.findAll().get(0);
        MockHttpSession session = new MockHttpSession();

        // Empty checkout returns 400
        String validCheckoutBody = """
                {
                  "name": "Nguyen Van A",
                  "phone": "0912345678",
                  "email": "khach@example.com",
                  "address": "Trang Bom, Dong Nai",
                  "note": "Giao som"
                }
                """;

        mockMvc.perform(post("/api/orders/checkout")
                        .session(session)
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(validCheckoutBody))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error").exists());
        assertEquals(0, orderRepository.count());

        // Add product to cart
        mockMvc.perform(post("/api/cart/items/" + product.getId()).session(session).with(csrf()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalQuantity").value(1));

        // Negative quantity removes item instead of making total negative
        mockMvc.perform(put("/api/cart/items/" + product.getId())
                        .session(session)
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"quantity\":-5}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalQuantity").value(0));

        // Re-add quantity 2, then admin updates price in DB before checkout
        mockMvc.perform(post("/api/cart/items/" + product.getId()).session(session).with(csrf()));
        mockMvc.perform(put("/api/cart/items/" + product.getId())
                .session(session)
                .with(csrf())
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"quantity\":2}"));

        product.setPrice(new BigDecimal("300000.00"));
        productRepository.save(product);

        // Invalid phone fails validation
        String invalidPhoneBody = """
                {
                  "name": "Nguyen Van A",
                  "phone": "abc",
                  "address": "Trang Bom"
                }
                """;
        mockMvc.perform(post("/api/orders/checkout")
                        .session(session)
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(invalidPhoneBody))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error").exists());
        assertEquals(0, orderRepository.count());

        // Valid checkout computes total from authoritative DB price (2 * 300,000 = 600,000)
        mockMvc.perform(post("/api/orders/checkout")
                        .session(session)
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(validCheckoutBody))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.order.totalAmount").value(600000));

        List<Order> savedOrders = orderRepository.findAll();
        assertEquals(1, savedOrders.size());
        assertEquals(0, new BigDecimal("600000.00").compareTo(savedOrders.get(0).getTotalAmount()));
        assertEquals("khach@example.com", savedOrders.get(0).getCustomerEmail());
    }

    @Test
    void deletingCategoryWithProductsIsBlockedAndMissingAdminIdsReturn404() throws Exception {
        long initialProducts = productRepository.count();

        mockMvc.perform(delete("/api/admin/categories/" + rosesCategory.getId())
                        .with(user("admin").roles("ADMIN"))
                        .with(csrf()))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.error").exists());

        assertTrue(categoryRepository.existsById(rosesCategory.getId()));
        assertEquals(initialProducts, productRepository.count());

        mockMvc.perform(get("/api/admin/products/999999").with(user("admin").roles("ADMIN")))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.error").exists());

        mockMvc.perform(get("/api/admin/orders/999999").with(user("admin").roles("ADMIN")))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.error").exists());
    }

    @Test
    void emailTemplateFormatsVndAndEscapesHtml() {
        EmailService.OrderEmailSnapshot snapshot = new EmailService.OrderEmailSnapshot(
                42L,
                "<script>alert(1)</script>",
                "0912345678",
                "a@b.com",
                "Dong Nai",
                "Ghi chú",
                new BigDecimal("500000.00"),
                List.of(new EmailService.OrderLineSnapshot("Hoa Hồng", 2, new BigDecimal("250000.00")))
        );
        String html = emailService.buildOrderHtml(snapshot);
        assertTrue(html.contains("&lt;script&gt;alert(1)&lt;/script&gt;"));
        assertFalse(html.contains("<script>alert(1)</script>"));
        assertTrue(html.contains("500,000 đ"));
        assertTrue(html.contains("Hoa Hồng"));

        Order order = new Order();
        order.setId(42L);
        order.setCustomerName("<script>alert(1)</script>");
        order.setCustomerPhone("0912345678");
        order.setCustomerAddress("Dong Nai");
        order.setTotalAmount(new BigDecimal("500000.00"));
        Product p = new Product("Hoa Hồng", new BigDecimal("250000.00"), "hoa1.png", "", rosesCategory);
        order.setOrderDetails(List.of(new OrderDetail(order, p, 2, new BigDecimal("250000.00"))));
        assertDoesNotThrow(() -> emailService.sendOrderConfirmation(order));
    }
}
