package com.nhauyen.flower;

import com.nhauyen.flower.entity.Category;
import com.nhauyen.flower.entity.Product;
import com.nhauyen.flower.repository.CategoryRepository;
import com.nhauyen.flower.repository.OrderDetailRepository;
import com.nhauyen.flower.repository.OrderRepository;
import com.nhauyen.flower.repository.ProductRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.test.web.servlet.MockMvc;

import java.math.BigDecimal;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
class P2UiAndAjaxCartTests {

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

    private Product activeProduct;
    private Product inactiveProduct;

    @BeforeEach
    void setUp() {
        orderDetailRepository.deleteAll();
        orderRepository.deleteAll();
        productRepository.deleteAll();
        categoryRepository.deleteAll();

        Category cat = categoryRepository.save(new Category("Hoa Tươi"));
        activeProduct = productRepository.save(new Product("Hoa Baby Trắng", new BigDecimal("220000.00"), "hoa1.png", "Đẹp", cat));
        Product hidden = new Product("Hoa Ngừng Bán", new BigDecimal("100000.00"), "hoa2.png", "Ẩn", cat);
        hidden.setActive(false);
        inactiveProduct = productRepository.save(hidden);
    }

    @Test
    void staticAssetsAndWebpFallbackResolverServeSuccessfully() throws Exception {
        mockMvc.perform(get("/css/tailwind.css")).andExpect(status().isOk());
        mockMvc.perform(get("/css/style.css")).andExpect(status().isOk());
        mockMvc.perform(get("/js/script.js")).andExpect(status().isOk());
        mockMvc.perform(get("/images/logo.png")).andExpect(status().isOk());
        mockMvc.perform(get("/images/banner.webp")).andExpect(status().isOk());
        // Legacy DB filenames fall back seamlessly to .webp
        mockMvc.perform(get("/images/hoa1.png")).andExpect(status().isOk());
        mockMvc.perform(get("/images/hoal1..jpg")).andExpect(status().isOk());
    }

    @Test
    void storefrontUsesCompiledCssLazyLoadingAndCsrfMetaTags() throws Exception {
        mockMvc.perform(get("/"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("/css/tailwind.css")))
                .andExpect(content().string(not(containsString("cdn.tailwindcss.com"))))
                .andExpect(content().string(containsString("name=\"_csrf\"")))
                .andExpect(content().string(containsString("loading=\"lazy\"")))
                .andExpect(content().string(containsString("cart-badge-count")));
    }

    @Test
    void ajaxAddToCartReturnsUpdatedCountAndRejectsInactiveProduct() throws Exception {
        MockHttpSession session = new MockHttpSession();

        mockMvc.perform(post("/cart/add/" + activeProduct.getId())
                        .session(session)
                        .with(csrf())
                        .header("X-Requested-With", "XMLHttpRequest")
                        .accept(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.cartCount").value(1));

        mockMvc.perform(post("/cart/add/" + activeProduct.getId())
                        .session(session)
                        .with(csrf())
                        .header("X-Requested-With", "XMLHttpRequest")
                        .accept(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.cartCount").value(2));

        mockMvc.perform(post("/cart/add/" + inactiveProduct.getId())
                        .session(session)
                        .with(csrf())
                        .header("X-Requested-With", "XMLHttpRequest")
                        .accept(MediaType.APPLICATION_JSON))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.success").value(false))
                .andExpect(jsonPath("$.cartCount").value(2));
    }

    @Test
    void adminPagesRenderWithResponsiveSidebarFragment() throws Exception {
        mockMvc.perform(get("/admin/dashboard").with(user("admin").roles("ADMIN")))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("admin-sidebar-toggle")));

        mockMvc.perform(get("/admin/products").with(user("admin").roles("ADMIN")))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("admin-sidebar")));

        mockMvc.perform(get("/admin/categories").with(user("admin").roles("ADMIN")))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("admin-sidebar")));
    }
}
