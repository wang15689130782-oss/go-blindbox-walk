package com.example.go.db;

import android.content.Context;
import androidx.room.Database;
import androidx.room.Room;

@Database(entities = {Journey.class}, version = 1, exportSchema = false)
public abstract class AppDb extends androidx.room.RoomDatabase {
    private static volatile AppDb sInstance;

    public abstract JourneyDao journeyDao();

    public static AppDb get(Context ctx) {
        if (sInstance == null) {
            synchronized (AppDb.class) {
                if (sInstance == null) {
                    sInstance = Room.databaseBuilder(ctx.getApplicationContext(),
                                    AppDb.class, "go.db")
                            .allowMainThreadQueries()
                            .build();
                }
            }
        }
        return sInstance;
    }
}
