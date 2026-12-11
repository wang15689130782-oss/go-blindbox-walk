package com.example.go.db;

import androidx.room.Dao;
import androidx.room.Delete;
import androidx.room.Insert;
import androidx.room.Query;
import java.util.List;

@Dao
public interface JourneyDao {
    @Insert
    long insert(Journey j);

    @Delete
    void delete(Journey j);

    @Query("UPDATE journey SET arrived = 1 WHERE id = :id")
    void markArrived(long id);

    @Query("SELECT * FROM journey ORDER BY time DESC")
    List<Journey> all();

    @Query("SELECT * FROM journey WHERE arrived = 0 ORDER BY time DESC LIMIT 1")
    Journey latestUnfinished();

    @Query("SELECT * FROM journey WHERE poi_id = :poiId AND arrived = 1 LIMIT 1")
    Journey findArrivedByPoi(String poiId);

    @Query("SELECT DISTINCT poi_id FROM journey")
    List<String> drawnPoiIds();
}
