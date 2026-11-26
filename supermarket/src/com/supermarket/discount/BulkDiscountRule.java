package com.supermarket.discount;

import com.supermarket.model.Product;

/** Buy more, save more: 3% from 10 units, 5% from 20 units. */
public class BulkDiscountRule implements ItemDiscountRule {
    @Override
    public double percent(Product p, int qty) {
        if (qty >= 20) return 5;
        if (qty >= 10) return 3;
        return 0;
    }
}
