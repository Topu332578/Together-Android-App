package com.example.together;

import android.Manifest;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.graphics.Color;
import android.graphics.Typeface;
import android.location.Address;
import android.location.Geocoder;
import android.location.Location;
import android.location.LocationListener;
import android.location.LocationManager;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.Gravity;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.EdgeToEdge;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.cardview.widget.CardView;
import androidx.core.app.ActivityCompat;
import androidx.core.content.ContextCompat;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

import com.android.volley.Request;
import com.android.volley.RequestQueue;
import com.android.volley.toolbox.StringRequest;
import com.android.volley.toolbox.Volley;

import org.json.JSONArray;
import org.json.JSONObject;

import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

public class InstantRideActivity extends AppCompatActivity {

    EditText etCurrentLocation, etDestination;
    Button btnSearchRideNow;
    TextView tvMatchStatus;
    LinearLayout llMatchedPartnersContainer;

    String myPhone = "";
    double currentLat = 0.0;
    double currentLng = 0.0;
    boolean isSearchingActive = false;

    private LocationManager locationManager;
    private LocationListener locationListener;
    private Handler autoRefreshHandler = new Handler(Looper.getMainLooper());
    private Runnable autoRefreshRunnable;

    private static final int LOCATION_PERMISSION_CODE = 303;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_instant_ride);

        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main), (v, insets) -> {
            Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom);
            return insets;
        });

        etCurrentLocation = findViewById(R.id.etCurrentLocation);
        etDestination = findViewById(R.id.etDestination);
        btnSearchRideNow = findViewById(R.id.btnSearchRideNow);
        tvMatchStatus = findViewById(R.id.tvMatchStatus);
        llMatchedPartnersContainer = findViewById(R.id.llMatchedPartnersContainer);

        SharedPreferences prefs = getSharedPreferences("UserPrefs", MODE_PRIVATE);
        myPhone = prefs.getString("logged_phone", "");

        checkPermissionAndDetectLocation();

        btnSearchRideNow.setOnClickListener(v -> {
            String dest = etDestination.getText().toString().trim();
            if (dest.isEmpty()) {
                Toast.makeText(this, "Please enter your destination!", Toast.LENGTH_SHORT).show();
                etDestination.requestFocus();
                return;
            }
            if (currentLat == 0.0 && currentLng == 0.0) {
                Toast.makeText(this, "Waiting for GPS location... Please turn on Location.", Toast.LENGTH_LONG).show();
                checkPermissionAndDetectLocation();
                return;
            }

            isSearchingActive = true;
            tvMatchStatus.setText("🔄 Searching partners within 100 meters...");
            searchRidePartnersOnServer();
            startAutoPolling();
        });
    }

    private void checkPermissionAndDetectLocation() {
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.ACCESS_FINE_LOCATION) != PackageManager.PERMISSION_GRANTED) {
            ActivityCompat.requestPermissions(this, new String[]{Manifest.permission.ACCESS_FINE_LOCATION}, LOCATION_PERMISSION_CODE);
        } else {
            fetchCurrentLocationAndAddress();
        }
    }

    @Override
    public void onRequestPermissionsResult(int requestCode, @NonNull String[] permissions, @NonNull int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);
        if (requestCode == LOCATION_PERMISSION_CODE && grantResults.length > 0 && grantResults[0] == PackageManager.PERMISSION_GRANTED) {
            fetchCurrentLocationAndAddress();
        }
    }

    private void fetchCurrentLocationAndAddress() {
        if (ActivityCompat.checkSelfPermission(this, Manifest.permission.ACCESS_FINE_LOCATION) != PackageManager.PERMISSION_GRANTED) {
            return;
        }

        locationManager = (LocationManager) getSystemService(LOCATION_SERVICE);
        Location loc = locationManager.getLastKnownLocation(LocationManager.GPS_PROVIDER);
        if (loc == null) loc = locationManager.getLastKnownLocation(LocationManager.NETWORK_PROVIDER);
        if (loc == null) loc = locationManager.getLastKnownLocation(LocationManager.PASSIVE_PROVIDER);

        if (loc != null) {
            updateLocationFields(loc.getLatitude(), loc.getLongitude());
        }

        locationListener = new LocationListener() {
            @Override
            public void onLocationChanged(@NonNull Location location) {
                updateLocationFields(location.getLatitude(), location.getLongitude());
            }
        };

        try {
            locationManager.requestLocationUpdates(LocationManager.GPS_PROVIDER, 4000, 2, locationListener);
            locationManager.requestLocationUpdates(LocationManager.NETWORK_PROVIDER, 4000, 2, locationListener);
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    private void updateLocationFields(double lat, double lng) {
        currentLat = lat;
        currentLng = lng;

        new Thread(() -> {
            String addressText = String.format(Locale.US, "%.5f, %.5f", lat, lng);
            try {
                Geocoder geocoder = new Geocoder(InstantRideActivity.this, Locale.getDefault());
                List<Address> addresses = geocoder.getFromLocation(lat, lng, 1);
                if (addresses != null && !addresses.isEmpty()) {
                    Address addr = addresses.get(0);
                    String line = addr.getAddressLine(0);
                    if (line != null && !line.isEmpty()) {
                        addressText = line;
                    }
                }
            } catch (Exception ignored) {
            }

            final String finalAddress = addressText;
            runOnUiThread(() -> {
                if (etCurrentLocation.getText().toString().isEmpty() || etCurrentLocation.getText().toString().contains(",")) {
                    etCurrentLocation.setText(finalAddress);
                }
            });
        }).start();
    }

    private void startAutoPolling() {
        if (autoRefreshRunnable != null) {
            autoRefreshHandler.removeCallbacks(autoRefreshRunnable);
        }
        autoRefreshRunnable = new Runnable() {
            @Override
            public void run() {
                if (isSearchingActive) {
                    searchRidePartnersOnServer();
                    autoRefreshHandler.postDelayed(this, 5000);
                }
            }
        };
        autoRefreshHandler.postDelayed(autoRefreshRunnable, 5000);
    }

    private void searchRidePartnersOnServer() {
        String currentAddr = etCurrentLocation.getText().toString().trim();
        String destination = etDestination.getText().toString().trim();
        if (destination.isEmpty()) return;

        String url = "http://192.168.43.205/ride_matching/search_instant_ride.php";
        RequestQueue queue = Volley.newRequestQueue(this);

        StringRequest request = new StringRequest(Request.Method.POST, url,
                response -> {
                    try {
                        JSONObject json = new JSONObject(response);
                        if (json.getString("status").equals("success")) {
                            JSONArray matches = json.getJSONArray("matches");
                            displayMatchedPartners(matches);
                        }
                    } catch (Exception e) {
                        e.printStackTrace();
                    }
                },
                error -> tvMatchStatus.setText("⚠️ Connection error! Check server/Wi-Fi.")) {
            @Override
            protected Map<String, String> getParams() {
                Map<String, String> params = new HashMap<>();
                params.put("phone", myPhone);
                params.put("current_address", currentAddr);
                params.put("latitude", String.valueOf(currentLat));
                params.put("longitude", String.valueOf(currentLng));
                params.put("destination", destination);
                return params;
            }
        };
        queue.add(request);
    }

    private void displayMatchedPartners(JSONArray matches) {
        llMatchedPartnersContainer.removeAllViews();

        if (matches.length() == 0) {
            tvMatchStatus.setText("⏳ No partner within 100m yet. Auto-checking every 5s...");
            tvMatchStatus.setTextColor(Color.parseColor("#E65100"));
            return;
        }

        tvMatchStatus.setText("✅ Found " + matches.length() + " Ride Partner(s) within 100m!");
        tvMatchStatus.setTextColor(Color.parseColor("#2E7D32"));

        for (int i = 0; i < matches.length(); i++) {
            try {
                JSONObject user = matches.getJSONObject(i);
                String firstName = user.optString("first_name", "");
                String lastName = user.optString("last_name", "");
                String fullName = (firstName + " " + lastName).trim();
                String partnerPhone = user.optString("phone", "");
                String bloodGroup = user.optString("blood_group", "");
                String distance = user.optString("distance_meters", "0");
                String dest = user.optString("destination", "");

                CardView card = new CardView(this);
                LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(
                        LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
                params.setMargins(2, 10, 2, 10);
                card.setLayoutParams(params);
                card.setRadius(24f);
                card.setCardElevation(5f);
                card.setCardBackgroundColor(Color.WHITE);

                LinearLayout container = new LinearLayout(this);
                container.setOrientation(LinearLayout.VERTICAL);
                container.setPadding(32, 28, 32, 28);

                // Top Row: Name + Distance Badge + Blood Group Badge
                LinearLayout topRow = new LinearLayout(this);
                topRow.setOrientation(LinearLayout.HORIZONTAL);
                topRow.setGravity(Gravity.CENTER_VERTICAL);

                TextView tvName = new TextView(this);
                tvName.setText("👤 " + (fullName.isEmpty() ? partnerPhone : fullName));
                tvName.setTextSize(18f);
                tvName.setTypeface(null, Typeface.BOLD);
                tvName.setTextColor(Color.parseColor("#111111"));
                tvName.setLayoutParams(new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));

                TextView tvDistBadge = new TextView(this);
                tvDistBadge.setText("📍 " + distance + "m");
                tvDistBadge.setTextSize(12f);
                tvDistBadge.setTypeface(null, Typeface.BOLD);
                tvDistBadge.setTextColor(Color.parseColor("#2E7D32"));
                tvDistBadge.setBackgroundColor(Color.parseColor("#E8F5E9"));
                tvDistBadge.setPadding(16, 8, 16, 8);

                TextView tvBloodBadge = new TextView(this);
                tvBloodBadge.setText("🩸 " + bloodGroup);
                tvBloodBadge.setTextSize(12f);
                tvBloodBadge.setTypeface(null, Typeface.BOLD);
                tvBloodBadge.setTextColor(Color.parseColor("#C62828"));
                tvBloodBadge.setBackgroundColor(Color.parseColor("#FFEBEE"));
                tvBloodBadge.setPadding(16, 8, 16, 8);
                LinearLayout.LayoutParams bloodParams = new LinearLayout.LayoutParams(
                        LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT);
                bloodParams.setMarginStart(12);
                tvBloodBadge.setLayoutParams(bloodParams);

                topRow.addView(tvName);
                topRow.addView(tvDistBadge);
                if (!bloodGroup.isEmpty()) {
                    topRow.addView(tvBloodBadge);
                }

                // Phone Row
                TextView tvPhone = new TextView(this);
                tvPhone.setText("📞 " + partnerPhone);
                tvPhone.setTextSize(14f);
                tvPhone.setTextColor(Color.parseColor("#333333"));
                tvPhone.setPadding(0, 10, 0, 6);

                // Only Going to Info
                TextView tvRouteInfo = new TextView(this);
                tvRouteInfo.setText("🏁 Going to: " + dest);
                tvRouteInfo.setTextSize(14f);
                tvRouteInfo.setTextColor(Color.parseColor("#444444"));
                tvRouteInfo.setPadding(0, 4, 0, 12);

                // Bottom Right: View Full Profile ->
                TextView tvViewProfile = new TextView(this);
                tvViewProfile.setText("View Full Profile →");
                tvViewProfile.setTextSize(14f);
                tvViewProfile.setTypeface(null, Typeface.BOLD);
                tvViewProfile.setTextColor(Color.parseColor("#2E7D32"));
                tvViewProfile.setGravity(Gravity.END);

                container.addView(topRow);
                container.addView(tvPhone);
                container.addView(tvRouteInfo);
                container.addView(tvViewProfile);

                card.addView(container);

                card.setOnClickListener(v -> {
                    Intent profileIntent = new Intent(InstantRideActivity.this, Profile.class);
                    profileIntent.putExtra("target_phone", partnerPhone);
                    startActivity(profileIntent);
                });

                llMatchedPartnersContainer.addView(card);
            } catch (Exception e) {
                e.printStackTrace();
            }
        }
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        isSearchingActive = false;
        if (autoRefreshHandler != null && autoRefreshRunnable != null) {
            autoRefreshHandler.removeCallbacks(autoRefreshRunnable);
        }
        if (locationManager != null && locationListener != null) {
            locationManager.removeUpdates(locationListener);
        }
    }
}