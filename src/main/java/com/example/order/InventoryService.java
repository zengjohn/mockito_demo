package com.example.order;

public interface InventoryService {
    boolean checkStock(String productSku, int quantity);
    boolean reserve(String productSku, int quantity);
    boolean release(String productSku, int quantity);
}
