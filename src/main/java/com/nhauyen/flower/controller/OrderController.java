package com.nhauyen.flower.controller;

import com.nhauyen.flower.entity.Order;
import com.nhauyen.flower.entity.OrderDetail;
import com.nhauyen.flower.entity.Product;
import com.nhauyen.flower.entity.User;
import com.nhauyen.flower.model.CartItem;
import com.nhauyen.flower.repository.OrderRepository;
import com.nhauyen.flower.repository.ProductRepository;
import com.nhauyen.flower.repository.UserRepository;
import com.nhauyen.flower.service.CartService;
import com.nhauyen.flower.service.EmailService;
import org.springframework.security.authentication.AnonymousAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Controller;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.ui.Model;
import org.springframework.util.StringUtils;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;

import java.util.ArrayList;
import java.util.List;
import java.util.regex.Pattern;

@Controller
public class OrderController {

    private static final Pattern PHONE_PATTERN = Pattern.compile("^(0|\\+84)[0-9]{8,10}$");
    private static final Pattern EMAIL_PATTERN = Pattern.compile("^[^@\\s]+@[^@\\s]+\\.[^@\\s]+$");

    private final CartService cartService;
    private final OrderRepository orderRepository;
    private final ProductRepository productRepository;
    private final UserRepository userRepository;
    private final EmailService emailService;

    public OrderController(CartService cartService,
                           OrderRepository orderRepository,
                           ProductRepository productRepository,
                           UserRepository userRepository,
                           EmailService emailService) {
        this.cartService = cartService;
        this.orderRepository = orderRepository;
        this.productRepository = productRepository;
        this.userRepository = userRepository;
        this.emailService = emailService;
    }

    @GetMapping("/checkout")
    public String checkout(Model model) {
        if (cartService.getAllItems().isEmpty()) {
            return "redirect:/cart";
        }
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth != null && auth.isAuthenticated() && !(auth instanceof AnonymousAuthenticationToken)) {
            User currentUser = userRepository.findByUsername(auth.getName());
            if (currentUser != null) {
                model.addAttribute("prefillName", currentUser.getFullName());
                model.addAttribute("prefillEmail", currentUser.getEmail());
            }
        }
        model.addAttribute("items", cartService.getAllItems());
        model.addAttribute("total", cartService.getAmount());
        return "checkout";
    }

    @PostMapping("/checkout")
    @Transactional
    public String submitCheckout(@RequestParam("name") String name,
                                 @RequestParam("phone") String phone,
                                 @RequestParam(value = "email", required = false) String email,
                                 @RequestParam("address") String address,
                                 @RequestParam(value = "note", required = false) String note,
                                 Model model) {
        if (cartService.getAllItems().isEmpty()) {
            return "redirect:/cart";
        }

        String trimmedName = name != null ? name.trim() : "";
        String trimmedPhone = phone != null ? phone.trim().replaceAll("\\s+", "") : "";
        String trimmedEmail = email != null ? email.trim() : "";
        String trimmedAddress = address != null ? address.trim() : "";
        String trimmedNote = note != null ? note.trim() : "";

        String validationError = validateCheckoutFields(trimmedName, trimmedPhone, trimmedEmail, trimmedAddress);
        if (validationError != null) {
            return returnCheckoutError(model, validationError, trimmedName, trimmedPhone, trimmedEmail, trimmedAddress, trimmedNote);
        }

        Order order = new Order();
        order.setCustomerName(trimmedName);
        order.setCustomerPhone(trimmedPhone);
        order.setCustomerEmail(StringUtils.hasText(trimmedEmail) ? trimmedEmail : null);
        order.setCustomerAddress(trimmedAddress);
        order.setNote(trimmedNote);
        order.setStatus("CHỜ DUYỆT");

        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth != null && auth.isAuthenticated() && !(auth instanceof AnonymousAuthenticationToken)) {
            order.setAccountUsername(auth.getName());
        }

        List<OrderDetail> detailsList = new ArrayList<>();
        double authoritativeTotal = 0.0;

        for (CartItem item : cartService.getAllItems()) {
            if (item.getQuantity() <= 0) {
                return returnCheckoutError(model, "Số lượng sản phẩm trong giỏ hàng không hợp lệ.", trimmedName, trimmedPhone, trimmedEmail, trimmedAddress, trimmedNote);
            }
            Product product = productRepository.findById(item.getId()).orElse(null);
            if (product == null || product.getPrice() == null) {
                return returnCheckoutError(model, "Sản phẩm '" + item.getName() + "' hiện không còn khả dụng. Vui lòng cập nhật lại giỏ hàng.", trimmedName, trimmedPhone, trimmedEmail, trimmedAddress, trimmedNote);
            }

            double unitPrice = Math.max(0.0, product.getPrice());
            OrderDetail detail = new OrderDetail(order, product, item.getQuantity(), unitPrice);
            detailsList.add(detail);
            authoritativeTotal += unitPrice * item.getQuantity();
        }

        order.setTotalAmount(authoritativeTotal);
        order.setOrderDetails(detailsList);

        Order savedOrder = orderRepository.save(order);
        EmailService.OrderEmailSnapshot emailSnapshot = EmailService.OrderEmailSnapshot.from(savedOrder);
        emailService.sendOrderConfirmation(emailSnapshot);

        cartService.clear();
        return "redirect:/order-success";
    }

    @GetMapping("/order-success")
    public String orderSuccess() {
        return "order-success";
    }

    private String validateCheckoutFields(String name, String phone, String email, String address) {
        if (!StringUtils.hasText(name)) {
            return "Vui lòng nhập họ và tên người nhận.";
        }
        if (!PHONE_PATTERN.matcher(phone).matches()) {
            return "Số điện thoại không hợp lệ (VD: 0912345678 hoặc +84912345678).";
        }
        if (StringUtils.hasText(email) && !EMAIL_PATTERN.matcher(email).matches()) {
            return "Địa chỉ email không đúng định dạng.";
        }
        if (!StringUtils.hasText(address)) {
            return "Vui lòng nhập địa chỉ giao hàng.";
        }
        return null;
    }

    private String returnCheckoutError(Model model, String error, String name, String phone, String email, String address, String note) {
        model.addAttribute("error", error);
        model.addAttribute("prefillName", name);
        model.addAttribute("prefillPhone", phone);
        model.addAttribute("prefillEmail", email);
        model.addAttribute("prefillAddress", address);
        model.addAttribute("prefillNote", note);
        model.addAttribute("items", cartService.getAllItems());
        model.addAttribute("total", cartService.getAmount());
        return "checkout";
    }
}
