package org.example.domain;

import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicInteger;

public class Warehouse implements Inventory {

    private final Set<String> groups = ConcurrentHashMap.newKeySet();
    private final Map<String, AtomicInteger> quantities = new ConcurrentHashMap<>();
    private final Map<String, String> productGroup = new ConcurrentHashMap<>();
    private final Map<String, Long> prices = new ConcurrentHashMap<>();

    public void addGroup(String group) {
        groups.add(group);
    }

    public void addProduct(String group, String product) {
        if (!groups.contains(group)) {
            throw new IllegalArgumentException();
        }
        productGroup.put(product, group);
        quantities.putIfAbsent(product, new AtomicInteger(0));
    }

    public void setPrice(String product, long price) {
        prices.put(product, price);
    }

    public long getPrice(String product) {
        return prices.getOrDefault(product, 0L);
    }

    public int getQuantity(String product) {
        AtomicInteger value = quantities.get(product);
        return value == null ? 0 : value.get();
    }

    public void deposit(String product, int amount) {
        quantities.computeIfAbsent(product, key -> new AtomicInteger(0)).addAndGet(amount);
    }

    public boolean withdraw(String product, int amount) {
        AtomicInteger value = quantities.get(product);
        if (value == null) {
            return false;
        }
        while (true) {
            int current = value.get();
            if (current < amount) {
                return false;
            }
            if (value.compareAndSet(current, current - amount)) {
                return true;
            }
        }
    }
}
