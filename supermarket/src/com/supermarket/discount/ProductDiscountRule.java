package com.supermarket.discount;

import com.supermarket.model.Product;

/** Uses the product's own offer (includes near-expiry clearance for perishables). */
public class ProductDiscountRule implements ItemDiscountRule {
    @Override public double percent(Product p, int qty) { return p.getEffectiveDiscount(); }
}
