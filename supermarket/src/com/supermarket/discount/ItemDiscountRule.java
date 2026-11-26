package com.supermarket.discount;

import com.supermarket.model.Product;

/** Strategy interface: a rule that gives a % discount for one line of a bill. */
public interface ItemDiscountRule {
    double percent(Product product, int quantity);
}
