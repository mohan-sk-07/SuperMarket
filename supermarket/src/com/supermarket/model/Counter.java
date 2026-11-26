package com.supermarket.model;

import java.io.Serializable;
import java.util.LinkedHashMap;
import java.util.Map;

/** A billing counter (till) operated by one cashier. */
public class Counter implements Serializable {
    private static final long serialVersionUID = 1L;
    private final int id;
    private String name;
    private String cashier;

    public Counter(int id, String name, String cashier) {
        this.id = id; this.name = name; this.cashier = cashier;
    }
    public int getId() { return id; }
    public String getName() { return name; }
    public String getCashier() { return cashier; }
    public void setName(String n) { this.name = n; }
    public void setCashier(String c) { this.cashier = c; }

    public Map<String, Object> toMap() {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("id", id); m.put("name", name); m.put("cashier", cashier);
        return m;
    }
}
