package com.example.together;

import android.app.AlertDialog;
import android.app.DatePickerDialog;
import android.content.SharedPreferences;
import android.graphics.Color;
import android.graphics.Typeface;
import android.os.Bundle;
import android.view.Gravity;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.Spinner;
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

import org.json.JSONException;
import org.json.JSONObject;

import java.text.SimpleDateFormat;
import java.util.Calendar;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;

public class SetBloodInfo extends AppCompatActivity {

    EditText etDonorName, etDonorDistrict, etDonorArea;
    Spinner spDonorBloodGroup;
    Button btnSelectLastDonationDate, btnResetNeverDonated, btnSaveBloodInfo;
    LinearLayout llUserBloodContainer;

    String selectedDonationDate = "Never Donated";
    String userPhone = "";
    String[] bloodGroups = {"A+", "A-", "B+", "B-", "O+", "O-", "AB+", "AB-"};
    ArrayAdapter<String> bloodAdapter;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_set_blood_info);

        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main), (v, insets) -> {
            Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom);
            return insets;
        });

        etDonorName = findViewById(R.id.etDonorName);
        etDonorDistrict = findViewById(R.id.etDonorDistrict);
        etDonorArea = findViewById(R.id.etDonorArea);
        spDonorBloodGroup = findViewById(R.id.spDonorBloodGroup);
        btnSelectLastDonationDate = findViewById(R.id.btnSelectLastDonationDate);
        btnResetNeverDonated = findViewById(R.id.btnResetNeverDonated);
        btnSaveBloodInfo = findViewById(R.id.btnSaveBloodInfo);
        llUserBloodContainer = findViewById(R.id.llUserBloodContainer);

        SharedPreferences sharedPreferences = getSharedPreferences("UserPrefs", MODE_PRIVATE);
        userPhone = sharedPreferences.getString("logged_phone", "");

        // Blood Group Spinner সেটআপ
        bloodAdapter = new ArrayAdapter<>(this, android.R.layout.simple_spinner_dropdown_item, bloodGroups);
        spDonorBloodGroup.setAdapter(bloodAdapter);

        // Last Donation Date সিলেক্ট করার ডায়ালগ (শুধুমাত্র অতীত বা আজকের তারিখ সিলেক্ট করা যাবে)
        btnSelectLastDonationDate.setOnClickListener(v -> {
            Calendar calendar = Calendar.getInstance();
            DatePickerDialog datePickerDialog = new DatePickerDialog(SetBloodInfo.this,
                    (view, year, month, dayOfMonth) -> {
                        Calendar chosenDate = Calendar.getInstance();
                        chosenDate.set(year, month, dayOfMonth);
                        SimpleDateFormat sdf = new SimpleDateFormat("dd MMM yyyy", Locale.ENGLISH);
                        selectedDonationDate = sdf.format(chosenDate.getTime());
                        btnSelectLastDonationDate.setText("📅 Last Donated: " + selectedDonationDate);
                    },
                    calendar.get(Calendar.YEAR),
                    calendar.get(Calendar.MONTH),
                    calendar.get(Calendar.DAY_OF_MONTH));
            // ভবিষ্যতের তারিখ বন্ধ রাখা
            datePickerDialog.getDatePicker().setMaxDate(System.currentTimeMillis());
            datePickerDialog.show();
        });

        // "Never" বাটনে ক্লিক করলে Never Donated রিসেট হওয়া
        btnResetNeverDonated.setOnClickListener(v -> {
            selectedDonationDate = "Never Donated";
            btnSelectLastDonationDate.setText("📅 Never Donated (Tap to select)");
        });

        // সেভ বাটনে ক্লিক
        btnSaveBloodInfo.setOnClickListener(v -> saveBloodDonorInfo());

        if (!userPhone.isEmpty()) {
            autoFillProfileData();
            loadUserBloodInfo();
        }
    }

    // প্রোফাইল থেকে নাম এবং ব্লাড গ্রুপ অটো-ফিল করা
    private void autoFillProfileData() {
        String url = "http://192.168.43.205/ride_matching/get_profile.php";

        StringRequest stringRequest = new StringRequest(Request.Method.POST, url,
                response -> {
                    try {
                        JSONObject jsonObject = new JSONObject(response);
                        if (jsonObject.getString("status").equals("success")) {
                            JSONObject data = jsonObject.getJSONObject("data");
                            String fullName = data.getString("first_name") + " " + data.getString("last_name");
                            String bloodGroup = data.getString("blood_group");

                            etDonorName.setText(fullName);

                            int spinnerPosition = bloodAdapter.getPosition(bloodGroup);
                            if (spinnerPosition >= 0) {
                                spDonorBloodGroup.setSelection(spinnerPosition);
                            }
                        }
                    } catch (JSONException e) {
                        e.printStackTrace();
                    }
                },
                error -> { }) {
            @Override
            protected Map<String, String> getParams() {
                Map<String, String> params = new HashMap<>();
                params.put("phone", userPhone);
                return params;
            }
        };

        RequestQueue requestQueue = Volley.newRequestQueue(this);
        requestQueue.add(stringRequest);
    }

    private void saveBloodDonorInfo() {
        String donorName = etDonorName.getText().toString().trim();
        String bloodGroup = spDonorBloodGroup.getSelectedItem().toString();
        String district = etDonorDistrict.getText().toString().trim();
        String area = etDonorArea.getText().toString().trim();

        if (donorName.isEmpty() || district.isEmpty() || area.isEmpty()) {
            Toast.makeText(this, "Please fill Name, District, and Area!", Toast.LENGTH_LONG).show();
            return;
        }

        String url = "http://192.168.43.205/ride_matching/save_blood_info.php";

        StringRequest stringRequest = new StringRequest(Request.Method.POST, url,
                response -> {
                    try {
                        JSONObject jsonObject = new JSONObject(response);
                        Toast.makeText(SetBloodInfo.this, jsonObject.getString("message"), Toast.LENGTH_SHORT).show();

                        if (jsonObject.getString("status").equals("success")) {
                            loadUserBloodInfo();
                        }
                    } catch (JSONException e) {
                        e.printStackTrace();
                        Toast.makeText(SetBloodInfo.this, "Parsing Error: " + response, Toast.LENGTH_SHORT).show();
                    }
                },
                error -> Toast.makeText(SetBloodInfo.this, "Connection Error: " + error.getMessage(), Toast.LENGTH_SHORT).show()) {
            @Override
            protected Map<String, String> getParams() {
                Map<String, String> params = new HashMap<>();
                params.put("phone", userPhone);
                params.put("donor_name", donorName);
                params.put("blood_group", bloodGroup);
                params.put("district", district);
                params.put("area", area);
                params.put("last_donation_date", selectedDonationDate);
                return params;
            }
        };

        RequestQueue requestQueue = Volley.newRequestQueue(this);
        requestQueue.add(stringRequest);
    }

    private void loadUserBloodInfo() {
        String url = "http://192.168.43.205/ride_matching/get_user_blood_info.php";

        StringRequest stringRequest = new StringRequest(Request.Method.POST, url,
                response -> {
                    llUserBloodContainer.removeAllViews();
                    try {
                        JSONObject jsonObject = new JSONObject(response);
                        String status = jsonObject.getString("status");

                        if (status.equals("success")) {
                            JSONObject data = jsonObject.getJSONObject("data");
                            int id = data.getInt("id");
                            String name = data.getString("donor_name");
                            String blood = data.getString("blood_group");
                            String district = data.getString("district");
                            String area = data.getString("area");
                            String lastDonation = data.getString("last_donation_date");

                            addBloodCardToUI(id, name, blood, district, area, lastDonation);
                        } else {
                            TextView tvEmpty = new TextView(SetBloodInfo.this);
                            tvEmpty.setText("You haven't registered as a blood donor yet.");
                            tvEmpty.setTextColor(Color.GRAY);
                            tvEmpty.setPadding(8, 8, 8, 8);
                            llUserBloodContainer.addView(tvEmpty);
                        }
                    } catch (JSONException e) {
                        e.printStackTrace();
                    }
                },
                error -> Toast.makeText(SetBloodInfo.this, "Failed to load blood info", Toast.LENGTH_SHORT).show()) {
            @Override
            protected Map<String, String> getParams() {
                Map<String, String> params = new HashMap<>();
                params.put("phone", userPhone);
                return params;
            }
        };

        RequestQueue requestQueue = Volley.newRequestQueue(this);
        requestQueue.add(stringRequest);
    }

    private void addBloodCardToUI(int id, String name, String blood, String district, String area, String lastDonation) {
        CardView cardView = new CardView(this);
        LinearLayout.LayoutParams cardParams = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
        );
        cardParams.setMargins(4, 10, 4, 10);
        cardView.setLayoutParams(cardParams);
        cardView.setRadius(24f);
        cardView.setCardElevation(6f);
        cardView.setCardBackgroundColor(Color.parseColor("#FFEBEE"));

        LinearLayout mainRow = new LinearLayout(this);
        mainRow.setOrientation(LinearLayout.HORIZONTAL);
        mainRow.setGravity(Gravity.CENTER_VERTICAL);
        mainRow.setPadding(32, 24, 24, 24);

        LinearLayout infoLayout = new LinearLayout(this);
        infoLayout.setOrientation(LinearLayout.VERTICAL);
        LinearLayout.LayoutParams infoParams = new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f);
        infoLayout.setLayoutParams(infoParams);

        TextView tvTitle = new TextView(this);
        tvTitle.setText("👤 " + name + "  (🩸 " + blood + ")");
        tvTitle.setTextSize(17f);
        tvTitle.setTypeface(null, Typeface.BOLD);
        tvTitle.setTextColor(Color.parseColor("#B71C1C"));

        TextView tvLocation = new TextView(this);
        tvLocation.setText("📍 " + area + ", " + district);
        tvLocation.setTextSize(14f);
        tvLocation.setTextColor(Color.parseColor("#212121"));
        tvLocation.setPadding(0, 8, 0, 4);

        TextView tvLastDonation = new TextView(this);
        tvLastDonation.setText("📅 Last Donation: " + lastDonation);
        tvLastDonation.setTextSize(14f);
        tvLastDonation.setTextColor(Color.parseColor("#424242"));

        infoLayout.addView(tvTitle);
        infoLayout.addView(tvLocation);
        infoLayout.addView(tvLastDonation);

        // ডিলিট বাটন
        TextView btnDelete = new TextView(this);
        btnDelete.setText("🗑️");
        btnDelete.setTextSize(20f);
        btnDelete.setPadding(20, 16, 20, 16);
        btnDelete.setOnClickListener(v -> {
            new AlertDialog.Builder(SetBloodInfo.this)
                    .setTitle("Remove Donor Info")
                    .setMessage("Are you sure you want to remove yourself from the Blood Donor list?")
                    .setPositiveButton("Yes, Remove", (dialog, which) -> deleteBloodInfo(id))
                    .setNegativeButton("Cancel", null)
                    .show();
        });

        mainRow.addView(infoLayout);
        mainRow.addView(btnDelete);

        cardView.addView(mainRow);
        llUserBloodContainer.addView(cardView);
    }

    private void deleteBloodInfo(int id) {
        String url = "http://192.168.43.205/ride_matching/delete_blood_info.php";

        StringRequest stringRequest = new StringRequest(Request.Method.POST, url,
                response -> {
                    try {
                        JSONObject jsonObject = new JSONObject(response);
                        Toast.makeText(SetBloodInfo.this, jsonObject.getString("message"), Toast.LENGTH_SHORT).show();
                        if (jsonObject.getString("status").equals("success")) {
                            loadUserBloodInfo();
                        }
                    } catch (JSONException e) {
                        e.printStackTrace();
                    }
                },
                error -> Toast.makeText(SetBloodInfo.this, "Connection Error!", Toast.LENGTH_SHORT).show()) {
            @Override
            protected Map<String, String> getParams() {
                Map<String, String> params = new HashMap<>();
                params.put("id", String.valueOf(id));
                return params;
            }
        };

        RequestQueue requestQueue = Volley.newRequestQueue(this);
        requestQueue.add(stringRequest);
    }
}