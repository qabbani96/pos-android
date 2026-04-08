package com.pos.cashier.data.model;

/**
 * Local-only cart line item — never serialized to JSON.
 * categoryPath is the full hierarchy string built by the backend,
 * e.g. "Apple › Phones › iPhone 15 Pro". Used only for display.
 */
public class CartItem {
    private final long   itemId;
    private final String name;
    private final String categoryPath;   // may be null if item has no category
    private final double price;
    private final int    maxStock;
    private int          quantity;

    public CartItem(long itemId, String name, String categoryPath, double price, int maxStock) {
        this.itemId       = itemId;
        this.name         = name;
        this.categoryPath = categoryPath;
        this.price        = price;
        this.maxStock     = maxStock;
        this.quantity     = 1;
    }

    /**
     * Copy constructor with explicit quantity.
     * Used by PosViewModel to produce a NEW object with an updated quantity so
     * that DiffUtil can detect the change (mutation in place defeats DiffUtil).
     */
    public CartItem(CartItem source, int newQuantity) {
        this.itemId       = source.itemId;
        this.name         = source.name;
        this.categoryPath = source.categoryPath;
        this.price        = source.price;
        this.maxStock     = source.maxStock;
        this.quantity     = newQuantity;
    }

    // ── Getters ───────────────────────────────────────────────────────────────

    public long   getItemId()       { return itemId; }
    public String getName()         { return name; }
    public String getCategoryPath() { return categoryPath; }
    public double getPrice()        { return price; }
    public int    getMaxStock()     { return maxStock; }
    public int    getQuantity()     { return quantity; }
    public double getSubtotal()     { return price * quantity; }

    // ── Mutations ─────────────────────────────────────────────────────────────

    public void increment() { quantity++; }
    public void decrement() { if (quantity > 1) quantity--; }
    public void setQuantity(int q) { this.quantity = q; }
}
