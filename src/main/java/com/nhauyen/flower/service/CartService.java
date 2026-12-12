package com.nhauyen.flower.service;

import com.nhauyen.flower.entity.Product;
import com.nhauyen.flower.model.CartItem;
import com.nhauyen.flower.repository.ProductRepository;
import org.springframework.stereotype.Service;
import org.springframework.web.context.annotation.SessionScope;

import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.Map;

@Service
@SessionScope
public class CartService {

    private static final int MAX_ITEM_QUANTITY = 999;

    private final ProductRepository productRepository;
    private final Map<Long, CartItem> items = new LinkedHashMap<>();

    public CartService(ProductRepository productRepository) {
        this.productRepository = productRepository;
    }

    public void add(Long id) {
        if (id == null) {
            return;
        }
        CartItem item = items.get(id);
        if (item != null) {
            item.setQuantity(Math.min(item.getQuantity() + 1, MAX_ITEM_QUANTITY));
            items.put(id, item);
        } else {
            Product product = productRepository.findById(id).orElse(null);
            if (product != null) {
                double unitPrice = product.getPrice() != null ? Math.max(0.0, product.getPrice()) : 0.0;
                item = new CartItem(product.getId(), product.getName(), unitPrice, 1, product.getImage());
                items.put(id, item);
            }
        }
    }

    public void remove(Long id) {
        if (id != null) {
            items.remove(id);
        }
    }

    public void update(Long id, int quantity) {
        if (id == null || !items.containsKey(id)) {
            return;
        }
        if (quantity <= 0) {
            items.remove(id);
            return;
        }
        CartItem item = items.get(id);
        item.setQuantity(Math.min(quantity, MAX_ITEM_QUANTITY));
        items.put(id, item);
    }

    public void clear() {
        items.clear();
    }

    public Collection<CartItem> getAllItems() {
        return items.values();
    }

    public int getTotalQuantity() {
        return items.values().stream()
                .mapToInt(CartItem::getQuantity)
                .sum();
    }

    public double getAmount() {
        return items.values().stream()
                .mapToDouble(item -> item.getQuantity() * item.getPrice())
                .sum();
    }
}
