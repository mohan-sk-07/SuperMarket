package com.supermarket.model;

import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.Map;

/** Item with an expiry date. Near-expiry stock gets an automatic clearance discount. */
public class PerishableProduct extends Product {
    private static final long serialVersionUID = 1L;
    private static final double CLEARANCE_DISCOUNT = 10.0;

    private LocalDate expiryDate;

    public PerishableProduct(String id, String name, String category, double price,
                             double discountPercent, double gstPercent, int stock,
                             int reorderLevel, LocalDate expiryDate) {
        super(id, name, category, price, discountPercent, gstPercent, stock, reorderLevel);
        this.expiryDate = expiryDate;
    }

    public long daysToExpiry() { return ChronoUnit.DAYS.between(LocalDate.now(), expiryDate); }
    public LocalDate getExpiryDate() { return expiryDate; }
    public void setExpiryDate(LocalDate d) { this.expiryDate = d; }

    @Override public String getType() { return "Perishable"; }

    @Override
    public double getEffectiveDiscount() {
        double d = super.getEffectiveDiscount();
        return daysToExpiry() <= 2 ? Math.min(90, d + CLEARANCE_DISCOUNT) : d;
    }

    @Override
    public Map<String, Object> toMap() {
        Map<String, Object> m = super.toMap();
        m.put("expiryDate", expiryDate.toString());
        m.put("daysToExpiry", daysToExpiry());
        return m;
    }
}
