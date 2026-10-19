package com.jayanidukaushalya.myticketsbyhewas.data.model;

import com.google.gson.annotations.SerializedName;

public class ConfirmPurchaseRequest {

    @SerializedName("orderSessionId")
    private final String orderSessionId;

    public ConfirmPurchaseRequest(String orderSessionId) {
        this.orderSessionId = orderSessionId;
    }

    public String getOrderSessionId() {
        return orderSessionId;
    }
}
