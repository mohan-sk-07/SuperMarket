package com.supermarket.discount;

/** Bigger baskets earn more: 2% from 1000, 5% from 3000, 8% from 6000. */
public class SlabBillDiscountRule implements BillDiscountRule {
    @Override
    public double percent(double amount) {
        if (amount >= 6000) return 8;
        if (amount >= 3000) return 5;
        if (amount >= 1000) return 2;
        return 0;
    }
}
