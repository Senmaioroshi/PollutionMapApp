package com.example.mappollution;

import android.app.AlertDialog;
import android.content.Context;
import android.content.Intent;
import android.os.Bundle;
import android.preference.PreferenceManager;
import android.view.View;
import android.view.inputmethod.InputMethodManager;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import org.json.JSONArray;
import org.json.JSONObject;
import org.osmdroid.config.Configuration;
import org.osmdroid.events.MapEventsReceiver;
import org.osmdroid.tileprovider.tilesource.TileSourceFactory;
import org.osmdroid.util.GeoPoint;
import org.osmdroid.views.MapView;
import org.osmdroid.views.overlay.MapEventsOverlay;
import org.osmdroid.views.overlay.Marker;

import java.io.IOException;
import java.net.URLEncoder;
import java.util.List;
import java.util.Locale;

import okhttp3.Call;
import okhttp3.Callback;
import okhttp3.OkHttpClient;
import okhttp3.Request;
import okhttp3.Response;

public class MainActivity extends AppCompatActivity {

    private MapView mapView;
    private EditText searchEditText;
    private Button searchButton;
    private Button addMarkerButton;
    private Button openListButton;
    private Button deleteSelectedButton;
    private View closeInfoButton;

    private LinearLayout airInfoCard;

    private TextView airTitleText;
    private TextView airStatusText;
    private TextView airDetailsText;

    private MarkerDbHelper dbHelper;

    private boolean addMarkerMode = false;

    private Integer selectedMarkerId = null;
    private Marker selectedMapMarker = null;

    private final OkHttpClient client = new OkHttpClient();

    private final GeoPoint defaultPoint = new GeoPoint(59.3293, 18.0686);

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        Configuration.getInstance().load(
                getApplicationContext(),
                PreferenceManager.getDefaultSharedPreferences(getApplicationContext())
        );

        Configuration.getInstance().setUserAgentValue(getPackageName());

        setContentView(R.layout.activity_main);

        mapView = findViewById(R.id.mapView);
        searchEditText = findViewById(R.id.searchEditText);
        searchButton = findViewById(R.id.searchButton);
        addMarkerButton = findViewById(R.id.addMarkerButton);
        openListButton = findViewById(R.id.openListButton);
        deleteSelectedButton = findViewById(R.id.deleteSelectedButton);
        closeInfoButton = findViewById(R.id.closeInfoButton);

        airInfoCard = findViewById(R.id.airInfoCard);
        airTitleText = findViewById(R.id.airTitleText);
        airStatusText = findViewById(R.id.airStatusText);
        airDetailsText = findViewById(R.id.airDetailsText);

        dbHelper = new MarkerDbHelper(this);

        setupMap();
        setupMapTapListener();

        loadSavedMarkers();
        loadAirPollutionData(defaultPoint.getLatitude(), defaultPoint.getLongitude());

        searchButton.setOnClickListener(v -> {
            String address = searchEditText.getText().toString().trim();

            if (address.isEmpty()) {
                Toast.makeText(this, "Введите адрес", Toast.LENGTH_SHORT).show();
                return;
            }

            hideKeyboard();
            clearSelectedMarker();
            searchAddress(address);
        });

        addMarkerButton.setOnClickListener(v -> {
            addMarkerMode = true;
            clearSelectedMarker();

            airInfoCard.setVisibility(View.VISIBLE);
            airTitleText.setText("Добавление маркера");
            airStatusText.setText("Нажмите пальцем на нужное место на карте");
            airDetailsText.setText("");

            Toast.makeText(
                    this,
                    "Нажмите на карту, чтобы добавить маркер",
                    Toast.LENGTH_LONG
            ).show();
        });

        openListButton.setOnClickListener(v -> {
            Intent intent = new Intent(MainActivity.this, MarkerListActivity.class);
            startActivity(intent);
        });

        deleteSelectedButton.setOnClickListener(v -> deleteSelectedMarker());

