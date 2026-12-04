package com.example.together;

import android.content.Intent;
import android.content.SharedPreferences;
import android.graphics.Color;
import android.graphics.Typeface;
import android.os.Bundle;
import android.view.Gravity;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AppCompatActivity;
import androidx.cardview.widget.CardView;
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
import java.util.Map;

public class NotificationsActivity extends AppCompatActivity {

    LinearLayout llNotificationsContainer;
    String myPhone = "";

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_notifications);

        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main), (v, insets) -> {
            Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom);
            return insets;
        });

        llNotificationsContainer = findViewById(R.id.llNotificationsContainer);
        SharedPreferences prefs = getSharedPreferences("UserPrefs", MODE_PRIVATE);
        myPhone = prefs.getString("logged_phone", "");
    }

    @Override
    protected void onResume() {
        super.onResume();
        loadNotifications();
    }

    private void loadNotifications() {
        String url = "http://192.168.43.205/ride_matching/get_notifications.php";
        RequestQueue queue = Volley.newRequestQueue(this);

        StringRequest request = new StringRequest(Request.Method.POST, url,
                response -> {
                    try {
                        llNotificationsContainer.removeAllViews();
                        JSONArray array = new JSONArray(response);

                        if (array.length() == 0) {
                            TextView tvEmpty = new TextView(this);
                            tvEmpty.setText("🔕 No partner matches yet.\nSet a Route, Sport, Movie or Blood info to get auto-matched!");
                            tvEmpty.setTextColor(Color.parseColor("#64748B"));
                            tvEmpty.setTextSize(15f);
                            tvEmpty.setGravity(Gravity.CENTER);
                            tvEmpty.setPadding(24, 90, 24, 24);
                            llNotificationsContainer.addView(tvEmpty);
                            return;
                        }

                        for (int i = 0; i < array.length(); i++) {
                            JSONObject obj = array.getJSONObject(i);
                            String partnerPhone = obj.getString("partner_phone");
                            String partnerName = obj.getString("partner_name");
                            String category = obj.getString("category");
                            String message = obj.getString("message");
                            String time = obj.getString("created_at");

                            // ক্যাটাগরি অনুযায়ী আলাদা আইকন ও রঙ সেট করা
                            String icon = "✨";
                            String badgeColor = "#2563EB";
                            String cardTint = "#FFFFFF";

                            if (category.equalsIgnoreCase("Ride")) {
                                icon = "🛣️";
                                badgeColor = "#059669";
                                cardTint = "#ECFDF5";
                            } else if (category.equalsIgnoreCase("Sports")) {
                                icon = "🏸";
                                badgeColor = "#7C3AED";
                                cardTint = "#F5F3FF";
                            } else if (category.equalsIgnoreCase("Movie")) {
                                icon = "🎥";
                                badgeColor = "#D97706";
                                cardTint = "#FFFBEB";
                            } else if (category.equalsIgnoreCase("Blood")) {
                                icon = "🩸";
                                badgeColor = "#DC2626";
                                cardTint = "#FEF2F2";
                            }

                            CardView card = new CardView(this);
                            LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(
                                    LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
                            params.setMargins(4, 10, 4, 10);
                            card.setLayoutParams(params);
                            card.setRadius(28f);
                            card.setCardElevation(6f);
                            card.setCardBackgroundColor(Color.parseColor(cardTint));

                            LinearLayout row = new LinearLayout(this);
                            row.setOrientation(LinearLayout.HORIZONTAL);
                            row.setGravity(Gravity.CENTER_VERTICAL);
                            row.setPadding(28, 24, 24, 24);

                            // বামপাশে রঙিন ক্যাটাগরি আইকন বক্স
                            TextView tvIcon = new TextView(this);
                            tvIcon.setText(icon);
                            tvIcon.setTextSize(26f);
                            tvIcon.setGravity(Gravity.CENTER);
                            tvIcon.setBackgroundResource(R.drawable.rounded_bg);
                            tvIcon.getBackground().setTint(Color.parseColor(badgeColor));
                            LinearLayout.LayoutParams iconParams = new LinearLayout.LayoutParams(115, 115);
                            iconParams.setMargins(0, 0, 24, 0);
                            tvIcon.setLayoutParams(iconParams);

                            // মাঝখানে বিস্তারিত লেখা
                            LinearLayout col = new LinearLayout(this);
                            col.setOrientation(LinearLayout.VERTICAL);
                            col.setLayoutParams(new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));

                            TextView tvCategoryTag = new TextView(this);
                            tvCategoryTag.setText(category.toUpperCase() + " MATCH • " + (time.length() >= 16 ? time.substring(0, 16) : time));
                            tvCategoryTag.setTextSize(11f);
                            tvCategoryTag.setTypeface(null, Typeface.BOLD);
                            tvCategoryTag.setTextColor(Color.parseColor(badgeColor));

                            TextView tvMsg = new TextView(this);
                            tvMsg.setText(message);
                            tvMsg.setTextSize(14.5f);
                            tvMsg.setTypeface(null, Typeface.BOLD);
                            tvMsg.setTextColor(Color.parseColor("#0F172A"));
                            tvMsg.setPadding(0, 6, 0, 8);

                            TextView tvActionHint = new TextView(this);
                            tvActionHint.setText("👤 Tap to view " + partnerName + "'s Profile ›");
                            tvActionHint.setTextSize(12.5f);
                            tvActionHint.setTypeface(null, Typeface.BOLD);
                            tvActionHint.setTextColor(Color.parseColor("#2563EB"));

                            col.addView(tvCategoryTag);
                            col.addView(tvMsg);
                            col.addView(tvActionHint);

                            row.addView(tvIcon);
                            row.addView(col);
                            card.addView(row);

                            // কার্ডে ক্লিক করলে সরাসরি পার্টনারের Profile পেজে নিয়ে যাবে
                            card.setOnClickListener(v -> {
                                Intent intent = new Intent(NotificationsActivity.this, Profile.class);
                                intent.putExtra("target_phone", partnerPhone);
                                startActivity(intent);
                            });

                            llNotificationsContainer.addView(card);
                        }
                    } catch (Exception e) {
                        e.printStackTrace();
                    }
                },
                error -> Toast.makeText(this, "Error loading notifications", Toast.LENGTH_SHORT).show()) {
            @Override
            protected Map<String, String> getParams() {
                Map<String, String> params = new HashMap<>();
                params.put("my_phone", myPhone);
                return params;
            }
        };
        queue.add(request);
    }
}