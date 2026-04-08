package com.pos.cashier.data.model;

import com.google.gson.annotations.SerializedName;

public class ItemResponse {
    private long    id;
    private String  sku;
    private String  name;
    private String  description;
    private double  price;

    @SerializedName("categoryName")
    private String  categoryName;

    /**
     * Full hierarchy path built by the backend, e.g. "Apple › Screens › iPhone 15 Pro".
     * Null when the item has no category assigned.
     */
    @SerializedName("categoryPath")
    private String  categoryPath;

    private String  barcode;
    private String  barcodeType;
    private boolean active;

    // Stock quantity returned by barcode-lookup endpoint
    private int     stock;

    public long    getId()           { return id; }
    public String  getSku()          { return sku; }
    public String  getName()         { return name; }
    public String  getDescription()  { return description; }
    public double  getPrice()        { return price; }
    public String  getCategoryName() { return categoryName; }
    public String  getCategoryPath() { return categoryPath; }
    public String  getBarcode()      { return barcode; }
    public String  getBarcodeType()  { return barcodeType; }
    public boolean isActive()        { return active; }
    public int     getStock()        { return stock; }
}
