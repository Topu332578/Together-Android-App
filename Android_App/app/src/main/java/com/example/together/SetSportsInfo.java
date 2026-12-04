package com.example.together;

import android.app.AlertDialog;
import android.app.DatePickerDialog;
import android.app.TimePickerDialog;
import android.content.SharedPreferences;
import android.graphics.Color;
import android.graphics.Typeface;
import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.widget.AdapterView;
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

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.text.SimpleDateFormat;
import java.util.Calendar;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;

public class SetSportsInfo extends AppCompatActivity {

    Spinner spSportName;
    EditText etCustomSportName, etStadiumLocation;
    Button btnSelectSportDate, btnSelectSportTime, btnSaveSportInfo;
    LinearLayout llUserSportsContainer;

    String selectedDate = "";
    String selectedTime = "";
    String userPhone = "";

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_set_sports_info);

        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main), (v, insets) -> {
            Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom);
            return insets;
        });

        spSportName = findViewById(R.id.spSportName);
        etCustomSportName = findViewById(R.id.etCustomSportName);
        etStadiumLocation = findViewById(R.id.etStadiumLocation);
        btnSelectSportDate = findViewById(R.id.btnSelectSportDate);
        btnSelectSportTime = findViewById(R.id.btnSelectSportTime);
        btnSaveSportInfo = findViewById(R.id.btnSaveSportInfo);
        llUserSportsContainer = findViewById(R.id.llUserSportsContainer);

        SharedPreferences sharedPreferences = getSharedPreferences("UserPrefs", MODE_PRIVATE);
        userPhone = sharedPreferences.getString("logged_phone", "");

        String[] sportsList = {"Cricket", "Football", "Badminton", "Basketball", "Table Tennis", "Chess", "Volleyball", "Other"};
        ArrayAdapter<String> sportAdapter = new ArrayAdapter<>(this, android.R.layout.simple_spinner_dropdown_item, sportsList);
        spSportName.setAdapter(sportAdapter);

        spSportName.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            @Override
            public void onItemSelected(AdapterView<?> parent, View view, int position, long id) {
                if (sportsList[position].equals("Other")) {
                    etCustomSportName.setVisibility(View.VISIBLE);
                } else {
                    etCustomSportName.setVisibility(View.GONE);
                }
            }

            @Override
            public void onNothingSelected(AdapterView<?> parent) { }
        });

        btnSelectSportDate.setOnClickListener(v -> {
            Calendar calendar = Calendar.getInstance();
            DatePickerDialog datePickerDialog = new DatePickerDialog(SetSportsInfo.this,
                    (view, year, month, dayOfMonth) -> {
                        Calendar chosenDate = Calendar.getInstance();
                        chosenDate.set(year, month, dayOfMonth);
                        SimpleDateFormat sdf = new SimpleDateFormat("dd MMM yyyy", Locale.ENGLISH);
                        selectedDate = sdf.format(chosenDate.getTime());
                        btnSelectSportDate.setText("📅 " + selectedDate);
                    },
                    calendar.get(Calendar.YEAR),
                    calendar.get(Calendar.MONTH),
                    calendar.get(Calendar.DAY_OF_MONTH));
            datePickerDialog.getDatePicker().setMinDate(System.currentTimeMillis() - 1000);
            datePickerDialog.show();
        });

        btnSelectSportTime.setOnClickListener(v -> {
            Calendar calendar = Calendar.getInstance();
            int hour = calendar.get(Calendar.HOUR_OF_DAY);
            int minute = calendar.get(Calendar.MINUTE);

            TimePickerDialog timePickerDialog = new TimePickerDialog(SetSportsInfo.this,
                    (view, hourOfDay, selectedMinute) -> {
                        String amPm;
                        int formattedHour;

                        if (hourOfDay >= 12) {
                            amPm = "PM";
                            formattedHour = (hourOfDay > 12) ? (hourOfDay - 12) : 12;
                        } else {
                            amPm = "AM";
                            formattedHour = (hourOfDay == 0) ? 12 : hourOfDay;
                        }

                        String formattedMinute = (selectedMinute < 10) ? ("0" + selectedMinute) : String.valueOf(selectedMinute);
                        selectedTime = formattedHour + ":" + formattedMinute + " " + amPm;
                        btnSelectSportTime.setText("⏰ " + selectedTime);
                    }, hour, minute, false);
            timePickerDialog.show();
        });

        btnSaveSportInfo.setOnClickListener(v -> saveSportSchedule());

        if (!userPhone.isEmpty()) {
            loadUserScheduledSports();
        }
    }

    private void saveSportSchedule() {
        String sportName = spSportName.getSelectedItem().toString();
        if (sportName.equals("Other")) {
            sportName = etCustomSportName.getText().toString().trim();
        }
        String stadium = etStadiumLocation.getText().toString().trim();

        if (sportName.isEmpty() || selectedDate.isEmpty() || selectedTime.isEmpty()) {
            Toast.makeText(this, "Please select sport name, date, and time!", Toast.LENGTH_LONG).show();
            return;
        }

        String finalSportName = sportName;
        String url = "http://192.168.43.205/ride_matching/save_sport.php";

        StringRequest stringRequest = new StringRequest(Request.Method.POST, url,
                response -> {
                    try {
                        JSONObject jsonObject = new JSONObject(response);
                        Toast.makeText(SetSportsInfo.this, jsonObject.getString("message"), Toast.LENGTH_SHORT).show();

                        if (jsonObject.getString("status").equals("success")) {
                            etCustomSportName.setText("");
                            etStadiumLocation.setText("");
                            selectedDate = "";
                            selectedTime = "";
                            btnSelectSportDate.setText("📅 Select Date (e.g. 20 Nov 2026)");
                            btnSelectSportTime.setText("⏰ Select Time (e.g. 04:30 PM)");

                            loadUserScheduledSports();
                        }
                    } catch (JSONException e) {
                        e.printStackTrace();
                        Toast.makeText(SetSportsInfo.this, "Parsing Error: " + response, Toast.LENGTH_SHORT).show();
                    }
                },
                error -> Toast.makeText(SetSportsInfo.this, "Connection Error: " + error.getMessage(), Toast.LENGTH_SHORT).show()) {
            @Override
            protected Map<String, String> getParams() {
                Map<String, String> params = new HashMap<>();
                params.put("phone", userPhone);
                params.put("sport_name", finalSportName);
                params.put("sport_date", selectedDate);
                params.put("sport_time", selectedTime);
                params.put("stadium", stadium);
                return params;
            }
        };

        RequestQueue requestQueue = Volley.newRequestQueue(this);
        requestQueue.add(stringRequest);
    }

    private void loadUserScheduledSports() {
        String url = "http://192.168.43.205/ride_matching/get_user_sports.php";

        StringRequest stringRequest = new StringRequest(Request.Method.POST, url,
                response -> {
                    llUserSportsContainer.removeAllViews();
                    try {
                        JSONObject jsonObject = new JSONObject(response);
                        String status = jsonObject.getString("status");

                        if (status.equals("success")) {
                            JSONArray dataArray = jsonObject.getJSONArray("data");
                            for (int i = 0; i < dataArray.length(); i++) {
                                JSONObject sportObj = dataArray.getJSONObject(i);
                                int scheduleId = sportObj.getInt("id");
                                String name = sportObj.getString("sport_name");
                                String date = sportObj.getString("sport_date");
                                String time = sportObj.getString("sport_time");
                                String stadium = sportObj.optString("stadium", "");

                                addSportCardToUI(scheduleId, name, date, time, stadium);
                            }
                        } else {
                            TextView tvEmpty = new TextView(SetSportsInfo.this);
                            tvEmpty.setText("No sports scheduled yet.");
                            tvEmpty.setTextColor(Color.GRAY);
                            tvEmpty.setPadding(8, 8, 8, 8);
                            llUserSportsContainer.addView(tvEmpty);
                        }
                    } catch (JSONException e) {
                        e.printStackTrace();
                    }
                },
                error -> Toast.makeText(SetSportsInfo.this, "Failed to load schedules", Toast.LENGTH_SHORT).show()) {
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

    private void addSportCardToUI(int scheduleId, String sportName, String date, String time, String stadium) {
        CardView cardView = new CardView(this);
        LinearLayout.LayoutParams cardParams = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
        );
        cardParams.setMargins(4, 10, 4, 10);
        cardView.setLayoutParams(cardParams);
        cardView.setRadius(24f);
        cardView.setCardElevation(6f);
        cardView.setCardBackgroundColor(Color.parseColor("#F3E5F5"));

        // মেইন অনুভূমিক লেআউট (বামে তথ্য, ডানে ডিলিট বাটন)
        LinearLayout mainRow = new LinearLayout(this);
        mainRow.setOrientation(LinearLayout.HORIZONTAL);
        mainRow.setGravity(Gravity.CENTER_VERTICAL);
        mainRow.setPadding(32, 24, 24, 24);

        // বামের তথ্যের কলাম
        LinearLayout infoLayout = new LinearLayout(this);
        infoLayout.setOrientation(LinearLayout.VERTICAL);
        LinearLayout.LayoutParams infoParams = new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f);
        infoLayout.setLayoutParams(infoParams);

        TextView tvTitle = new TextView(this);
        tvTitle.setText("🏆 " + sportName);
        tvTitle.setTextSize(17f);
        tvTitle.setTypeface(null, Typeface.BOLD);
        tvTitle.setTextColor(Color.parseColor("#6A1B9A"));

        TextView tvDateTime = new TextView(this);
        tvDateTime.setText("📅 " + date + "  •  ⏰ " + time);
        tvDateTime.setTextSize(14f);
        tvDateTime.setTextColor(Color.parseColor("#212121"));
        tvDateTime.setPadding(0, 8, 0, 4);

        infoLayout.addView(tvTitle);
        infoLayout.addView(tvDateTime);

        if (!stadium.isEmpty()) {
            TextView tvStadium = new TextView(this);
            tvStadium.setText("🏟️ Location: " + stadium);
            tvStadium.setTextSize(14f);
            tvStadium.setTextColor(Color.parseColor("#424242"));
            infoLayout.addView(tvStadium);
        }

        // ডানপাশের ডিলিট বাটন
        TextView btnDelete = new TextView(this);
        btnDelete.setText("🗑️");
        btnDelete.setTextSize(20f);
        btnDelete.setPadding(20, 16, 20, 16);
        btnDelete.setOnClickListener(v -> {
            new AlertDialog.Builder(SetSportsInfo.this)
                    .setTitle("Delete Schedule")
                    .setMessage("Are you sure you want to remove this " + sportName + " schedule?")
                    .setPositiveButton("Yes, Delete", (dialog, which) -> deleteSportSchedule(scheduleId))
                    .setNegativeButton("Cancel", null)
                    .show();
        });

        mainRow.addView(infoLayout);
        mainRow.addView(btnDelete);

        cardView.addView(mainRow);
        llUserSportsContainer.addView(cardView);
    }

    private void deleteSportSchedule(int scheduleId) {
        String url = "http://192.168.43.205/ride_matching/delete_sport.php";

        StringRequest stringRequest = new StringRequest(Request.Method.POST, url,
                response -> {
                    try {
                        JSONObject jsonObject = new JSONObject(response);
                        Toast.makeText(SetSportsInfo.this, jsonObject.getString("message"), Toast.LENGTH_SHORT).show();
                        if (jsonObject.getString("status").equals("success")) {
                            loadUserScheduledSports(); // ডিলিট হওয়ার পর লিস্ট রিফ্রেশ করা
                        }
                    } catch (JSONException e) {
                        e.printStackTrace();
                    }
                },
                error -> Toast.makeText(SetSportsInfo.this, "Connection Error!", Toast.LENGTH_SHORT).show()) {
            @Override
            protected Map<String, String> getParams() {
                Map<String, String> params = new HashMap<>();
                params.put("id", String.valueOf(scheduleId));
                return params;
            }
        };

        RequestQueue requestQueue = Volley.newRequestQueue(this);
        requestQueue.add(stringRequest);
    }
}