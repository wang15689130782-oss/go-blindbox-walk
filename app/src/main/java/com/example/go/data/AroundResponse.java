package com.example.go.data;

import com.google.gson.annotations.SerializedName;
import java.util.List;

public class AroundResponse {
    @SerializedName("status")
    public String status;

    @SerializedName("info")
    public String info;

    @SerializedName("infocode")
    public String infocode;

    @SerializedName("count")
    public String count;

    @SerializedName("pois")
    public List<Poi> pois;

    public boolean ok() {
        return "1".equals(status) && pois != null && !pois.isEmpty();
    }
}
