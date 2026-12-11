package com.example.go.data;

import com.google.gson.annotations.SerializedName;
import java.io.Serializable;

public class Poi implements Serializable {
    @SerializedName("id")
    public String id;

    @SerializedName("name")
    public String name;

    @SerializedName("address")
    public String address;

    @SerializedName("type")
    public String type;

    @SerializedName("typecode")
    public String typecode;

    @SerializedName("location")
    public String location;

    @SerializedName("distance")
    public String distance;

    @SerializedName("adname")
    public String district;

    @SerializedName("cityname")
    public String city;

    @SerializedName("pname")
    public String province;

    @SerializedName("photos")
    public PhotoList photos;

    @SerializedName("biz_ext")
    public BizExt bizExt;

    public static class PhotoList extends java.util.ArrayList<Photo> implements Serializable {
        public String firstUrl() {
            return isEmpty() ? null : get(0).url;
        }
    }

    public static class Photo implements Serializable {
        @SerializedName("url")
        public String url;
    }

    public static class BizExt implements Serializable {

        @SerializedName("cost")
        public transient Object cost;

        @SerializedName("rating")
        public transient Object rating;

        @SerializedName("opentime2")
        public transient Object openTime;
    }

    public double lng() {
        return Double.parseDouble(location.split(",")[0]);
    }

    public double lat() {
        return Double.parseDouble(location.split(",")[1]);
    }
}
