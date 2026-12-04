package com.example.together;

import android.app.Dialog;
import android.content.Intent;
import android.content.SharedPreferences;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Color;
import android.graphics.drawable.ColorDrawable;
import android.net.Uri;
import android.os.Bundle;
import android.util.Base64;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.view.Window;
import android.widget.Button;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

import com.android.volley.Request;
import com.android.volley.RequestQueue;
import com.android.volley.Response;
import com.android.volley.VolleyError;
import com.android.volley.toolbox.StringRequest;
import com.android.volley.toolbox.Volley;

import org.json.JSONException;
import org.json.JSONObject;

import java.net.URLEncoder;
import java.util.HashMap;
import java.util.Map;

public class Profile extends AppCompatActivity {

    TextView tvProfileName, tvProfilePhone, tvProfileBloodGroup;
    TextView tvProfileAvatar, tvHeaderProfileName, tvProfileRoleTag;
    ImageView ivProfileStudentId, ivProfileNid;
    LinearLayout llContactButtons;
    Button btnEditProfile, btnCallPartner, btnWhatsappPartner, btnChatPartner;

    boolean isOwnProfile = true;
    String loadedPartnerPhone = "";
    String loadedPartnerName = "";
    Bitmap loadedStudentIdBitmap = null;
    Bitmap loadedNidBitmap = null;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_profile);

        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main), (v, insets) -> {
            Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom);
            return insets;
        });

        tvProfileName = findViewById(R.id.tvProfileName);
        tvProfilePhone = findViewById(R.id.tvProfilePhone);
        tvProfileBloodGroup = findViewById(R.id.tvProfileBloodGroup);
        tvProfileAvatar = findViewById(R.id.tvProfileAvatar);
        tvHeaderProfileName = findViewById(R.id.tvHeaderProfileName);
        tvProfileRoleTag = findViewById(R.id.tvProfileRoleTag);

        ivProfileStudentId = findViewById(R.id.ivProfileStudentId);
        ivProfileNid = findViewById(R.id.ivProfileNid);
        btnEditProfile = findViewById(R.id.btnEditProfile);

        llContactButtons = findViewById(R.id.llContactButtons);
        btnCallPartner = findViewById(R.id.btnCallPartner);
        btnWhatsappPartner = findViewById(R.id.btnWhatsappPartner);
        btnChatPartner = findViewById(R.id.btnChatPartner);

        // কার্ডের ছবিতে ক্লিক করলে ফুল-স্ক্রিন পপ-আপে দেখাবে
        ivProfileStudentId.setOnClickListener(v -> {
            if (loadedStudentIdBitmap != null) {
                showFullScreenCardDialog("Student ID Card", loadedStudentIdBitmap);
            } else {
                Toast.makeText(this, "No Student ID card uploaded", Toast.LENGTH_SHORT).show();
            }
        });

        ivProfileNid.setOnClickListener(v -> {
            if (loadedNidBitmap != null) {
                showFullScreenCardDialog("NID Card", loadedNidBitmap);
            } else {
                Toast.makeText(this, "No NID card uploaded", Toast.LENGTH_SHORT).show();
            }
        });

        SharedPreferences sharedPreferences = getSharedPreferences("UserPrefs", MODE_PRIVATE);
        String myPhone = sharedPreferences.getString("logged_phone", "");
        String targetPhone = getIntent().getStringExtra("target_phone");

        // যদি target_phone থাকে এবং সেটি নিজের নম্বর না হয়, তবে পার্টনারের প্রোফাইল দেখাবে
        if (targetPhone != null && !targetPhone.isEmpty() && !targetPhone.equals(myPhone)) {
            isOwnProfile = false;
            loadedPartnerPhone = targetPhone;

            tvProfileRoleTag.setText("🤝 Together Partner Profile");
            btnEditProfile.setVisibility(View.GONE);
            llContactButtons.setVisibility(View.VISIBLE);

            loadUserProfile(targetPhone);
        } else {
            // ইউজার নিজে নিজের প্রোফাইল দেখছে (Call, WhatsApp ও Chat বাটন লুকানো থাকবে)
            isOwnProfile = true;
            tvProfileRoleTag.setText("👤 My Personal Profile");
            btnEditProfile.setVisibility(View.VISIBLE);
            llContactButtons.setVisibility(View.GONE);

            btnEditProfile.setOnClickListener(v -> {
                Intent intent = new Intent(Profile.this, EditProfile.class);
                startActivity(intent);
            });

            if (!myPhone.isEmpty()) {
                loadUserProfile(myPhone);
            } else {
                Toast.makeText(this, "User phone not found!", Toast.LENGTH_SHORT).show();
            }
        }

        // ফোন কল বাটনে ক্লিক করলে
        btnCallPartner.setOnClickListener(v -> {
            if (!loadedPartnerPhone.isEmpty()) {
                Intent callIntent = new Intent(Intent.ACTION_DIAL);
                callIntent.setData(Uri.parse("tel:" + loadedPartnerPhone));
                startActivity(callIntent);
            } else {
                Toast.makeText(Profile.this, "Phone number not available!", Toast.LENGTH_SHORT).show();
            }
        });

        // WhatsApp বাটনে ক্লিক করলে
        btnWhatsappPartner.setOnClickListener(v -> {
            if (!loadedPartnerPhone.isEmpty()) {
                openWhatsAppChat(loadedPartnerPhone);
            } else {
                Toast.makeText(Profile.this, "Phone number not available!", Toast.LENGTH_SHORT).show();
            }
        });

        // In-App Chat বাটনে ক্লিক করলে
        btnChatPartner.setOnClickListener(v -> {
            if (!loadedPartnerPhone.isEmpty()) {
                Intent chatIntent = new Intent(Profile.this, ChatActivity.class);
                chatIntent.putExtra("partner_phone", loadedPartnerPhone);
                chatIntent.putExtra("partner_name", loadedPartnerName);
                startActivity(chatIntent);
            } else {
                Toast.makeText(Profile.this, "Partner info not loaded yet!", Toast.LENGTH_SHORT).show();
            }
        });
    }

    private void showFullScreenCardDialog(String title, Bitmap cardBitmap) {
        Dialog dialog = new Dialog(this);
        dialog.requestWindowFeature(Window.FEATURE_NO_TITLE);

        LinearLayout container = new LinearLayout(this);
        container.setOrientation(LinearLayout.VERTICAL);
        container.setBackgroundColor(Color.parseColor("#E6000000"));
        container.setPadding(32, 48, 32, 48);
        container.setGravity(Gravity.CENTER);

        TextView tvTitle = new TextView(this);
        tvTitle.setText(title);
        tvTitle.setTextColor(Color.WHITE);
        tvTitle.setTextSize(20f);
        tvTitle.setGravity(Gravity.CENTER);
        tvTitle.setPadding(0, 0, 0, 24);

        ImageView fullImageView = new ImageView(this);
        LinearLayout.LayoutParams imgParams = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, 0, 1.0f);
        fullImageView.setLayoutParams(imgParams);
        fullImageView.setScaleType(ImageView.ScaleType.FIT_CENTER);
        fullImageView.setImageBitmap(cardBitmap);

        Button btnClose = new Button(this);
        btnClose.setText("✕ Close Preview");
        btnClose.setTextColor(Color.WHITE);
        btnClose.setBackgroundColor(Color.parseColor("#D32F2F"));
        LinearLayout.LayoutParams btnParams = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        btnParams.setMargins(0, 32, 0, 0);
        btnClose.setLayoutParams(btnParams);
        btnClose.setOnClickListener(v -> dialog.dismiss());

        container.addView(tvTitle);
        container.addView(fullImageView);
        container.addView(btnClose);

        dialog.setContentView(container);
        if (dialog.getWindow() != null) {
            dialog.getWindow().setLayout(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT);
            dialog.getWindow().setBackgroundDrawable(new ColorDrawable(Color.TRANSPARENT));
        }
        dialog.show();
    }

    private void openWhatsAppChat(String phone) {
        try {
            String cleanPhone = phone.replaceAll("[^0-9+]", "");
            if (cleanPhone.startsWith("01")) {
                cleanPhone = "+88" + cleanPhone;
            } else if (cleanPhone.startsWith("880")) {
                cleanPhone = "+" + cleanPhone;
            }

            String message = "Assalamu Alaikum! I found your number on the Together app.";
            String url = "https://api.whatsapp.com/send?phone=" + cleanPhone + "&text=" + URLEncoder.encode(message, "UTF-8");

            Intent whatsappIntent = new Intent(Intent.ACTION_VIEW);
            whatsappIntent.setData(Uri.parse(url));
            startActivity(whatsappIntent);

        } catch (Exception e) {
            e.printStackTrace();
            Toast.makeText(this, "WhatsApp is not installed on your device!", Toast.LENGTH_SHORT).show();
        }
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (isOwnProfile) {
            SharedPreferences sharedPreferences = getSharedPreferences("UserPrefs", MODE_PRIVATE);
            String myPhone = sharedPreferences.getString("logged_phone", "");
            if (!myPhone.isEmpty()) {
                loadUserProfile(myPhone);
            }
        }
    }

    private void loadUserProfile(String phone) {
        String url = "http://192.168.43.205/ride_matching/get_profile.php";

        StringRequest stringRequest = new StringRequest(Request.Method.POST, url,
                new Response.Listener<String>() {
                    @Override
                    public void onResponse(String response) {
                        try {
                            JSONObject jsonObject = new JSONObject(response);
                            String status = jsonObject.getString("status");

                            if (status.equals("success")) {
                                JSONObject data = jsonObject.getJSONObject("data");
                                String fullName = data.getString("first_name") + " " + data.getString("last_name");
                                String userPhone = data.getString("phone");
                                String bloodGroup = data.getString("blood_group");
                                String studentIdBase64 = data.getString("student_id_image");
                                String nidBase64 = data.getString("nid_image");

                                loadedPartnerPhone = userPhone;
                                loadedPartnerName = fullName.trim();

                                tvProfileName.setText(loadedPartnerName);
                                tvHeaderProfileName.setText(loadedPartnerName);
                                if (!loadedPartnerName.isEmpty()) {
                                    tvProfileAvatar.setText(loadedPartnerName.substring(0, 1).toUpperCase());
                                }

                                tvProfilePhone.setText(userPhone);
                                tvProfileBloodGroup.setText(bloodGroup);

                                if (!studentIdBase64.isEmpty()) {
                                    loadedStudentIdBitmap = base64ToBitmap(studentIdBase64);
                                    ivProfileStudentId.setImageBitmap(loadedStudentIdBitmap);
                                }

                                if (!nidBase64.isEmpty()) {
                                    loadedNidBitmap = base64ToBitmap(nidBase64);
                                    ivProfileNid.setImageBitmap(loadedNidBitmap);
                                }

                            } else {
                                Toast.makeText(Profile.this, jsonObject.getString("message"), Toast.LENGTH_SHORT).show();
                            }
                        } catch (JSONException e) {
                            e.printStackTrace();
                            Toast.makeText(Profile.this, "Parsing Error: " + response, Toast.LENGTH_SHORT).show();
                        }
                    }
                },
                new Response.ErrorListener() {
                    @Override
                    public void onErrorResponse(VolleyError error) {
                        Toast.makeText(Profile.this, "Connection Error: " + error.getMessage(), Toast.LENGTH_SHORT).show();
                    }
                }) {
            @Override
            protected Map<String, String> getParams() {
                Map<String, String> params = new HashMap<>();
                params.put("phone", phone);
                return params;
            }
        };

        RequestQueue requestQueue = Volley.newRequestQueue(this);
        requestQueue.add(stringRequest);
    }

    private Bitmap base64ToBitmap(String base64Str) {
        byte[] decodedBytes = Base64.decode(base64Str, Base64.DEFAULT);
        return BitmapFactory.decodeByteArray(decodedBytes, 0, decodedBytes.length);
    }
}