package com.supermarket.service;

import com.supermarket.model.*;
import com.supermarket.util.Json;
import java.time.LocalDate;
import java.util.*;

/** Product, category and stock management. */
public class InventoryService {
    private final Store store = Store.get();

    public List<Object> list() {
        synchronized (store) {
            List<Object> out = new ArrayList<>();
            for (Product p : store.products.values()) out.add(p.toMap());
            return out;
        }
    }

    public Product find(String id) {
        Product p = store.products.get(id);
        if (p == null) throw new NoSuchElementException("Product " + id + " not found");
        return p;
    }

    public Map<String, Object> add(Map<String, Object> b) {
        synchronized (store) {
            String name = Json.str(b, "name"), cat = Json.str(b, "category");
            validate(name, cat, Json.dbl(b, "price", -1));
            double gst = store.categories.get(cat);
            String id = store.nextProductId();
            double price = Json.dbl(b, "price", 0), disc = Json.dbl(b, "discountPercent", 0);
            int stock = Json.integer(b, "stock", 0), reorder = Json.integer(b, "reorderLevel", 10);
            String expiry = Json.str(b, "expiryDate");
            Product p = expiry.isEmpty()
                ? new PackagedProduct(id, name, cat, price, disc, gst, stock, reorder)
                : new PerishableProduct(id, name, cat, price, disc, gst, stock, reorder, LocalDate.parse(expiry));
            store.products.put(id, p);
            store.save();
            return p.toMap();
        }
    }

    public Map<String, Object> update(String id, Map<String, Object> b) {
        synchronized (store) {
            Product p = find(id);
            String name = Json.str(b, "name"), cat = Json.str(b, "category");
            validate(name, cat, Json.dbl(b, "price", -1));
            p.setName(name);
            p.setCategory(cat);
            p.setGstPercent(store.categories.get(cat));
            p.setPrice(Json.dbl(b, "price", p.getPrice()));
            p.setDiscountPercent(Json.dbl(b, "discountPercent", 0));
            p.setReorderLevel(Json.integer(b, "reorderLevel", p.getReorderLevel()));
            String expiry = Json.str(b, "expiryDate");
            if (p instanceof PerishableProduct && !expiry.isEmpty()) {
                ((PerishableProduct) p).setExpiryDate(LocalDate.parse(expiry));
            }
            store.save();
            return p.toMap();
        }
    }

    public void delete(String id) {
        synchronized (store) {
            find(id);
            store.products.remove(id);
            store.save();
        }
    }

    public Map<String, Object> addStock(String id, int qty) {
        synchronized (store) {
            Product p = find(id);
            p.addStock(qty);
            store.save();
            return p.toMap();
        }
    }

    public List<Object> categories() {
        synchronized (store) {
            List<Object> out = new ArrayList<>();
            for (Map.Entry<String, Double> e : store.categories.entrySet()) {
                int count = 0;
                for (Product p : store.products.values()) if (p.getCategory().equals(e.getKey())) count++;
                Map<String, Object> m = new LinkedHashMap<>();
                m.put("name", e.getKey()); m.put("gstPercent", e.getValue()); m.put("products", count);
                out.add(m);
            }
            return out;
        }
    }

    public Map<String, Object> addCategory(Map<String, Object> b) {
        synchronized (store) {
            String name = Json.str(b, "name");
            if (name.isEmpty()) throw new IllegalArgumentException("Category name is required");
            if (store.categories.containsKey(name)) throw new IllegalArgumentException("Category already exists");
            double gst = Json.dbl(b, "gstPercent", 0);
            if (gst < 0 || gst > 28) throw new IllegalArgumentException("GST must be between 0 and 28");
            store.categories.put(name, gst);
            store.save();
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("name", name); m.put("gstPercent", gst);
            return m;
        }
    }

    private void validate(String name, String cat, double price) {
        if (name.isEmpty()) throw new IllegalArgumentException("Product name is required");
        if (!store.categories.containsKey(cat)) throw new IllegalArgumentException("Choose a valid category");
        if (price < 0) throw new IllegalArgumentException("Enter a valid price");
    }
}
