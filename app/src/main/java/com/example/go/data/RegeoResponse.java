package com.example.go.data;

import com.google.gson.annotations.SerializedName;
import java.io.Serializable;

public class RegeoResponse {

    @SerializedName("status")
    public String status;

    @SerializedName("info")
    public String info;

    @SerializedName("regeocode")
    public Regeocode regeocode;

    public static class Regeocode implements Serializable {

        @SerializedName("formatted_address")
        public String formatted_address;

        @SerializedName("addressComponent")
        public AddressComponent component;
    }

    public static class AddressComponent implements Serializable {

        @SerializedName("province")
        public Object province;

        @SerializedName("city")
        public Object city;

        @SerializedName("district")
        public Object district;

        @SerializedName("streetNumber")
        public StreetNumber streetNumber;
    }

    public static class StreetNumber implements Serializable {

        @SerializedName("street")
        public String street;

        @SerializedName("number")
        public String number;
    }
}
