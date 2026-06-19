package org.example.domain;

public class Product {

    public long id;
    public String name;
    public String category;
    public int quantity;
    public long price;

    public Product() {
    }

    public Product(String name, String category, int quantity, long price) {
        this(0, name, category, quantity, price);
    }

    public Product(long id, String name, String category, int quantity, long price) {
        this.id = id;
        this.name = name;
        this.category = category;
        this.quantity = quantity;
        this.price = price;
    }
}
