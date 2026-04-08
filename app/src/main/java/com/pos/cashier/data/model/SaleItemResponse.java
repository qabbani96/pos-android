package com.pos.cashier.data.model;

public class SaleItemResponse {
    private long   itemId;
    private String itemName;
    private int    quantity;
    private double unitPrice;
    private double subtotal;

    public long   getItemId()   { return itemId; }
    public String getItemName() { return itemName; }
    public int    getQuantity() { return quantity; }
    public double getUnitPrice(){ return unitPrice; }
    public double getSubtotal() { return subtotal; }
}
