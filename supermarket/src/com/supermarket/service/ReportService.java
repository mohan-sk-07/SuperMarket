package com.supermarket.service;

import com.supermarket.model.*;
import java.time.LocalDate;
import java.util.*;

/** Builds the numbers shown on the dashboard and the reports page. */
public class ReportService {
    private final Store store = Store.get();

    private static double r2(double v) { return Math.round(v * 100.0) / 100.0; }

    public Map<String, Object> summary() {
        synchronized (store) {
            LocalDate today = LocalDate.now();
            double total = 0, todaySales = 0, discounts = 0;
            int items = 0, todayBills = 0;
            Map<Integer, double[]> perCounter = new LinkedHashMap<>();           // [bills, sales]
            for (Counter c : store.counters) perCounter.put(c.getId(), new double[2]);
            Map<String, Double> perCategory = new TreeMap<>();
            Map<String, Integer> perProduct = new HashMap<>();
            Map<LocalDate, Double> daily = new LinkedHashMap<>();
            for (int i = 6; i >= 0; i--) daily.put(today.minusDays(i), 0.0);

            for (Bill b : store.bills) {
                total += b.getTotal();
                discounts += b.getDiscountTotal();
                LocalDate d = b.getTime().toLocalDate();
                if (d.equals(today)) { todaySales += b.getTotal(); todayBills++; }
                if (daily.containsKey(d)) daily.put(d, daily.get(d) + b.getTotal());
                double[] cs = perCounter.computeIfAbsent(b.getCounterId(), k -> new double[2]);
                cs[0]++; cs[1] += b.getTotal();
                for (BillItem i : b.getItems()) {
                    items += i.getQuantity();
                    perCategory.merge(i.getCategory(), i.getTotal(), Double::sum);
                    perProduct.merge(i.getName(), i.getQuantity(), Integer::sum);
                }
            }

            double stockValue = 0;
            List<Object> low = new ArrayList<>();
            for (Product p : store.products.values()) {
                stockValue += p.getPrice() * p.getStock();
                if (p.isLowStock()) low.add(p.toMap());
            }

            List<Object> counters = new ArrayList<>();
            for (Counter c : store.counters) {
                double[] v = perCounter.get(c.getId());
                Map<String, Object> m = c.toMap();
                m.put("bills", (int) v[0]); m.put("sales", r2(v[1]));
                counters.add(m);
            }
            List<Object> cats = new ArrayList<>();
            for (Map.Entry<String, Double> e : perCategory.entrySet()) cats.add(row("name", e.getKey(), "sales", r2(e.getValue())));
            List<Map.Entry<String, Integer>> sorted = new ArrayList<>(perProduct.entrySet());
            sorted.sort((a, b) -> b.getValue() - a.getValue());
            List<Object> top = new ArrayList<>();
            for (int i = 0; i < Math.min(5, sorted.size()); i++) top.add(row("name", sorted.get(i).getKey(), "quantity", sorted.get(i).getValue()));
            List<Object> days = new ArrayList<>();
            for (Map.Entry<LocalDate, Double> e : daily.entrySet()) days.add(row("date", e.getKey().toString(), "sales", r2(e.getValue())));

            Map<String, Object> out = new LinkedHashMap<>();
            out.put("totalSales", r2(total)); out.put("todaySales", r2(todaySales));
            out.put("totalBills", store.bills.size()); out.put("todayBills", todayBills);
            out.put("itemsSold", items); out.put("discountsGiven", r2(discounts));
            out.put("productCount", store.products.size()); out.put("stockValue", r2(stockValue));
            out.put("counters", counters); out.put("categories", cats);
            out.put("topProducts", top); out.put("daily", days); out.put("lowStock", low);
            return out;
        }
    }

    private static Map<String, Object> row(String k1, Object v1, String k2, Object v2) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put(k1, v1); m.put(k2, v2);
        return m;
    }
}
