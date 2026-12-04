package com.example.together;

import android.Manifest;
import android.app.AlertDialog;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.net.Uri;
import android.os.Bundle;
import android.os.Handler;
import android.view.View;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.EdgeToEdge;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.app.ActivityCompat;
import androidx.core.content.ContextCompat;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

import com.android.volley.Request;
import com.android.volley.RequestQueue;
import com.android.volley.toolbox.StringRequest;
import com.android.volley.toolbox.Volley;

import org.json.JSONObject;

import java.util.HashMap;
import java.util.Map;

public class OriginalPage extends AppCompatActivity {

    ImageView profileIcon;
    TextView btnLogout, tvNewMessageBadge, tvNewNotifBadge, greetingText;
    LinearLayout btnInbox, btnNotifications;
    LinearLayout FindRidePartner;
    LinearLayout FindSportsPartner;
    LinearLayout FindMoviePartner;
    LinearLayout FindBloodPartner;
    LinearLayout emergencyButton1;
    LinearLayout emergencyButton;

    private static final int REQUEST_CALL_PERMISSION = 101;

    Handler unreadHandler = new Handler();
    Runnable unreadRunnable;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_original_page);

        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main), (v, insets) -> {
            Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom);
            return insets;
        });

        profileIcon = findViewById(R.id.profileIcon);
        btnLogout = findViewById(R.id.btnLogout);
        btnInbox = findViewById(R.id.btnInbox);
        btnNotifications = findViewById(R.id.btnNotifications);
        tvNewMessageBadge = findViewById(R.id.tvNewMessageBadge);
        tvNewNotifBadge = findViewById(R.id.tvNewNotifBadge);
        greetingText = findViewById(R.id.greetingText);

        FindRidePartner = findViewById(R.id.FindRidePartner);
        FindSportsPartner = findViewById(R.id.FindSportsPartner);
        FindMoviePartner = findViewById(R.id.FindMoviePartner);
        FindBloodPartner = findViewById(R.id.FindBloodPartner);
        emergencyButton1 = findViewById(R.id.emergencyButton1);
        emergencyButton = findViewById(R.id.emergencyButton);

        // আগে থেকে সেভ করা নাম থাকলে সাথে সাথে দেখাবে
        SharedPreferences prefs = getSharedPreferences("UserPrefs", MODE_PRIVATE);
        String savedDisplayName = prefs.getString("logged_display_name", "");
        if (!savedDisplayName.isEmpty()) {
            greetingText.setText("Ready " + savedDisplayName + "? 👋");
        }

        profileIcon.setOnClickListener(v -> startActivity(new Intent(OriginalPage.this, Profile.class)));
        btnInbox.setOnClickListener(v -> startActivity(new Intent(OriginalPage.this, InboxActivity.class)));
        btnNotifications.setOnClickListener(v -> startActivity(new Intent(OriginalPage.this, NotificationsActivity.class)));

        btnLogout.setOnClickListener(v -> {
            new AlertDialog.Builder(OriginalPage.this)
                    .setTitle("Logout")
                    .setMessage("Are you sure you want to logout from this account?")
                    .setPositiveButton("Yes", (dialog, which) -> performLogout())
                    .setNegativeButton("Cancel", null)
                    .show();
        });

        FindRidePartner.setOnClickListener(v -> startActivity(new Intent(OriginalPage.this, RidePartnerHome.class)));
        FindSportsPartner.setOnClickListener(v -> startActivity(new Intent(OriginalPage.this, SportsPartnerHome.class)));
        FindMoviePartner.setOnClickListener(v -> startActivity(new Intent(OriginalPage.this, MoviePartnerHome.class)));
        FindBloodPartner.setOnClickListener(v -> startActivity(new Intent(OriginalPage.this, BloodPartnerHome.class)));

        emergencyButton1.setOnClickListener(v -> makeEmergencyCall());
        emergencyButton.setOnClickListener(v -> startActivity(new Intent(OriginalPage.this, LiveLocationActivity.class)));

        unreadRunnable = new Runnable() {
            @Override
            public void run() {
                checkUnreadMessages();
                checkUnreadNotifications();
                unreadHandler.postDelayed(this, 3000);
            }
        };
    }

    @Override
    protected void onResume() {
        super.onResume();
        loadUserNameForGreeting();
        checkUnreadMessages();
        checkUnreadNotifications();
        unreadHandler.postDelayed(unreadRunnable, 3000);
    }

    @Override
    protected void onPause() {
        super.onPause();
        unreadHandler.removeCallbacks(unreadRunnable);
    }

    // সার্ভার থেকে ইউজারের নাম এনে "Ready [Name]? 👋" সেট করা
    private void loadUserNameForGreeting() {
        SharedPreferences userPrefs = getSharedPreferences("UserPrefs", MODE_PRIVATE);
        String myPhone = userPrefs.getString("logged_phone", "");
        if (myPhone.isEmpty()) return;

        String url = "http://192.168.43.205/ride_matching/get_profile.php";
        RequestQueue queue = Volley.newRequestQueue(this);

        StringRequest request = new StringRequest(Request.Method.POST, url,
                response -> {
                    try {
                        JSONObject jsonObject = new JSONObject(response);
                        if (jsonObject.getString("status").equals("success")) {
                            JSONObject data = jsonObject.getJSONObject("data");
                            String firstName = data.optString("first_name", "").trim();
                            String lastName = data.optString("last_name", "").trim();

                            // যেহেতু কারো নাম "Touhidul Topu" আবার কারো "Md. Topu", তাই ডাকনাম (শেষ অংশ বা প্রথম নাম) সুন্দরভাবে দেখানো হচ্ছে
                            String displayName = !lastName.isEmpty() ? lastName : firstName;
                            if (!displayName.isEmpty()) {
                                greetingText.setText("Ready " + displayName + "? 👋");
                                userPrefs.edit().putString("logged_display_name", displayName).apply();
                            }
                        }
                    } catch (Exception e) {
                        e.printStackTrace();
                    }
                },
                error -> {}) {
            @Override
            protected Map<String, String> getParams() {
                Map<String, String> params = new HashMap<>();
                params.put("phone", myPhone);
                return params;
            }
        };
        queue.add(request);
    }

    private void checkUnreadMessages() {
        SharedPreferences userPrefs = getSharedPreferences("UserPrefs", MODE_PRIVATE);
        String myPhone = userPrefs.getString("logged_phone", "");
        if (myPhone.isEmpty()) return;

        String url = "http://192.168.43.205/ride_matching/get_unread_count.php";
        RequestQueue queue = Volley.newRequestQueue(this);

        StringRequest request = new StringRequest(Request.Method.POST, url,
                response -> {
                    try {
                        int count = Integer.parseInt(response.trim());
                        if (count > 0) {
                            tvNewMessageBadge.setText("NEW (" + count + ")");
                            tvNewMessageBadge.setVisibility(View.VISIBLE);
                        } else {
                            tvNewMessageBadge.setVisibility(View.GONE);
                        }
                    } catch (Exception e) {
                        e.printStackTrace();
                    }
                },
                error -> {}) {
            @Override
            protected Map<String, String> getParams() {
                Map<String, String> params = new HashMap<>();
                params.put("my_phone", myPhone);
                return params;
            }
        };
        queue.add(request);
    }

    private void checkUnreadNotifications() {
        SharedPreferences userPrefs = getSharedPreferences("UserPrefs", MODE_PRIVATE);
        String myPhone = userPrefs.getString("logged_phone", "");
        if (myPhone.isEmpty()) return;

        String url = "http://192.168.43.205/ride_matching/get_unread_notif_count.php";
        RequestQueue queue = Volley.newRequestQueue(this);

        StringRequest request = new StringRequest(Request.Method.POST, url,
                response -> {
                    try {
                        int count = Integer.parseInt(response.trim());
                        if (count > 0) {
                            tvNewNotifBadge.setText("NEW (" + count + ")");
                            tvNewNotifBadge.setVisibility(View.VISIBLE);
                        } else {
                            tvNewNotifBadge.setVisibility(View.GONE);
                        }
                    } catch (Exception e) {
                        e.printStackTrace();
                    }
                },
                error -> {}) {
            @Override
            protected Map<String, String> getParams() {
                Map<String, String> params = new HashMap<>();
                params.put("my_phone", myPhone);
                return params;
            }
        };
        queue.add(request);
    }

    private void performLogout() {
        SharedPreferences locPrefs = getSharedPreferences("TrustedContactsPrefs", MODE_PRIVATE);
        if (locPrefs.getBoolean("is_live_active", false)) {
            locPrefs.edit().putBoolean("is_live_active", false).commit();
            stopService(new Intent(OriginalPage.this, LiveLocationService.class));
        }

        SharedPreferences userPrefs = getSharedPreferences("UserPrefs", MODE_PRIVATE);
        userPrefs.edit().clear().commit();

        Toast.makeText(this, "Logged out successfully!", Toast.LENGTH_SHORT).show();

        Intent intent = new Intent(OriginalPage.this, MainActivity.class);
        intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
        startActivity(intent);
        finish();
    }

    private void makeEmergencyCall() {
        if (ContextCompat.checkSelfPermission(OriginalPage.this, Manifest.permission.CALL_PHONE) != PackageManager.PERMISSION_GRANTED) {
            ActivityCompat.requestPermissions(OriginalPage.this, new String[]{Manifest.permission.CALL_PHONE}, REQUEST_CALL_PERMISSION);
        } else {
            Intent callIntent = new Intent(Intent.ACTION_CALL);
            callIntent.setData(Uri.parse("tel:999"));
            startActivity(callIntent);
        }
    }

    @Override
    public void onRequestPermissionsResult(int requestCode, @NonNull String[] permissions, @NonNull int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);
        if (requestCode == REQUEST_CALL_PERMISSION) {
            if (grantResults.length > 0 && grantResults[0] == PackageManager.PERMISSION_GRANTED) {
                makeEmergencyCall();
            } else {
                Toast.makeText(this, "Call permission denied! Opening dialer...", Toast.LENGTH_SHORT).show();
                Intent dialIntent = new Intent(Intent.ACTION_DIAL);
                dialIntent.setData(Uri.parse("tel:999"));
                startActivity(dialIntent);
            }
        }
    }
}