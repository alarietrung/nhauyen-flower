package com.nhauyen.flower.model;

import java.math.BigDecimal;

public class CartItem {
    private Long id;
    private String name;
    private BigDecimal price = BigDecimal.ZERO;
    private int quantity = 1;
    private String image;

    public CartItem() {
    }

    public CartItem(Long id, String name, BigDecimal price, int quantity, String image) {
        this.id = id;
        this.name = name;
        this.price = price != null ? price : BigDecimal.ZERO;
        this.quantity = quantity;
        this.image = image;
    }

    public BigDecimal getLineTotal() {
        return price.multiply(BigDecimal.valueOf(quantity));
    }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public String getName() { return name; }
    public void setName(String name) { this.name = name; }
    public BigDecimal getPrice() { return price; }
    public void setPrice(BigDecimal price) { this.price = price != null ? price : BigDecimal.ZERO; }
    public int getQuantity() { return quantity; }
    public void setQuantity(int quantity) { this.quantity = quantity; }
    public String getImage() { return image; }
    public void setImage(String image) { this.image = image; }
}
