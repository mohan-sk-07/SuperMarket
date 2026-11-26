package com.supermarket.model;

import java.io.Serializable;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** A completed sale made at one billing counter. */
public class Bill implements Serializable {
    private static final long serialVersionUID = 1L;

    private final String id;
    private final int counterId;
    private final String counterName, cashier, customer, paymentMode;
    private final LocalDateTime time = LocalDateTime.now();
    private final List<BillItem> items;
    private final double billDiscountPercent;
    private final double subtotal, itemDiscount, billDiscount, gst, total;

    public Bill(String id, Counter counter, String customer, String paymentMode,
                List<BillItem> items, double billDiscountPercent) {
        this.id = id;
        this.counterId = counter.getId();
        this.counterName = counter.getName();
        this.cashier = counter.getCashier();
        this.customer = customer;
        this.paymentMode = paymentMode;
        this.items = new ArrayList<>(items);
        this.billDiscountPercent = billDiscountPercent;

        double g = 0, d = 0, t = 0, tax = 0;
        for (BillItem i : items) { g += i.getGross(); d += i.getDiscount(); tax += i.getGst(); t += i.getTotal(); }
        this.subtotal = BillItem.round(g);
        this.itemDiscount = BillItem.round(d);
        this.billDiscount = BillItem.round(t * billDiscountPercent / 100.0);
        this.gst = BillItem.round(tax);
        this.total = BillItem.round(t - billDiscount);
    }

    public String getId() { return id; }
    public int getCounterId() { return counterId; }
    public LocalDateTime getTime() { return time; }
    public List<BillItem> getItems() { return items; }
    public double getTotal() { return total; }
    public double getDiscountTotal() { return itemDiscount + billDiscount; }

    public Map<String, Object> toMap() {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("id", id); m.put("counterId", counterId); m.put("counterName", counterName);
        m.put("cashier", cashier); m.put("customer", customer); m.put("paymentMode", paymentMode);
        m.put("time", time.toString());
        List<Object> list = new ArrayList<>();
        for (BillItem i : items) list.add(i.toMap());
        m.put("items", list);
        m.put("subtotal", subtotal); m.put("itemDiscount", itemDiscount);
        m.put("billDiscountPercent", billDiscountPercent); m.put("billDiscount", billDiscount);
        m.put("gst", gst); m.put("total", total);
        return m;
    }
}
