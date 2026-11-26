package com.supermarket.model;

/** Long-shelf-life item such as rice, biscuits or detergent. */
public class PackagedProduct extends Product {
    private static final long serialVersionUID = 1L;

    public PackagedProduct(String id, String name, String category, double price,
                           double discountPercent, double gstPercent, int stock, int reorderLevel) {
        super(id, name, category, price, discountPercent, gstPercent, stock, reorderLevel);
    }

    @Override public String getType() { return "Packaged"; }
}
