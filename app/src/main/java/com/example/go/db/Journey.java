package com.example.go.db;

import androidx.room.ColumnInfo;
import androidx.room.Entity;
import androidx.room.PrimaryKey;

@Entity(tableName = "journey")
public class Journey {
    @PrimaryKey(autoGenerate = true)
    public long id;

    @ColumnInfo(name = "time")
    public long time;

    @ColumnInfo(name = "poi_id")
    public String poiId;

    @ColumnInfo(name = "name")
    public String name;

    @ColumnInfo(name = "address")
    public String address;

    @ColumnInfo(name = "type")
    public String type;

    @ColumnInfo(name = "lng")
    public double lng;

    @ColumnInfo(name = "lat")
    public double lat;

    @ColumnInfo(name = "distance_m")
    public int distanceM;

    @ColumnInfo(name = "arrived")
    public boolean arrived;
}
