package com.supermarket.discount;

/** Strategy interface for a discount on the whole bill. */
public interface BillDiscountRule {
    double percent(double billAmount);
}
