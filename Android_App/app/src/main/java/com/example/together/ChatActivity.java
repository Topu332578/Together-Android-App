package com.example.together;

import android.content.SharedPreferences;
import android.graphics.Color;
import android.os.Bundle;
import android.os.Handler;
import android.view.Gravity;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AppCompatActivity;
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

public class ChatActivity extends AppCompatActivity {

    TextView tvChatPartnerName, tvChatPartnerPhone, tvChatAvatar;
    ScrollView scrollChat;
    LinearLayout llMessagesContainer;
    EditText etMessageInput;
    Button btnSendMessage;

    String myPhone = "", partnerPhone = "", partnerName = "";
    int lastMessageCount = 0;

    Handler handler = new Handler();
    Runnable refreshRunnable;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_chat);

        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main), (v, insets) -> {
            Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            Insets imeInsets = insets.getInsets(WindowInsetsCompat.Type.ime());
            int bottomPadding = Math.max(systemBars.bottom, imeInsets.bottom);
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, bottomPadding);
            return insets;
        });

        tvChatPartnerName = findViewById(R.id.tvChatPartnerName);
        tvChatPartnerPhone = findViewById(R.id.tvChatPartnerPhone);
        tvChatAvatar = findViewById(R.id.tvChatAvatar);
        scrollChat = findViewById(R.id.scrollChat);
        llMessagesContainer = findViewById(R.id.llMessagesContainer);
        etMessageInput = findViewById(R.id.etMessageInput);
        btnSendMessage = findViewById(R.id.btnSendMessage);

        SharedPreferences prefs = getSharedPreferences("UserPrefs", MODE_PRIVATE);
        myPhone = prefs.getString("logged_phone", "");

        partnerPhone = getIntent().getStringExtra("partner_phone");
        partnerName = getIntent().getStringExtra("partner_name");

        if (partnerName == null || partnerName.isEmpty()) partnerName = "Partner";
        tvChatPartnerName.setText(partnerName);
        tvChatPartnerPhone.setText("📞 " + partnerPhone);
        tvChatAvatar.setText(partnerName.substring(0, 1).toUpperCase());

        etMessageInput.setOnClickListener(v -> scrollChat.postDelayed(() -> scrollChat.fullScroll(View.FOCUS_DOWN), 200));

        btnSendMessage.setOnClickListener(v -> {
            String msg = etMessageInput.getText().toString().trim();
            if (!msg.isEmpty()) {
                etMessageInput.setText("");
                sendMessageToServer(msg);
            }
        });

        loadMessages();

        refreshRunnable = new Runnable() {
            @Override
            public void run() {
                loadMessages();
                handler.postDelayed(this, 2500);
            }
        };
        handler.postDelayed(refreshRunnable, 2500);
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        handler.removeCallbacks(refreshRunnable);
    }

    private void sendMessageToServer(String message) {
        String url = "http://192.168.43.205/ride_matching/send_message.php";
        RequestQueue queue = Volley.newRequestQueue(this);

        StringRequest request = new StringRequest(Request.Method.POST, url,
                response -> loadMessages(),
                error -> Toast.makeText(this, "Failed to send message", Toast.LENGTH_SHORT).show()) {
            @Override
            protected Map<String, String> getParams() {
                Map<String, String> params = new HashMap<>();
                params.put("sender_phone", myPhone);
                params.put("receiver_phone", partnerPhone);
                params.put("message", message);
                return params;
            }
        };
        queue.add(request);
    }

    private void loadMessages() {
        String url = "http://192.168.43.205/ride_matching/get_messages.php";
        RequestQueue queue = Volley.newRequestQueue(this);

        StringRequest request = new StringRequest(Request.Method.POST, url,
                response -> {
                    try {
                        JSONArray array = new JSONArray(response);
                        if (array.length() == lastMessageCount) return;
                        lastMessageCount = array.length();

                        llMessagesContainer.removeAllViews();

                        for (int i = 0; i < array.length(); i++) {
                            JSONObject obj = array.getJSONObject(i);
                            String sender = obj.getString("sender_phone");
                            String text = obj.getString("message");
                            String time = obj.getString("created_at");

                            boolean isMe = sender.equals(myPhone);

                            LinearLayout row = new LinearLayout(this);
                            row.setLayoutParams(new LinearLayout.LayoutParams(
                                    LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT));
                            row.setGravity(isMe ? Gravity.END : Gravity.START);
                            row.setPadding(4, 8, 4, 8);

                            LinearLayout bubble = new LinearLayout(this);
                            bubble.setOrientation(LinearLayout.VERTICAL);
                            bubble.setBackgroundResource(R.drawable.rounded_bg);
                            // নিজের মেসেজ নীল ও অন্যজনের মেসেজ সাদা কার্ড
                            bubble.getBackground().setTint(Color.parseColor(isMe ? "#2563EB" : "#FFFFFF"));
                            bubble.setElevation(3f);
                            bubble.setPadding(32, 20, 32, 18);

                            TextView tvMsg = new TextView(this);
                            tvMsg.setText(text);
                            tvMsg.setTextColor(isMe ? Color.WHITE : Color.parseColor("#0F172A"));
                            tvMsg.setTextSize(15f);
                            tvMsg.setMaxWidth(680);

                            TextView tvTime = new TextView(this);
                            tvTime.setText(time.length() >= 16 ? time.substring(11, 16) : time);
                            tvTime.setTextColor(isMe ? Color.parseColor("#DBEAFE") : Color.parseColor("#64748B"));
                            tvTime.setTextSize(10f);
                            tvTime.setPadding(0, 4, 0, 0);
                            tvTime.setGravity(Gravity.END);

                            bubble.addView(tvMsg);
                            bubble.addView(tvTime);
                            row.addView(bubble);
                            llMessagesContainer.addView(row);
                        }

                        scrollChat.post(() -> scrollChat.fullScroll(View.FOCUS_DOWN));

                    } catch (Exception e) {
                        e.printStackTrace();
                    }
                },
                error -> {}) {
            @Override
            protected Map<String, String> getParams() {
                Map<String, String> params = new HashMap<>();
                params.put("user1", myPhone);
                params.put("user2", partnerPhone);
                return params;
            }
        };
        queue.add(request);
    }
}