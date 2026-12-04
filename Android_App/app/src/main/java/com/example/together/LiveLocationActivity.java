package com.example.together;

import android.Manifest;
import android.app.AlertDialog;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.graphics.Color;
import android.graphics.Typeface;
import android.location.Location;
import android.location.LocationManager;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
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
import org.json.JSONException;
import org.json.JSONObject;

import java.net.URLEncoder;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class LiveLocationActivity extends AppCompatActivity {

    TextView tvSharingStatus;
    Button btnStartLiveLoc, btnStopLiveLoc, btnAddTrustedContact;
    EditText etContactName, etContactPhone;
    LinearLayout llTrustedContactsContainer;

    String myPhone = "";
    private static final int PERMISSION_REQUEST_CODE = 202;

    // একাধিক কন্টাক্টের Telegram চ্যাট একে একে ওপেন করার ভ্যারিয়েবল
    private List<String> pendingTelegramPhones = new ArrayList<>();
    private String pendingShareMessage = "";
    private int currentContactIndex = 0;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_live_location);

        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main), (v, insets) -> {
            Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom);
            return insets;
        });

        tvSharingStatus = findViewById(R.id.tvSharingStatus);
        btnStartLiveLoc = findViewById(R.id.btnStartLiveLoc);
        btnStopLiveLoc = findViewById(R.id.btnStopLiveLoc);
        btnAddTrustedContact = findViewById(R.id.btnAddTrustedContact);
        etContactName = findViewById(R.id.etContactName);
        etContactPhone = findViewById(R.id.etContactPhone);
        llTrustedContactsContainer = findViewById(R.id.llTrustedContactsContainer);

        SharedPreferences userPrefs = getSharedPreferences("UserPrefs", MODE_PRIVATE);
        myPhone = userPrefs.getString("logged_phone", "");

        updateStatusUI();
        loadSavedContacts();

        // ফ্যামিলি/ফ্রেন্ড নম্বর সেভ করা
        btnAddTrustedContact.setOnClickListener(v -> {
            String name = etContactName.getText().toString().trim();
            String phone = etContactPhone.getText().toString().trim();

            if (name.isEmpty() || phone.isEmpty()) {
                Toast.makeText(this, "Please enter both Name and Phone Number!", Toast.LENGTH_SHORT).show();
                return;
            }

            saveTrustedContact(name, phone);
            etContactName.setText("");
            etContactPhone.setText("");
        });

        // Start Share Live Loc বাটনে ক্লিক
        btnStartLiveLoc.setOnClickListener(v -> {
            if (getSavedContactsArray().length() == 0) {
                Toast.makeText(this, "Please add at least one family or friend number first!", Toast.LENGTH_LONG).show();
                return;
            }
            checkPermissionsAndStartSharing();
        });

        // Stop Share Live Loc বাটনে ক্লিক
        btnStopLiveLoc.setOnClickListener(v -> stopLiveLocationSharing());
    }

    @Override
    protected void onResume() {
        super.onResume();
        updateStatusUI();

        // প্রথম জনকে পাঠিয়ে অ্যাপে ব্যাক করলে স্বয়ংক্রিয়ভাবে পরের জনের Telegram চ্যাট ওপেন হবে
        if (!pendingTelegramPhones.isEmpty() && currentContactIndex < pendingTelegramPhones.size()) {
            openNextTelegramContact();
        }
    }

    private void checkPermissionsAndStartSharing() {
        List<String> permissionsNeeded = new ArrayList<>();
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.ACCESS_FINE_LOCATION) != PackageManager.PERMISSION_GRANTED) {
            permissionsNeeded.add(Manifest.permission.ACCESS_FINE_LOCATION);
        }
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.SEND_SMS) != PackageManager.PERMISSION_GRANTED) {
            permissionsNeeded.add(Manifest.permission.SEND_SMS);
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            if (ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) {
                permissionsNeeded.add(Manifest.permission.POST_NOTIFICATIONS);
            }
        }

        if (!permissionsNeeded.isEmpty()) {
            ActivityCompat.requestPermissions(this, permissionsNeeded.toArray(new String[0]), PERMISSION_REQUEST_CODE);
        } else {
            startLiveLocationSharing();
        }
    }

    @Override
    public void onRequestPermissionsResult(int requestCode, @NonNull String[] permissions, @NonNull int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);
        if (requestCode == PERMISSION_REQUEST_CODE) {
            if (ContextCompat.checkSelfPermission(this, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED) {
                startLiveLocationSharing();
            } else {
                Toast.makeText(this, "Location permission is required!", Toast.LENGTH_SHORT).show();
            }
        }
    }

    private void startLiveLocationSharing() {
        // ১. commit() ব্যবহার করে সাথে সাথে Active স্ট্যাটাস ডিস্কে সেভ করা
        SharedPreferences prefs = getSharedPreferences("TrustedContactsPrefs", MODE_PRIVATE);
        prefs.edit().putBoolean("is_live_active", true).commit();
        updateStatusUI();

        // ২. সরাসরি এখনই বর্তমান লোকেশন নিয়ে সার্ভারে সেভ করা
        sendImmediateLocationToServer(1);

        // ৩. সব সেভ করা কন্টাক্টের Telegram-এ ক্রমানুসারে লিংক পাঠানো শুরু করা
        prepareAndSendToAllContactsViaTelegram();
    }

    private void sendImmediateLocationToServer(int isSharing) {
        if (myPhone.isEmpty()) {
            Toast.makeText(this, "Logged phone not found! Please login again.", Toast.LENGTH_LONG).show();
            return;
        }

        double lat = 0.0;
        double lng = 0.0;

        if (ActivityCompat.checkSelfPermission(this, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED) {
            LocationManager lm = (LocationManager) getSystemService(LOCATION_SERVICE);
            Location loc = lm.getLastKnownLocation(LocationManager.GPS_PROVIDER);
            if (loc == null) {
                loc = lm.getLastKnownLocation(LocationManager.NETWORK_PROVIDER);
            }
            if (loc == null) {
                loc = lm.getLastKnownLocation(LocationManager.PASSIVE_PROVIDER);
            }
            if (loc != null) {
                lat = loc.getLatitude();
                lng = loc.getLongitude();
            }
        }

        if (isSharing == 1 && lat == 0.0 && lng == 0.0) {
            Toast.makeText(this, "GPS location not ready yet! Turn on Location and try again.", Toast.LENGTH_LONG).show();
            return;
        }

        final double finalLat = lat;
        final double finalLng = lng;

        String url = "http://192.168.43.205/ride_matching/update_live_loc.php";
        RequestQueue queue = Volley.newRequestQueue(this);

        StringRequest request = new StringRequest(Request.Method.POST, url,
                response -> {
                    if (isSharing == 1) {
                        Toast.makeText(LiveLocationActivity.this, "Live Location saved to server!", Toast.LENGTH_SHORT).show();
                    }
                },
                error -> Toast.makeText(LiveLocationActivity.this, "Server Sync Error: " + error.toString(), Toast.LENGTH_LONG).show()) {
            @Override
            protected Map<String, String> getParams() {
                Map<String, String> params = new HashMap<>();
                params.put("phone", myPhone);
                params.put("latitude", String.valueOf(finalLat));
                params.put("longitude", String.valueOf(finalLng));
                params.put("is_sharing", String.valueOf(isSharing));
                return params;
            }
        };
        queue.add(request);
    }

    private void prepareAndSendToAllContactsViaTelegram() {
        try {
            JSONArray contacts = getSavedContactsArray();
            if (contacts.length() == 0) return;

            String currentMapLink = "";
            if (ActivityCompat.checkSelfPermission(this, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED) {
                LocationManager lm = (LocationManager) getSystemService(LOCATION_SERVICE);
                Location loc = lm.getLastKnownLocation(LocationManager.GPS_PROVIDER);
                if (loc == null) {
                    loc = lm.getLastKnownLocation(LocationManager.NETWORK_PROVIDER);
                }
                if (loc == null) {
                    loc = lm.getLastKnownLocation(LocationManager.PASSIVE_PROVIDER);
                }
                if (loc != null) {
                    currentMapLink = "\n🗺️ Start Location on Google Maps:\nhttps://www.google.com/maps/search/?api=1&query=" + loc.getLatitude() + "," + loc.getLongitude();
                }
            }

            String trackingLink = "http://192.168.43.205/ride_matching/track.php?phone=" + myPhone;

            pendingShareMessage = "📍 I am sharing my Live Location with you via Together App."
                    + currentMapLink
                    + "\n\n🔄 Live Tracking Page (updates every 10 mins):\n" + trackingLink;

            pendingTelegramPhones.clear();
            currentContactIndex = 0;

            for (int i = 0; i < contacts.length(); i++) {
                String rawPhone = contacts.getJSONObject(i).getString("phone").replaceAll("[^0-9+]", "");
                if (rawPhone.startsWith("01")) {
                    rawPhone = "+88" + rawPhone;
                } else if (rawPhone.startsWith("8801")) {
                    rawPhone = "+" + rawPhone;
                }
                pendingTelegramPhones.add(rawPhone);
            }

            // ১ম কন্টাক্ট ওপেন করা
            openNextTelegramContact();

        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    private void openNextTelegramContact() {
        if (currentContactIndex >= pendingTelegramPhones.size()) {
            pendingTelegramPhones.clear();
            currentContactIndex = 0;
            return;
        }

        String phone = pendingTelegramPhones.get(currentContactIndex);
        currentContactIndex++;

        if (pendingTelegramPhones.size() > 1) {
            Toast.makeText(this, "Opening Telegram (" + currentContactIndex + "/" + pendingTelegramPhones.size() + "): " + phone, Toast.LENGTH_SHORT).show();
        }

        try {
            // সরাসরি নির্দিষ্ট নম্বরের Telegram চ্যাট মেসেজসহ ওপেন করা
            String tgUrl = "https://t.me/" + phone + "?text=" + URLEncoder.encode(pendingShareMessage, "UTF-8");
            Intent tgIntent = new Intent(Intent.ACTION_VIEW, Uri.parse(tgUrl));
            tgIntent.setPackage("org.telegram.messenger");
            startActivity(tgIntent);
        } catch (Exception e) {
            // যদি ফোনে অফিশিয়াল Telegram না থাকে তবে সাধারণ Share মেনু দেখাবে
            Intent fallbackIntent = new Intent(Intent.ACTION_SEND);
            fallbackIntent.setType("text/plain");
            fallbackIntent.putExtra(Intent.EXTRA_TEXT, pendingShareMessage);
            startActivity(Intent.createChooser(fallbackIntent, "Share Live Location via"));
            pendingTelegramPhones.clear();
        }
    }

    private void stopLiveLocationSharing() {
        SharedPreferences prefs = getSharedPreferences("TrustedContactsPrefs", MODE_PRIVATE);
        prefs.edit().putBoolean("is_live_active", false).commit();
        updateStatusUI();

        pendingTelegramPhones.clear();
        currentContactIndex = 0;

        sendImmediateLocationToServer(0);

        Toast.makeText(this, "Live Location Sharing Stopped.", Toast.LENGTH_SHORT).show();
    }

    private void updateStatusUI() {
        SharedPreferences prefs = getSharedPreferences("TrustedContactsPrefs", MODE_PRIVATE);
        boolean isActive = prefs.getBoolean("is_live_active", false);

        if (isActive) {
            tvSharingStatus.setText("Status: 🟢 Active (Updating every 10 mins)");
            tvSharingStatus.setTextColor(Color.parseColor("#2E7D32"));
        } else {
            tvSharingStatus.setText("Status: 🔴 Stopped");
            tvSharingStatus.setTextColor(Color.parseColor("#C62828"));
        }
    }

    private JSONArray getSavedContactsArray() {
        SharedPreferences prefs = getSharedPreferences("TrustedContactsPrefs", MODE_PRIVATE);
        String jsonStr = prefs.getString("contacts_list", "[]");
        try {
            return new JSONArray(jsonStr);
        } catch (JSONException e) {
            return new JSONArray();
        }
    }

    private void saveTrustedContact(String name, String phone) {
        try {
            JSONArray array = getSavedContactsArray();
            JSONObject obj = new JSONObject();
            obj.put("name", name);
            obj.put("phone", phone);
            array.put(obj);

            SharedPreferences prefs = getSharedPreferences("TrustedContactsPrefs", MODE_PRIVATE);
            prefs.edit().putString("contacts_list", array.toString()).commit();

            Toast.makeText(this, "Contact saved!", Toast.LENGTH_SHORT).show();
            loadSavedContacts();
        } catch (JSONException e) {
            e.printStackTrace();
        }
    }

    private void removeTrustedContact(int index) {
        try {
            JSONArray array = getSavedContactsArray();
            JSONArray newArray = new JSONArray();
            for (int i = 0; i < array.length(); i++) {
                if (i != index) {
                    newArray.put(array.getJSONObject(i));
                }
            }
            SharedPreferences prefs = getSharedPreferences("TrustedContactsPrefs", MODE_PRIVATE);
            prefs.edit().putString("contacts_list", newArray.toString()).commit();
            loadSavedContacts();
        } catch (JSONException e) {
            e.printStackTrace();
        }
    }

    private void loadSavedContacts() {
        llTrustedContactsContainer.removeAllViews();
        JSONArray array = getSavedContactsArray();

        if (array.length() == 0) {
            TextView tvEmpty = new TextView(this);
            tvEmpty.setText("No family or friend contacts added yet.");
            tvEmpty.setTextColor(Color.GRAY);
            tvEmpty.setPadding(8, 8, 8, 8);
            llTrustedContactsContainer.addView(tvEmpty);
            return;
        }

        for (int i = 0; i < array.length(); i++) {
            final int index = i;
            try {
                JSONObject obj = array.getJSONObject(i);
                String name = obj.getString("name");
                String phone = obj.getString("phone");

                CardView card = new CardView(this);
                LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(
                        LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
                params.setMargins(4, 8, 4, 8);
                card.setLayoutParams(params);
                card.setRadius(20f);
                card.setCardElevation(4f);
                card.setCardBackgroundColor(Color.WHITE);

                LinearLayout row = new LinearLayout(this);
                row.setOrientation(LinearLayout.HORIZONTAL);
                row.setGravity(Gravity.CENTER_VERTICAL);
                row.setPadding(28, 20, 20, 20);

                LinearLayout textCol = new LinearLayout(this);
                textCol.setOrientation(LinearLayout.VERTICAL);
                textCol.setLayoutParams(new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));

                TextView tvName = new TextView(this);
                tvName.setText("👤 " + name);
                tvName.setTextSize(16f);
                tvName.setTypeface(null, Typeface.BOLD);
                tvName.setTextColor(Color.parseColor("#0D47A1"));

                TextView tvPhone = new TextView(this);
                tvPhone.setText("📞 " + phone);
                tvPhone.setTextSize(14f);
                tvPhone.setTextColor(Color.DKGRAY);

                textCol.addView(tvName);
                textCol.addView(tvPhone);

                TextView btnDel = new TextView(this);
                btnDel.setText("🗑️");
                btnDel.setTextSize(20f);
                btnDel.setPadding(16, 12, 16, 12);
                btnDel.setOnClickListener(v -> {
                    new AlertDialog.Builder(this)
                            .setTitle("Remove Contact")
                            .setMessage("Remove " + name + " from trusted contacts?")
                            .setPositiveButton("Yes", (d, w) -> removeTrustedContact(index))
                            .setNegativeButton("Cancel", null)
                            .show();
                });

                row.addView(textCol);
                row.addView(btnDel);
                card.addView(row);
                llTrustedContactsContainer.addView(card);

            } catch (JSONException e) {
                e.printStackTrace();
            }
        }
    }
}