package com.pos.cashier.data.model;

import com.google.gson.annotations.SerializedName;
import java.util.List;

public class SaleResponse {
    private long   id;
    private String reference;

    @SerializedName("totalAmount")
    private double total;

    private String             cashierUsername;
    private String             status;
    private String             note;
    private String             createdAt;
    private List<SaleItemResponse> items;

    public long   getId()              { return id; }
    public String getReference()       { return reference; }
    public double getTotal()           { return total; }
    public String getCashierUsername() { return cashierUsername; }
    public String getStatus()          { return status; }
    public String getNote()            { return note; }
    public String getCreatedAt()       { return createdAt; }
    public List<SaleItemResponse> getItems() { return items; }
}
