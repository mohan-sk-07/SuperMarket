package com.supermarket.model;

import com.supermarket.exception.InsufficientStockException;
import java.io.Serializable;
import java.util.LinkedHashMap;
import java.util.Map;

/** Abstract base class for everything the supermarket sells (Abstraction + Encapsulation). */
public abstract class Product implements Serializable {
    private static final long serialVersionUID = 1L;

    private final String id;
    private String name;
    private String category;
    private double price;
    private double discountPercent;
    private double gstPercent;
    private int stock;
    private int reorderLevel;

    protected Product(String id, String name, String category, double price,
                      double discountPercent, double gstPercent, int stock, int reorderLevel) {
        this.id = id;
        this.name = name;
        this.category = category;
        this.price = price;
        this.discountPercent = discountPercent;
        this.gstPercent = gstPercent;
        this.stock = stock;
        this.reorderLevel = reorderLevel;
    }

    /** Subclasses describe what kind of product they are. */
    public abstract String getType();

    /** Discount actually applied at the counter. Subclasses may override (Polymorphism). */
    public double getEffectiveDiscount() { return discountPercent; }

    public boolean isLowStock() { return stock <= reorderLevel; }

    public void addStock(int qty) {
        if (qty <= 0) throw new IllegalArgumentException("Quantity must be greater than zero");
        stock += qty;
    }

    public void reduceStock(int qty) throws InsufficientStockException {
        if (qty > stock) {
            throw new InsufficientStockException("Only " + stock + " unit(s) of " + name + " left in stock");
        }
        stock -= qty;
    }

    public Map<String, Object> toMap() {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("id", id);
        m.put("name", name);
        m.put("category", category);
        m.put("type", getType());
        m.put("price", price);
        m.put("discountPercent", discountPercent);
        m.put("effectiveDiscount", getEffectiveDiscount());
        m.put("gstPercent", gstPercent);
        m.put("stock", stock);
        m.put("reorderLevel", reorderLevel);
        m.put("lowStock", isLowStock());
        return m;
    }

    public String getId() { return id; }
    public String getName() { return name; }
    public void setName(String name) { this.name = name; }
    public String getCategory() { return category; }
    public void setCategory(String category) { this.category = category; }
    public double getPrice() { return price; }
    public void setPrice(double price) { this.price = price; }
    public double getDiscountPercent() { return discountPercent; }
    public void setDiscountPercent(double d) { this.discountPercent = d; }
    public double getGstPercent() { return gstPercent; }
    public void setGstPercent(double g) { this.gstPercent = g; }
    public int getStock() { return stock; }
    public int getReorderLevel() { return reorderLevel; }
    public void setReorderLevel(int r) { this.reorderLevel = r; }
}
