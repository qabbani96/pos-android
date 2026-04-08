package com.pos.cashier.data.model;

public class SaleItemRequest {
    private final long itemId;
    private final int  quantity;

    public SaleItemRequest(long itemId, int quantity) {
        this.itemId   = itemId;
        this.quantity = quantity;
    }

    public long getItemId()   { return itemId; }
    public int  getQuantity() { return quantity; }
}
