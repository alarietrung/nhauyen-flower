package com.nhauyen.flower.service;

import com.nhauyen.flower.dto.CheckoutForm;
import com.nhauyen.flower.dto.DashboardStats;
import com.nhauyen.flower.entity.Order;
import com.nhauyen.flower.entity.OrderDetail;
import com.nhauyen.flower.entity.OrderStatus;
import com.nhauyen.flower.entity.Product;
import com.nhauyen.flower.entity.User;
import com.nhauyen.flower.model.CartItem;
import com.nhauyen.flower.repository.CategoryRepository;
import com.nhauyen.flower.repository.OrderRepository;
import com.nhauyen.flower.repository.ProductRepository;
import com.nhauyen.flower.repository.UserRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Optional;

@Service
public class OrderService {

    public static final int ADMIN_PAGE_SIZE = 10;

    private final OrderRepository orderRepository;
    private final ProductRepository productRepository;
    private final CategoryRepository categoryRepository;
    private final UserRepository userRepository;
    private final EmailService emailService;

    public OrderService(OrderRepository orderRepository,
                        ProductRepository productRepository,
                        CategoryRepository categoryRepository,
                        UserRepository userRepository,
                        EmailService emailService) {
        this.orderRepository = orderRepository;
        this.productRepository = productRepository;
        this.categoryRepository = categoryRepository;
        this.userRepository = userRepository;
        this.emailService = emailService;
    }

    @Transactional(readOnly = true)
    public DashboardStats getDashboardStats() {
        long activeProducts = productRepository.countByActiveTrue();
        long categories = categoryRepository.count();
        long totalOrders = orderRepository.count();
        long pendingOrders = orderRepository.countByStatus(OrderStatus.PENDING);
        BigDecimal totalRevenue = orderRepository.sumRevenueExcludingStatus(OrderStatus.CANCELLED);
        return new DashboardStats(activeProducts, categories, totalOrders, pendingOrders, totalRevenue);
    }

    @Transactional(readOnly = true)
    public Page<Order> getAdminOrders(OrderStatus status, String keyword, int page) {
        int safePage = Math.max(page, 0);
        String trimmedKeyword = keyword != null ? keyword.trim() : "";
        return orderRepository.searchOrders(status, trimmedKeyword,
                PageRequest.of(safePage, ADMIN_PAGE_SIZE, Sort.by(Sort.Direction.DESC, "id")));
    }

    @Transactional(readOnly = true)
    public Optional<Order> findDetailedById(Long id) {
        return orderRepository.findDetailedById(id);
    }

    @Transactional(readOnly = true)
    public List<Order> getOrderHistoryForUser(User user) {
        if (user == null) {
            return List.of();
        }
        return orderRepository.findUserOrderHistory(user.getId(), user.getUsername());
    }

    @Transactional
    public Order placeOrder(CheckoutForm form, Collection<CartItem> cartItems, String authenticatedUsername) {
        if (cartItems == null || cartItems.isEmpty()) {
            throw new IllegalStateException("Giỏ hàng của bạn đang trống.");
        }

        Order order = new Order();
        order.setCustomerName(form.getName().trim());
        order.setCustomerPhone(form.getPhone().trim().replaceAll("\\s+", ""));
        order.setCustomerEmail(StringUtils.hasText(form.getEmail()) ? form.getEmail().trim() : null);
        order.setCustomerAddress(form.getAddress().trim());
        order.setNote(form.getNote() != null ? form.getNote().trim() : "");
        order.setStatus(OrderStatus.PENDING);

        if (StringUtils.hasText(authenticatedUsername)) {
            User user = userRepository.findByUsername(authenticatedUsername);
            order.setUser(user);
            order.setAccountUsername(authenticatedUsername);
        }

        List<OrderDetail> details = new ArrayList<>();
        BigDecimal total = BigDecimal.ZERO;

        for (CartItem item : cartItems) {
            if (item.getQuantity() <= 0) {
                throw new IllegalArgumentException("Số lượng sản phẩm trong giỏ hàng không hợp lệ.");
            }
            Product product = productRepository.findById(item.getId())
                    .filter(Product::isActive)
                    .orElseThrow(() -> new IllegalArgumentException(
                            "Sản phẩm '" + item.getName() + "' hiện không còn khả dụng. Vui lòng cập nhật lại giỏ hàng."));

            BigDecimal unitPrice = product.getPrice() != null ? product.getPrice().max(BigDecimal.ZERO) : BigDecimal.ZERO;
            OrderDetail detail = new OrderDetail(order, product, item.getQuantity(), unitPrice);
            details.add(detail);
            total = total.add(unitPrice.multiply(BigDecimal.valueOf(item.getQuantity())));
        }

        order.setTotalAmount(total);
        order.setOrderDetails(details);

        Order savedOrder = orderRepository.save(order);
        emailService.sendOrderConfirmation(EmailService.OrderEmailSnapshot.from(savedOrder));
        return savedOrder;
    }

    @Transactional
    public Order updateOrderStatus(Long id, String rawStatus) {
        Order order = orderRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Không tìm thấy đơn hàng #" + id));
        OrderStatus parsed = OrderStatus.fromInput(rawStatus);
        if (parsed == null) {
            throw new IllegalArgumentException("Trạng thái đơn hàng không hợp lệ.");
        }
        order.setStatus(parsed);
        return orderRepository.save(order);
    }
}
