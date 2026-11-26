package com.supermarket.service;

import com.supermarket.model.*;
import java.io.*;
import java.nio.file.*;
import java.time.LocalDate;
import java.util.*;

/** Single shared data store. Saved to disk after every change so data survives restarts. */
public class Store implements Serializable {
    private static final long serialVersionUID = 1L;
    private static final Path FILE = Paths.get(System.getenv().getOrDefault("DATA_FILE", "data/store.dat"));
    private static Store instance;

    final Map<String, Product> products = new LinkedHashMap<>();
    final Map<String, Double> categories = new LinkedHashMap<>();   // category name -> GST %
    final List<Counter> counters = new ArrayList<>();
    final List<Bill> bills = new ArrayList<>();
    int productSeq = 1000, billSeq = 5000, counterSeq = 0;

    private Store() {}

    public static synchronized Store get() {
        if (instance == null) {
            instance = load();
            if (instance == null) { instance = new Store(); instance.seed(); instance.save(); }
        }
        return instance;
    }

    private static Store load() {
        if (!Files.exists(FILE)) return null;
        try (ObjectInputStream in = new ObjectInputStream(Files.newInputStream(FILE))) {
            return (Store) in.readObject();
        } catch (Exception e) {
            System.err.println("Could not read " + FILE + " (" + e.getMessage() + "); starting fresh.");
            return null;
        }
    }

    public synchronized void save() {
        try {
            if (FILE.getParent() != null) Files.createDirectories(FILE.getParent());
            try (ObjectOutputStream out = new ObjectOutputStream(Files.newOutputStream(FILE))) {
                out.writeObject(this);
            }
        } catch (IOException e) {
            System.err.println("Could not save data: " + e.getMessage());
        }
    }

    String nextProductId() { return "P" + (++productSeq); }

    private void seed() {
        categories.put("Fruits & Vegetables", 0.0);
        categories.put("Dairy & Eggs", 5.0);
        categories.put("Bakery", 5.0);
        categories.put("Grocery Staples", 5.0);
        categories.put("Beverages", 12.0);
        categories.put("Snacks", 12.0);
        categories.put("Household", 18.0);
        categories.put("Personal Care", 18.0);

        counters.add(new Counter(++counterSeq, "Counter 1", "Priya"));
        counters.add(new Counter(++counterSeq, "Counter 2", "Arun"));
        counters.add(new Counter(++counterSeq, "Counter 3", "Meena"));

        LocalDate t = LocalDate.now();
        perishable("Tomato 1 kg", "Fruits & Vegetables", 38, 0, 80, 20, t.plusDays(4));
        perishable("Banana 1 dozen", "Fruits & Vegetables", 60, 5, 60, 15, t.plusDays(3));
        perishable("Full Cream Milk 1 L", "Dairy & Eggs", 68, 0, 120, 30, t.plusDays(5));
        perishable("Curd 400 g", "Dairy & Eggs", 45, 0, 50, 15, t.plusDays(3));
        perishable("Sandwich Bread", "Bakery", 40, 0, 35, 10, t.plusDays(1));
        packaged("Basmati Rice 5 kg", "Grocery Staples", 540, 8, 40, 10);
        packaged("Toor Dal 1 kg", "Grocery Staples", 165, 0, 55, 15);
        packaged("Sunflower Oil 1 L", "Grocery Staples", 142, 5, 70, 20);
        packaged("Cola 2 L", "Beverages", 95, 0, 90, 20);
        packaged("Orange Juice 1 L", "Beverages", 110, 10, 45, 12);
        packaged("Potato Chips 90 g", "Snacks", 30, 0, 150, 30);
        packaged("Chocolate Cookies", "Snacks", 55, 5, 8, 15);
        packaged("Dishwash Liquid 500 ml", "Household", 125, 0, 40, 10);
        packaged("Laundry Detergent 2 kg", "Household", 310, 12, 28, 8);
        packaged("Herbal Shampoo 340 ml", "Personal Care", 285, 15, 30, 8);
        packaged("Toothpaste 150 g", "Personal Care", 98, 0, 75, 15);
    }

    private void packaged(String n, String c, double p, double d, int s, int r) {
        String id = nextProductId();
        products.put(id, new PackagedProduct(id, n, c, p, d, categories.get(c), s, r));
    }

    private void perishable(String n, String c, double p, double d, int s, int r, LocalDate exp) {
        String id = nextProductId();
        products.put(id, new PerishableProduct(id, n, c, p, d, categories.get(c), s, r, exp));
    }
}