        closeInfoButton.setOnClickListener(v -> airInfoCard.setVisibility(View.GONE));
    }

    private void setupMap() {
        mapView.setTileSource(TileSourceFactory.MAPNIK);
        mapView.setMultiTouchControls(true);
        mapView.setBuiltInZoomControls(false);

        mapView.getController().setZoom(10.0);
        mapView.getController().setCenter(defaultPoint);
    }

    private void setupMapTapListener() {
        MapEventsReceiver receiver = new MapEventsReceiver() {
            @Override
            public boolean singleTapConfirmedHelper(GeoPoint point) {
                if (addMarkerMode) {
                    addMarkerMode = false;
                    saveCustomMarker(point);
                    return true;
                }

                clearSelectedMarker();
                return false;
            }

            @Override
            public boolean longPressHelper(GeoPoint point) {
                return false;
            }
        };

        MapEventsOverlay overlay = new MapEventsOverlay(receiver);
        mapView.getOverlays().add(overlay);
    }

    private void searchAddress(String address) {
        try {
            String encodedAddress = URLEncoder.encode(address, "UTF-8");

            String url = "https://nominatim.openstreetmap.org/search"
                    + "?format=json"
                    + "&limit=1"
                    + "&q=" + encodedAddress;

            Request request = new Request.Builder()
                    .url(url)
                    .header("User-Agent", getPackageName())
                    .build();

            client.newCall(request).enqueue(new Callback() {
                @Override
                public void onFailure(Call call, IOException e) {
                    runOnUiThread(() ->
                            Toast.makeText(
                                    MainActivity.this,
                                    "Ошибка поиска адреса",
                                    Toast.LENGTH_SHORT
                            ).show()
                    );
                }

                @Override
                public void onResponse(Call call, Response response) throws IOException {
                    if (!response.isSuccessful() || response.body() == null) {
                        runOnUiThread(() ->
                                Toast.makeText(
                                        MainActivity.this,
                                        "Адрес не найден",
                                        Toast.LENGTH_SHORT
                                ).show()
                        );
                        return;
                    }

                    try {
                        String json = response.body().string();
                        JSONArray array = new JSONArray(json);

                        if (array.length() == 0) {
                            runOnUiThread(() ->
                                    Toast.makeText(
                                            MainActivity.this,
                                            "Адрес не найден",
                                            Toast.LENGTH_SHORT
                                    ).show()
                            );
                            return;
                        }

                        JSONObject obj = array.getJSONObject(0);

                        double lat = obj.getDouble("lat");
                        double lon = obj.getDouble("lon");

                        GeoPoint point = new GeoPoint(lat, lon);

                        runOnUiThread(() -> {
                            mapView.getController().setZoom(13.0);
                            mapView.getController().animateTo(point);
                            mapView.invalidate();
                        });

                        loadAirPollutionData(lat, lon);

                    } catch (Exception e) {
                        runOnUiThread(() ->
                                Toast.makeText(
                                        MainActivity.this,
                                        "Ошибка обработки адреса",
                                        Toast.LENGTH_SHORT
                                ).show()
                        );
                    }
                }
            });

        } catch (Exception e) {
            Toast.makeText(
                    this,
                    "Ошибка кодирования адреса",
                    Toast.LENGTH_SHORT
            ).show();
        }
    }

    private void saveCustomMarker(GeoPoint point) {
        airInfoCard.setVisibility(View.VISIBLE);
        airTitleText.setText("Добавление маркера");
        airStatusText.setText("Получаю краткий адрес точки...");
        airDetailsText.setText("");

        Toast.makeText(this, "Получаю адрес точки...", Toast.LENGTH_SHORT).show();

        String url = String.format(
                Locale.US,
                "https://nominatim.openstreetmap.org/reverse"
                        + "?format=jsonv2"
                        + "&lat=%f"
                        + "&lon=%f",
                point.getLatitude(),
                point.getLongitude()
        );

        Request request = new Request.Builder()
                .url(url)
                .header("User-Agent", getPackageName())
                .build();

        client.newCall(request).enqueue(new Callback() {
            @Override
            public void onFailure(Call call, IOException e) {
                runOnUiThread(() -> saveMarkerToDb("Мой маркер", point));
            }

            @Override
            public void onResponse(Call call, Response response) throws IOException {
                if (!response.isSuccessful() || response.body() == null) {
                    runOnUiThread(() -> saveMarkerToDb("Мой маркер", point));
                    return;
                }

                try {
                    String json = response.body().string();
                    JSONObject root = new JSONObject(json);

                    String title = createShortAddress(root);

                    runOnUiThread(() -> saveMarkerToDb(title, point));

                } catch (Exception e) {
                    runOnUiThread(() -> saveMarkerToDb("Мой маркер", point));
                }
            }
        });
    }

    private void saveMarkerToDb(String title, GeoPoint point) {
        long result = dbHelper.addMarker(
                title,
                point.getLatitude(),
                point.getLongitude()
        );

        if (result != -1) {
            Toast.makeText(this, "Маркер сохранён", Toast.LENGTH_SHORT).show();
            loadSavedMarkers();
            loadAirPollutionData(point.getLatitude(), point.getLongitude());
        } else {
            airInfoCard.setVisibility(View.VISIBLE);
            airTitleText.setText("Ошибка");
            airStatusText.setText("Не удалось сохранить маркер");
            airDetailsText.setText("");

            Toast.makeText(this, "Ошибка сохранения маркера", Toast.LENGTH_SHORT).show();
        }
    }

    private String createShortAddress(JSONObject root) {
        try {
            if (!root.has("address")) {
                return getFirstPartOfDisplayName(root);
            }

            JSONObject address = root.getJSONObject("address");

            String road = address.optString("road", "");
            String houseNumber = address.optString("house_number", "");

            String city = address.optString(
                    "city",
                    address.optString(
                            "town",
                            address.optString(
                                    "village",
                                    address.optString("municipality", "")
                            )
                    )
            );

            String name = address.optString(
                    "amenity",
                    address.optString(
                            "building",
                            address.optString("shop", "")
                    )
            );

            StringBuilder result = new StringBuilder();

            if (!name.isEmpty()) {
                result.append(name);
            }

            if (!road.isEmpty()) {
                if (result.length() > 0) {
                    result.append(", ");
                }

                result.append(road);

                if (!houseNumber.isEmpty()) {
                    result.append(" ").append(houseNumber);
                }
            }

            if (!city.isEmpty()) {
                if (result.length() > 0) {
                    result.append(" — ");
                }

                result.append(city);
            }

            if (result.length() == 0) {
                return getFirstPartOfDisplayName(root);
            }

            return result.toString();

        } catch (Exception e) {
            return "Мой маркер";
        }
    }

    private String getFirstPartOfDisplayName(JSONObject root) {
        String displayName = root.optString("display_name", "Мой маркер");

        if (displayName == null || displayName.trim().isEmpty()) {
            return "Мой маркер";
        }

        String[] parts = displayName.split(",");

        if (parts.length > 0 && !parts[0].trim().isEmpty()) {
            return parts[0].trim();
        }

        return displayName;
    }

    private void loadSavedMarkers() {
        removeOldSavedMarkers();

        List<SavedMarker> markers = dbHelper.getAllMarkers();

        for (SavedMarker savedMarker : markers) {
            Marker marker = new Marker(mapView);

            marker.setPosition(new GeoPoint(
                    savedMarker.getLatitude(),
                    savedMarker.getLongitude()
            ));

            marker.setTitle(savedMarker.getTitle());
            marker.setSubDescription("Добавлено: " + savedMarker.getCreatedAt());
            marker.setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_BOTTOM);
            marker.setRelatedObject("saved_marker_" + savedMarker.getId());

            marker.setOnMarkerClickListener((clickedMarker, mapView) -> {
                selectedMarkerId = savedMarker.getId();
                selectedMapMarker = clickedMarker;

                deleteSelectedButton.setVisibility(View.VISIBLE);

                clickedMarker.showInfoWindow();

                GeoPoint p = clickedMarker.getPosition();

                airInfoCard.setVisibility(View.VISIBLE);
                airTitleText.setText(savedMarker.getTitle());
                airStatusText.setText("Маркер выбран");
                airDetailsText.setText("Можно удалить этот маркер кнопкой сверху.");

                loadAirPollutionData(p.getLatitude(), p.getLongitude());

                return true;
            });

            mapView.getOverlays().add(marker);
        }

        mapView.invalidate();
    }

    private void deleteSelectedMarker() {
        if (selectedMarkerId == null) {
            Toast.makeText(this, "Сначала выберите маркер на карте", Toast.LENGTH_SHORT).show();
            return;
        }

        new AlertDialog.Builder(this)
                .setTitle("Удалить маркер?")
                .setMessage("Выбранный маркер будет удалён с карты и из базы.")
                .setPositiveButton("Удалить", (dialog, which) -> {
                    dbHelper.deleteMarker(selectedMarkerId);

                    if (selectedMapMarker != null) {
                        mapView.getOverlays().remove(selectedMapMarker);
                    }

                    clearSelectedMarker();

                    mapView.invalidate();

                    Toast.makeText(this, "Маркер удалён", Toast.LENGTH_SHORT).show();
                })
                .setNegativeButton("Отмена", null)
                .show();
    }

    private void clearSelectedMarker() {
        selectedMarkerId = null;
        selectedMapMarker = null;
        deleteSelectedButton.setVisibility(View.GONE);
        airInfoCard.setVisibility(View.GONE);
    }

    private void loadAirPollutionData(double lat, double lon) {
        runOnUiThread(() -> {
            airInfoCard.setVisibility(View.VISIBLE);
            airTitleText.setText("Качество воздуха");
            airStatusText.setText("Загрузка данных...");
            airDetailsText.setText("");
        });

        String url = String.format(
                Locale.US,
                "https://air-quality-api.open-meteo.com/v1/air-quality"
                        + "?latitude=%f"
                        + "&longitude=%f"
                        + "&current=european_aqi,pm10,pm2_5,carbon_monoxide,nitrogen_dioxide,sulphur_dioxide,ozone"
                        + "&timezone=auto",
                lat,
                lon
        );

        Request request = new Request.Builder()
                .url(url)
                .header("User-Agent", getPackageName())
                .build();

        client.newCall(request).enqueue(new Callback() {
            @Override
            public void onFailure(Call call, IOException e) {
                runOnUiThread(() -> {
                    airInfoCard.setVisibility(View.VISIBLE);
                    airTitleText.setText("Качество воздуха");
                    airStatusText.setText("Не удалось загрузить данные");
                    airDetailsText.setText("Проверьте интернет-соединение.");
                });
            }

            @Override
            public void onResponse(Call call, Response response) throws IOException {
                if (!response.isSuccessful() || response.body() == null) {
                    runOnUiThread(() -> {
                        airInfoCard.setVisibility(View.VISIBLE);
                        airTitleText.setText("Качество воздуха");
                        airStatusText.setText("Нет данных загрязнения воздуха");
                        airDetailsText.setText("");
                    });
                    return;
                }

                try {
                    String json = response.body().string();
                    JSONObject root = new JSONObject(json);

                    if (!root.has("current")) {
                        runOnUiThread(() -> {
                            airInfoCard.setVisibility(View.VISIBLE);
                            airTitleText.setText("Качество воздуха");
                            airStatusText.setText("Данные загрязнения не найдены");
                            airDetailsText.setText("");
                        });
                        return;
                    }

                    JSONObject current = root.getJSONObject("current");

                    int europeanAqi = current.optInt("european_aqi", -1);
                    double pm10 = current.optDouble("pm10", -1);
                    double pm25 = current.optDouble("pm2_5", -1);
                    double co = current.optDouble("carbon_monoxide", -1);
                    double no2 = current.optDouble("nitrogen_dioxide", -1);
                    double so2 = current.optDouble("sulphur_dioxide", -1);
                    double ozone = current.optDouble("ozone", -1);

                    String level = getAqiLevel(europeanAqi);

                    runOnUiThread(() -> {
                        removeOldPollutionMarkers();

                        airInfoCard.setVisibility(View.VISIBLE);
                        airTitleText.setText("Качество воздуха рядом с точкой");
                        airStatusText.setText("Индекс: " + europeanAqi + " — " + level);
                        airDetailsText.setText(
                                "PM10: " + pm10 + " μg/m³\n"
                                        + "PM2.5: " + pm25 + " μg/m³\n"
                                        + "CO: " + co + " μg/m³\n"
                                        + "NO2: " + no2 + " μg/m³\n"
                                        + "SO2: " + so2 + " μg/m³\n"
                                        + "O3: " + ozone + " μg/m³"
                        );
                    });

                } catch (Exception e) {
                    runOnUiThread(() -> {
                        airInfoCard.setVisibility(View.VISIBLE);
                        airTitleText.setText("Качество воздуха");
                        airStatusText.setText("Ошибка чтения данных");
                        airDetailsText.setText("Сервер вернул данные в неожиданном формате.");
                    });
                }
            }
        });
    }

    private String getAqiLevel(int aqi) {
        if (aqi < 0) return "нет данных";
        if (aqi <= 20) return "хорошо";
        if (aqi <= 40) return "нормально";
        if (aqi <= 60) return "средне";
        if (aqi <= 80) return "плохо";
        if (aqi <= 100) return "очень плохо";
        return "крайне плохо";
    }

    private void removeOldSavedMarkers() {
        for (int i = mapView.getOverlays().size() - 1; i >= 0; i--) {
            if (mapView.getOverlays().get(i) instanceof Marker) {
                Marker marker = (Marker) mapView.getOverlays().get(i);

                Object relatedObject = marker.getRelatedObject();

                if (relatedObject != null
                        && relatedObject.toString().startsWith("saved_marker_")) {
                    mapView.getOverlays().remove(i);
                }
            }
        }
    }

    private void removeOldPollutionMarkers() {
        for (int i = mapView.getOverlays().size() - 1; i >= 0; i--) {
            if (mapView.getOverlays().get(i) instanceof Marker) {
                Marker marker = (Marker) mapView.getOverlays().get(i);

                if ("pollution".equals(marker.getRelatedObject())) {
                    mapView.getOverlays().remove(i);
                }
            }
        }
    }

    private void hideKeyboard() {
        try {
            InputMethodManager imm =
                    (InputMethodManager) getSystemService(Context.INPUT_METHOD_SERVICE);

            imm.hideSoftInputFromWindow(searchEditText.getWindowToken(), 0);
        } catch (Exception ignored) {
        }
    }

    @Override
    protected void onNewIntent(Intent intent) {
        super.onNewIntent(intent);
        setIntent(intent);
        handleIntentExtras(intent);
    }

    private void handleIntentExtras(Intent intent) {
        if (intent.hasExtra("lat") && intent.hasExtra("lon")) {
            double lat = intent.getDoubleExtra("lat", 0.0);
            double lon = intent.getDoubleExtra("lon", 0.0);
            GeoPoint point = new GeoPoint(lat, lon);

            mapView.getController().setZoom(14.0);
            mapView.getController().animateTo(point);
            loadAirPollutionData(lat, lon);
        }
    }

    @Override
    protected void onResume() {
        super.onResume();

        if (mapView != null) {
            mapView.onResume();
            handleIntentExtras(getIntent());
            clearSelectedMarker();
            loadSavedMarkers();
        }
    }

    @Override
    protected void onPause() {
        super.onPause();

        if (mapView != null) {
            mapView.onPause();
        }
    }
}