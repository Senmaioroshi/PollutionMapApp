package com.example.mappollution;
import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteOpenHelper;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Locale;
public class MarkerDbHelper extends SQLiteOpenHelper {

    private static final String DB_NAME = "markers.db";
    private static final int DB_VERSION = 1;

    private static final String TABLE_MARKERS = "markers";

    private static final String COL_ID = "id";
    private static final String COL_TITLE = "title";
    private static final String COL_LAT = "latitude";
    private static final String COL_LON = "longitude";
    private static final String COL_CREATED_AT = "created_at";

    public MarkerDbHelper(Context context) {
        super(context, DB_NAME, null, DB_VERSION);
    }

    @Override
    public void onCreate(SQLiteDatabase db) {
        String sql = "CREATE TABLE " + TABLE_MARKERS + " (" +
                COL_ID + " INTEGER PRIMARY KEY AUTOINCREMENT, " +
                COL_TITLE + " TEXT, " +
                COL_LAT + " REAL, " +
                COL_LON + " REAL, " +
                COL_CREATED_AT + " TEXT" +
                ")";

        db.execSQL(sql);
    }

    @Override
    public void onUpgrade(SQLiteDatabase db, int oldVersion, int newVersion) {
        db.execSQL("DROP TABLE IF EXISTS " + TABLE_MARKERS);
        onCreate(db);
    }

    public long addMarker(String title, double latitude, double longitude) {
        SQLiteDatabase db = getWritableDatabase();

        String createdAt = new SimpleDateFormat(
                "dd.MM.yyyy HH:mm",
                Locale.getDefault()
        ).format(new Date());

        ContentValues values = new ContentValues();
        values.put(COL_TITLE, title);
        values.put(COL_LAT, latitude);
        values.put(COL_LON, longitude);
        values.put(COL_CREATED_AT, createdAt);

        return db.insert(TABLE_MARKERS, null, values);
    }

    public List<SavedMarker> getAllMarkers() {
        List<SavedMarker> markers = new ArrayList<>();

        SQLiteDatabase db = getReadableDatabase();

        Cursor cursor = db.query(
                TABLE_MARKERS,
                null,
                null,
                null,
                null,
                null,
                COL_ID + " DESC"
        );

        if (cursor != null) {
            while (cursor.moveToNext()) {
                int id = cursor.getInt(cursor.getColumnIndexOrThrow(COL_ID));
                String title = cursor.getString(cursor.getColumnIndexOrThrow(COL_TITLE));
                double lat = cursor.getDouble(cursor.getColumnIndexOrThrow(COL_LAT));
                double lon = cursor.getDouble(cursor.getColumnIndexOrThrow(COL_LON));
                String createdAt = cursor.getString(cursor.getColumnIndexOrThrow(COL_CREATED_AT));

                markers.add(new SavedMarker(id, title, lat, lon, createdAt));
            }

            cursor.close();
        }

        return markers;
    }

    public void deleteMarker(int id) {
        SQLiteDatabase db = getWritableDatabase();

        db.delete(
                TABLE_MARKERS,
                COL_ID + " = ?",
                new String[]{String.valueOf(id)}
        );
    }
}