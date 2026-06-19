package org.example.domain;

public interface Inventory {

    int getQuantity(String product);

    void deposit(String product, int amount);

    boolean withdraw(String product, int amount);

    void addGroup(String group);

    void addProduct(String group, String product);

    void setPrice(String product, long price);
}
