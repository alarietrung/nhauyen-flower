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
import org.springframework.mock.web.MockHttpSession;
import org.springframework.test.web.servlet.MockMvc;

import java.math.BigDecimal;
import java.util.List;

import static org.hamcrest.Matchers.containsString;
import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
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
        mockMvc.perform(get("/search").param("keyword", "Hồng").param("page", "0"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("/search?keyword=H%E1%BB%93ng&amp;page=1")));

        mockMvc.perform(get("/category/" + rosesCategory.getId()).param("page", "-3"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("/category/" + rosesCategory.getId() + "?page=1")));
    }

    @Test
    void cartRejectsNegativeQuantityAndCheckoutUsesAuthoritativeDbPrice() throws Exception {
        Product product = productRepository.findAll().get(0);
        MockHttpSession session = new MockHttpSession();

        // Empty checkout redirects back to cart
        mockMvc.perform(post("/checkout")
                        .session(session)
                        .with(csrf())
                        .param("name", "Nguyen Van A")
                        .param("phone", "0912345678")
                        .param("address", "123 Le Loi"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/cart"));
        assertEquals(0, orderRepository.count());

        // Add product to cart
        mockMvc.perform(post("/cart/add/" + product.getId()).session(session).with(csrf()))
                .andExpect(status().is3xxRedirection());

        // Negative quantity removes item instead of making total negative
        mockMvc.perform(post("/cart/update")
                        .session(session)
                        .with(csrf())
                        .param("id", String.valueOf(product.getId()))
                        .param("qty", "-5"))
                .andExpect(status().is3xxRedirection());

        mockMvc.perform(get("/cart").session(session))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Giỏ hàng của bạn đang trống")));

        // Re-add quantity 2, then admin updates price in DB before checkout
        mockMvc.perform(post("/cart/add/" + product.getId()).session(session).with(csrf()));
        mockMvc.perform(post("/cart/update")
                        .session(session)
                        .with(csrf())
                        .param("id", String.valueOf(product.getId()))
                        .param("qty", "2"));

        product.setPrice(new BigDecimal("300000.00"));
        productRepository.save(product);

        // Invalid phone fails validation
        mockMvc.perform(post("/checkout")
                        .session(session)
                        .with(csrf())
                        .param("name", "Nguyen Van A")
                        .param("phone", "abc")
                        .param("address", "Trang Bom"))
                .andExpect(status().isOk())
                .andExpect(view().name("checkout"))
                .andExpect(model().attributeExists("error"));
        assertEquals(0, orderRepository.count());

        // Valid checkout computes total from authoritative DB price (2 * 300,000 = 600,000)
        mockMvc.perform(post("/checkout")
                        .session(session)
                        .with(csrf())
                        .param("name", "Nguyen Van A")
                        .param("phone", "0912345678")
                        .param("email", "khach@example.com")
                        .param("address", "Trang Bom, Dong Nai")
                        .param("note", "Giao som"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/order-success"));

        List<Order> savedOrders = orderRepository.findAll();
        assertEquals(1, savedOrders.size());
        assertEquals(0, new BigDecimal("600000.00").compareTo(savedOrders.get(0).getTotalAmount()));
        assertEquals("khach@example.com", savedOrders.get(0).getCustomerEmail());
    }

    @Test
    void deletingCategoryWithProductsIsBlockedAndMissingAdminIdsRedirectGracefully() throws Exception {
        long initialProducts = productRepository.count();

        mockMvc.perform(post("/admin/categories/delete/" + rosesCategory.getId())
                        .with(user("admin").roles("ADMIN"))
                        .with(csrf()))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/admin/categories"))
                .andExpect(flash().attributeExists("error"));

        assertTrue(categoryRepository.existsById(rosesCategory.getId()));
        assertEquals(initialProducts, productRepository.count());

        mockMvc.perform(get("/admin/products/edit/999999").with(user("admin").roles("ADMIN")))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/admin/products"))
                .andExpect(flash().attributeExists("error"));

        mockMvc.perform(get("/admin/orders/view/999999").with(user("admin").roles("ADMIN")))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/admin/orders"))
                .andExpect(flash().attributeExists("error"));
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
