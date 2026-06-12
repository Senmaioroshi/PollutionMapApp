package com.example.mappollution;

import android.app.AlertDialog;
import android.os.Bundle;
import android.view.Gravity;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import java.util.List;

public class MarkerListActivity extends AppCompatActivity {

    private TextView backButton;
    private TextView emptyTextView;
    private LinearLayout markerContainer;

    private MarkerDbHelper dbHelper;
    private List<SavedMarker> markers;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_marker_list);

        backButton = findViewById(R.id.backButton);
        emptyTextView = findViewById(R.id.emptyTextView);
        markerContainer = findViewById(R.id.markerContainer);

        dbHelper = new MarkerDbHelper(this);

        backButton.setOnClickListener(v -> finish());

        loadMarkers();
    }

    private void loadMarkers() {
        markerContainer.removeAllViews();

        markers = dbHelper.getAllMarkers();

        if (markers.isEmpty()) {
            emptyTextView.setVisibility(TextView.VISIBLE);
            return;
        }

        emptyTextView.setVisibility(TextView.GONE);

        for (SavedMarker marker : markers) {
            addMarkerCard(marker);
        }
    }

    private void addMarkerCard(SavedMarker marker) {
        LinearLayout card = new LinearLayout(this);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setPadding(dp(18), dp(16), dp(18), dp(16));
        card.setBackgroundResource(R.drawable.bg_info_card);
        card.setClickable(true);
        card.setFocusable(true);

        LinearLayout.LayoutParams cardParams = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
        );
        cardParams.setMargins(0, 0, 0, dp(12));
        card.setLayoutParams(cardParams);

        card.setOnClickListener(v -> {
            android.content.Intent intent = new android.content.Intent(this, MainActivity.class);
            intent.putExtra("lat", marker.getLatitude());
            intent.putExtra("lon", marker.getLongitude());
            intent.addFlags(android.content.Intent.FLAG_ACTIVITY_REORDER_TO_FRONT);
            startActivity(intent);
            finish();
        });

        TextView titleText = new TextView(this);
        titleText.setText(marker.getTitle());
        titleText.setTextColor(0xFF111827);
        titleText.setTextSize(18);
        titleText.setTypeface(null, android.graphics.Typeface.BOLD);

        TextView dateText = new TextView(this);
        dateText.setText("Добавлено: " + marker.getCreatedAt());
        dateText.setTextColor(0xFF1F2937);
        dateText.setTextSize(14);
        dateText.setPadding(0, dp(6), 0, dp(12));

        Button deleteButton = new Button(this);
        deleteButton.setText("Удалить");
        deleteButton.setTextColor(0xFFFFFFFF);
        deleteButton.setTextSize(15);
        deleteButton.setAllCaps(false);
        deleteButton.setBackgroundResource(R.drawable.bg_delete_button);

        LinearLayout.LayoutParams deleteParams = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                dp(46)
        );
        deleteButton.setLayoutParams(deleteParams);
        deleteButton.setGravity(Gravity.CENTER);

        deleteButton.setOnClickListener(v -> {
            new AlertDialog.Builder(this)
                    .setTitle("Удалить маркер?")
                    .setMessage(marker.getTitle())
                    .setPositiveButton("Удалить", (dialog, which) -> {
                        dbHelper.deleteMarker(marker.getId());
                        Toast.makeText(this, "Маркер удалён", Toast.LENGTH_SHORT).show();
                        loadMarkers();
                    })
                    .setNegativeButton("Отмена", null)
                    .show();
        });

        card.addView(titleText);
        card.addView(dateText);
        card.addView(deleteButton);

        markerContainer.addView(card);
    }

    private int dp(int value) {
        return (int) (value * getResources().getDisplayMetrics().density);
    }
}