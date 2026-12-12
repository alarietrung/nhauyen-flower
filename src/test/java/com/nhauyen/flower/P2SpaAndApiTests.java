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
import org.springframework.mock.web.MockHttpSession;
import org.springframework.test.web.servlet.MockMvc;

import java.math.BigDecimal;

import static org.hamcrest.Matchers.containsString;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
class P2SpaAndApiTests {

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
    void staticAssetsWebpFallbackAndSpaForwardingWork() throws Exception {
        mockMvc.perform(get("/"))
                .andExpect(status().isOk())
                .andExpect(forwardedUrl("/index.html"));

        mockMvc.perform(get("/admin/dashboard"))
                .andExpect(status().isOk())
                .andExpect(forwardedUrl("/index.html"));

        mockMvc.perform(get("/product/" + activeProduct.getId()))
                .andExpect(status().isOk())
                .andExpect(forwardedUrl("/index.html"));

        mockMvc.perform(get("/index.html"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("<div id=\"root\"></div>")))
                .andExpect(content().string(containsString("/assets/")));

        mockMvc.perform(get("/images/logo.png")).andExpect(status().isOk());
        mockMvc.perform(get("/images/banner.webp")).andExpect(status().isOk());
        mockMvc.perform(get("/images/hoa1.png")).andExpect(status().isOk());
        mockMvc.perform(get("/images/hoal1..jpg")).andExpect(status().isOk());
    }

    @Test
    void ajaxCartEndpointsManageItemsAndRejectInactiveProduct() throws Exception {
        MockHttpSession session = new MockHttpSession();

        mockMvc.perform(post("/api/cart/items/" + activeProduct.getId())
                        .session(session)
                        .with(csrf()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.totalQuantity").value(1));

        mockMvc.perform(post("/api/cart/items/" + activeProduct.getId())
                        .session(session)
                        .with(csrf()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalQuantity").value(2));

        mockMvc.perform(post("/api/cart/items/" + inactiveProduct.getId())
                        .session(session)
                        .with(csrf()))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.success").value(false))
                .andExpect(jsonPath("$.totalQuantity").value(2));
    }
}
