package com.pos.cashier.data.model;

import java.util.List;

public class SaleRequest {
    private final List<SaleItemRequest> items;
    private final String                note;

    public SaleRequest(List<SaleItemRequest> items, String note) {
        this.items = items;
        this.note  = note;
    }

    public List<SaleItemRequest> getItems() { return items; }
    public String                getNote()  { return note; }
}
