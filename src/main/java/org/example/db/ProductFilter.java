package org.example.db;

public class ProductFilter {

    private String name;
    private String category;
    private Integer minQuantity;
    private Integer maxQuantity;
    private Long minPrice;
    private Long maxPrice;
    private int page = 0;
    private int size = 20;

    public static ProductFilter create() {
        return new ProductFilter();
    }

    public ProductFilter name(String name) {
        this.name = name;
        return this;
    }

    public ProductFilter category(String category) {
        this.category = category;
        return this;
    }

    public ProductFilter minQuantity(Integer minQuantity) {
        this.minQuantity = minQuantity;
        return this;
    }

    public ProductFilter maxQuantity(Integer maxQuantity) {
        this.maxQuantity = maxQuantity;
        return this;
    }

    public ProductFilter minPrice(Long minPrice) {
        this.minPrice = minPrice;
        return this;
    }

    public ProductFilter maxPrice(Long maxPrice) {
        this.maxPrice = maxPrice;
        return this;
    }

    public ProductFilter page(int page) {
        this.page = page;
        return this;
    }

    public ProductFilter size(int size) {
        this.size = size;
        return this;
    }

    public String getName() {
        return name;
    }

    public String getCategory() {
        return category;
    }

    public Integer getMinQuantity() {
        return minQuantity;
    }

    public Integer getMaxQuantity() {
        return maxQuantity;
    }

    public Long getMinPrice() {
        return minPrice;
    }

    public Long getMaxPrice() {
        return maxPrice;
    }

    public int getPage() {
        return page;
    }

    public int getSize() {
        return size;
    }
}
