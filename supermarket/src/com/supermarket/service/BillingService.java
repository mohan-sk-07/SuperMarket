package com.supermarket.service;

import com.supermarket.discount.*;
import com.supermarket.exception.InsufficientStockException;
import com.supermarket.model.*;
import com.supermarket.util.Json;
import java.util.*;

/** Creates bills, applies discount rules and updates stock - all or nothing. */
public class BillingService {
    private final Store store = Store.get();
    private final List<ItemDiscountRule> itemRules =
        Arrays.asList(new ProductDiscountRule(), new BulkDiscountRule());
    private final BillDiscountRule billRule = new SlabBillDiscountRule();

    public List<Object> counters() {
        synchronized (store) {
            List<Object> out = new ArrayList<>();
            for (Counter c : store.counters) out.add(c.toMap());
            return out;
        }
    }

    public Map<String, Object> addCounter(Map<String, Object> b) {
        synchronized (store) {
            String cashier = Json.str(b, "cashier");
            if (cashier.isEmpty()) throw new IllegalArgumentException("Cashier name is required");
            int id = ++store.counterSeq;
            String name = Json.str(b, "name");
            Counter c = new Counter(id, name.isEmpty() ? "Counter " + id : name, cashier);
            store.counters.add(c);
            store.save();
            return c.toMap();
        }
    }

    public Map<String, Object> checkout(Map<String, Object> body) throws InsufficientStockException {
        synchronized (store) {
            int counterId = Json.integer(body, "counterId", 0);
            Counter counter = null;
            for (Counter c : store.counters) if (c.getId() == counterId) counter = c;
            if (counter == null) throw new IllegalArgumentException("Select a valid billing counter");

            Object raw = body.get("items");
            if (!(raw instanceof List) || ((List<?>) raw).isEmpty())
                throw new IllegalArgumentException("Add at least one item to the bill");

            // merge duplicate lines, then check every line before touching stock
            Map<String, Integer> qty = new LinkedHashMap<>();
            for (Object o : (List<?>) raw) {
                @SuppressWarnings("unchecked") Map<String, Object> line = (Map<String, Object>) o;
                int q = Json.integer(line, "quantity", 0);
                if (q <= 0) throw new IllegalArgumentException("Quantity must be at least 1");
                qty.merge(Json.str(line, "productId"), q, Integer::sum);
            }
            List<BillItem> items = new ArrayList<>();
            List<Product> used = new ArrayList<>();
            double net = 0;
            for (Map.Entry<String, Integer> e : qty.entrySet()) {
                Product p = store.products.get(e.getKey());
                if (p == null) throw new IllegalArgumentException("Product " + e.getKey() + " no longer exists");
                if (p.getStock() < e.getValue())
                    throw new InsufficientStockException("Only " + p.getStock() + " unit(s) of " + p.getName() + " left in stock");
                double pct = 0;
                for (ItemDiscountRule r : itemRules) pct += r.percent(p, e.getValue());
                BillItem item = new BillItem(p, e.getValue(), Math.min(90, pct));
                items.add(item); used.add(p); net += item.getTotal();
            }
            for (int i = 0; i < used.size(); i++) used.get(i).reduceStock(items.get(i).getQuantity());

            String customer = Json.str(body, "customer"), pay = Json.str(body, "paymentMode");
            Bill bill = new Bill("B" + (++store.billSeq), counter,
                customer.isEmpty() ? "Walk-in customer" : customer,
                pay.isEmpty() ? "Cash" : pay, items, billRule.percent(net));
            store.bills.add(bill);
            store.save();
            return bill.toMap();
        }
    }

    public List<Object> bills() {
        synchronized (store) {
            List<Object> out = new ArrayList<>();
            for (int i = store.bills.size() - 1; i >= 0; i--) out.add(store.bills.get(i).toMap());
            return out;
        }
    }

    public Map<String, Object> bill(String id) {
        synchronized (store) {
            for (Bill b : store.bills) if (b.getId().equals(id)) return b.toMap();
            throw new NoSuchElementException("Bill " + id + " not found");
        }
    }
}
