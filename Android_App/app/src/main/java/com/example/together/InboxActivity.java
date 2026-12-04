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

public class InboxActivity extends AppCompatActivity {

    LinearLayout llInboxContainer;
    String myPhone = "";

    // অ্যাভাটারের জন্য আকর্ষণীয় রঙের তালিকা
    String[] avatarColors = {"#2563EB", "#059669", "#7C3AED", "#D97706", "#DB2777", "#0891B2"};

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_inbox);

        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main), (v, insets) -> {
            Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom);
            return insets;
        });

        llInboxContainer = findViewById(R.id.llInboxContainer);
        SharedPreferences prefs = getSharedPreferences("UserPrefs", MODE_PRIVATE);
        myPhone = prefs.getString("logged_phone", "");
    }

    @Override
    protected void onResume() {
        super.onResume();
        loadInbox();
    }

    private void loadInbox() {
        String url = "http://192.168.43.205/ride_matching/get_inbox.php";
        RequestQueue queue = Volley.newRequestQueue(this);

        StringRequest request = new StringRequest(Request.Method.POST, url,
                response -> {
                    try {
                        llInboxContainer.removeAllViews();
                        JSONArray array = new JSONArray(response);

                        if (array.length() == 0) {
                            TextView tvEmpty = new TextView(this);
                            tvEmpty.setText("📭 No messages yet.\nStart chatting from any partner's profile!");
                            tvEmpty.setTextColor(Color.parseColor("#64748B"));
                            tvEmpty.setTextSize(15f);
                            tvEmpty.setGravity(Gravity.CENTER);
                            tvEmpty.setPadding(24, 80, 24, 24);
                            llInboxContainer.addView(tvEmpty);
                            return;
                        }

                        for (int i = 0; i < array.length(); i++) {
                            JSONObject obj = array.getJSONObject(i);
                            String partnerPhone = obj.getString("partner_phone");
                            String partnerName = obj.getString("partner_name");
                            String lastMsg = obj.getString("last_message");
                            int isUnread = obj.optInt("is_unread", 0);

                            CardView card = new CardView(this);
                            LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(
                                    LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
                            params.setMargins(4, 10, 4, 10);
                            card.setLayoutParams(params);
                            card.setRadius(28f);
                            card.setCardElevation(6f);
                            card.setCardBackgroundColor(isUnread == 1 ? Color.parseColor("#DBEAFE") : Color.WHITE);

                            LinearLayout row = new LinearLayout(this);
                            row.setOrientation(LinearLayout.HORIZONTAL);
                            row.setGravity(Gravity.CENTER_VERTICAL);
                            row.setPadding(28, 26, 28, 26);

                            // নামের প্রথম অক্ষর দিয়ে রঙিন অ্যাভাটার
                            TextView tvAvatar = new TextView(this);
                            String initial = partnerName.isEmpty() ? "?" : partnerName.substring(0, 1).toUpperCase();
                            tvAvatar.setText(initial);
                            tvAvatar.setTextColor(Color.WHITE);
                            tvAvatar.setTextSize(18f);
                            tvAvatar.setTypeface(null, Typeface.BOLD);
                            tvAvatar.setGravity(Gravity.CENTER);
                            tvAvatar.setBackgroundResource(R.drawable.rounded_bg);
                            tvAvatar.getBackground().setTint(Color.parseColor(avatarColors[i % avatarColors.length]));
                            LinearLayout.LayoutParams avatarParams = new LinearLayout.LayoutParams(110, 110);
                            avatarParams.setMargins(0, 0, 24, 0);
                            tvAvatar.setLayoutParams(avatarParams);

                            LinearLayout col = new LinearLayout(this);
                            col.setOrientation(LinearLayout.VERTICAL);
                            col.setLayoutParams(new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));

                            TextView tvName = new TextView(this);
                            tvName.setText(partnerName);
                            tvName.setTextSize(17f);
                            tvName.setTypeface(null, Typeface.BOLD);
                            tvName.setTextColor(Color.parseColor("#0F172A"));

                            TextView tvPhone = new TextView(this);
                            tvPhone.setText("📞 " + partnerPhone);
                            tvPhone.setTextSize(12f);
                            tvPhone.setTextColor(Color.parseColor("#2563EB"));
                            tvPhone.setPadding(0, 2, 0, 6);

                            TextView tvLast = new TextView(this);
                            tvLast.setText(lastMsg);
                            tvLast.setTextSize(14f);
                            tvLast.setMaxLines(1);
                            tvLast.setTypeface(null, isUnread == 1 ? Typeface.BOLD : Typeface.NORMAL);
                            tvLast.setTextColor(isUnread == 1 ? Color.parseColor("#1E293B") : Color.parseColor("#64748B"));

                            col.addView(tvName);
                            col.addView(tvPhone);
                            col.addView(tvLast);

                            row.addView(tvAvatar);
                            row.addView(col);

                            if (isUnread == 1) {
                                TextView badge = new TextView(this);
                                badge.setText("NEW");
                                badge.setTextColor(Color.WHITE);
                                badge.setTextSize(11f);
                                badge.setTypeface(null, Typeface.BOLD);
                                badge.setBackgroundResource(R.drawable.rounded_bg);
                                badge.getBackground().setTint(Color.parseColor("#DC2626"));
                                badge.setPadding(18, 8, 18, 8);
                                row.addView(badge);
                            } else {
                                TextView arrow = new TextView(this);
                                arrow.setText("›");
                                arrow.setTextSize(26f);
                                arrow.setTextColor(Color.parseColor("#94A3B8"));
                                arrow.setPadding(12, 0, 0, 0);
                                row.addView(arrow);
                            }

                            card.addView(row);

                            card.setOnClickListener(v -> {
                                Intent intent = new Intent(InboxActivity.this, ChatActivity.class);
                                intent.putExtra("partner_phone", partnerPhone);
                                intent.putExtra("partner_name", partnerName);
                                startActivity(intent);
                            });

                            llInboxContainer.addView(card);
                        }
                    } catch (Exception e) {
                        e.printStackTrace();
                    }
                },
                error -> Toast.makeText(this, "Error loading inbox", Toast.LENGTH_SHORT).show()) {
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