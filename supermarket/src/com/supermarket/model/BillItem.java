package com.supermarket.model;

import java.io.Serializable;
import java.util.LinkedHashMap;
import java.util.Map;

/** One line on a bill. All money values are calculated once, when the line is created. */
public class BillItem implements Serializable {
    private static final long serialVersionUID = 1L;

    private final String productId, name, category;
    private final int quantity;
    private final double unitPrice, discountPercent, gstPercent;
    private final double gross, discount, gst, total;

    public BillItem(Product p, int quantity, double discountPercent) {
        this.productId = p.getId();
        this.name = p.getName();
        this.category = p.getCategory();
        this.quantity = quantity;
        this.unitPrice = p.getPrice();
        this.discountPercent = discountPercent;
        this.gstPercent = p.getGstPercent();
        this.gross = round(unitPrice * quantity);
        this.discount = round(gross * discountPercent / 100.0);
        this.gst = round((gross - discount) * gstPercent / 100.0);
        this.total = round(gross - discount + gst);
    }

    static double round(double v) { return Math.round(v * 100.0) / 100.0; }

    public String getCategory() { return category; }
    public String getName() { return name; }
    public String getProductId() { return productId; }
    public int getQuantity() { return quantity; }
    public double getGross() { return gross; }
    public double getDiscount() { return discount; }
    public double getGst() { return gst; }
    public double getTotal() { return total; }

    public Map<String, Object> toMap() {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("productId", productId); m.put("name", name); m.put("category", category);
        m.put("quantity", quantity); m.put("unitPrice", unitPrice);
        m.put("discountPercent", discountPercent); m.put("gstPercent", gstPercent);
        m.put("gross", gross); m.put("discount", discount); m.put("gst", gst); m.put("total", total);
        return m;
    }
}
