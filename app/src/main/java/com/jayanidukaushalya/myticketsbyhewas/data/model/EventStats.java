package com.jayanidukaushalya.myticketsbyhewas.data.model;

import com.google.gson.annotations.SerializedName;

public class EventStats {

    @SerializedName("totalSold")
    private int totalSold;

    @SerializedName("totalScanned")
    private int totalScanned;

    public int getTotalSold() {
        return totalSold;
    }

    public int getTotalScanned() {
        return totalScanned;
    }
}
