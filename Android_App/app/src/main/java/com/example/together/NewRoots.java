package com.example.together;

import android.app.AlertDialog;
import android.app.TimePickerDialog;
import android.content.SharedPreferences;
import android.graphics.Color;
import android.graphics.Typeface;
import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.widget.Button;
import android.widget.CheckBox;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.TimePicker;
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

import java.util.Calendar;
import java.util.HashMap;
import java.util.Map;

public class NewRoots extends AppCompatActivity {

    EditText editStartLocation, editDestination;
    Button btnSelectTime, btnSetupRoute;
    CheckBox cbSaturday, cbSunday, cbMonday, cbTuesday, cbWednesday, cbThursday, cbFriday;
    LinearLayout llSavedRoutesContainer;

    String selectedTime = "";
    String userPhone = "";

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_new_roots);

        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main), (v, insets) -> {
            Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom);
            return insets;
        });

        editStartLocation = findViewById(R.id.editStartLocation);
        editDestination = findViewById(R.id.editDestination);
        btnSelectTime = findViewById(R.id.btnSelectTime);
        btnSetupRoute = findViewById(R.id.btnSetupRoute);
        llSavedRoutesContainer = findViewById(R.id.llSavedRoutesContainer);

        cbSaturday = findViewById(R.id.cbSaturday);
        cbSunday = findViewById(R.id.cbSunday);
        cbMonday = findViewById(R.id.cbMonday);
        cbTuesday = findViewById(R.id.cbTuesday);
        cbWednesday = findViewById(R.id.cbWednesday);
        cbThursday = findViewById(R.id.cbThursday);
        cbFriday = findViewById(R.id.cbFriday);

        SharedPreferences sharedPreferences = getSharedPreferences("UserPrefs", MODE_PRIVATE);
        userPhone = sharedPreferences.getString("logged_phone", "");

        // টাইম সিলেক্ট বাটন
        btnSelectTime.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                Calendar calendar = Calendar.getInstance();
                int hour = calendar.get(Calendar.HOUR_OF_DAY);
                int minute = calendar.get(Calendar.MINUTE);

                TimePickerDialog timePickerDialog = new TimePickerDialog(NewRoots.this, new TimePickerDialog.OnTimeSetListener() {
                    @Override
                    public void onTimeSet(TimePicker view, int hourOfDay, int minute) {
                        String amPm;
                        int formattedHour;

                        if (hourOfDay >= 12) {
                            amPm = "PM";
                            formattedHour = (hourOfDay > 12) ? (hourOfDay - 12) : 12;
                        } else {
                            amPm = "AM";
                            formattedHour = (hourOfDay == 0) ? 12 : hourOfDay;
                        }

                        String formattedMinute = (minute < 10) ? ("0" + minute) : String.valueOf(minute);
                        selectedTime = formattedHour + ":" + formattedMinute + " " + amPm;
                        btnSelectTime.setText("⏰ " + selectedTime);
                    }
                }, hour, minute, false);

                timePickerDialog.show();
            }
        });

        // Setup Route বাটনে ক্লিক
        btnSetupRoute.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                String startLoc = editStartLocation.getText().toString().trim();
                String destination = editDestination.getText().toString().trim();

                StringBuilder selectedDays = new StringBuilder();
                if (cbSaturday.isChecked()) selectedDays.append("Saturday,");
                if (cbSunday.isChecked()) selectedDays.append("Sunday,");
                if (cbMonday.isChecked()) selectedDays.append("Monday,");
                if (cbTuesday.isChecked()) selectedDays.append("Tuesday,");
                if (cbWednesday.isChecked()) selectedDays.append("Wednesday,");
                if (cbThursday.isChecked()) selectedDays.append("Thursday,");
                if (cbFriday.isChecked()) selectedDays.append("Friday,");

                if (startLoc.isEmpty() || destination.isEmpty() || selectedTime.isEmpty() || selectedDays.length() == 0) {
                    Toast.makeText(NewRoots.this, "Please fill all fields, select time and days!", Toast.LENGTH_LONG).show();
                    return;
                }

                String daysStr = selectedDays.toString();
                if (daysStr.endsWith(",")) {
                    daysStr = daysStr.substring(0, daysStr.length() - 1);
                }

                if (userPhone.isEmpty()) {
                    Toast.makeText(NewRoots.this, "User not logged in!", Toast.LENGTH_SHORT).show();
                    return;
                }

                saveRouteToServer(userPhone, startLoc, destination, selectedTime, daysStr);
            }
        });

        // পেজ ওপেন হলেই আগে সেভ করা রুটগুলো লোড করা
        if (!userPhone.isEmpty()) {
            loadUserSavedRoutes();
        }
    }

    private void saveRouteToServer(String phone, String startLoc, String destination, String time, String days) {
        String url = "http://192.168.43.205/ride_matching/save_route.php";

        StringRequest stringRequest = new StringRequest(Request.Method.POST, url,
                response -> {
                    try {
                        JSONObject jsonObject = new JSONObject(response);
                        String status = jsonObject.getString("status");
                        String message = jsonObject.getString("message");

                        Toast.makeText(NewRoots.this, message, Toast.LENGTH_SHORT).show();

                        if (status.equals("success")) {
                            // ফর্ম রিসেট করা এবং নিচের লিস্ট রিফ্রেশ করা
                            editStartLocation.setText("");
                            editDestination.setText("");
                            selectedTime = "";
                            btnSelectTime.setText("⏰ Select Time (e.g. 09:00 AM)");

                            cbSaturday.setChecked(false);
                            cbSunday.setChecked(false);
                            cbMonday.setChecked(false);
                            cbTuesday.setChecked(false);
                            cbWednesday.setChecked(false);
                            cbThursday.setChecked(false);
                            cbFriday.setChecked(false);

                            loadUserSavedRoutes();
                        }
                    } catch (JSONException e) {
                        e.printStackTrace();
                        Toast.makeText(NewRoots.this, "Parsing Error: " + response, Toast.LENGTH_SHORT).show();
                    }
                },
                error -> Toast.makeText(NewRoots.this, "Connection Error: " + error.getMessage(), Toast.LENGTH_SHORT).show()) {
            @Override
            protected Map<String, String> getParams() {
                Map<String, String> params = new HashMap<>();
                params.put("phone", phone);
                params.put("current_location", startLoc);
                params.put("destination", destination);
                params.put("travel_time", time);
                params.put("days", days);
                return params;
            }
        };

        RequestQueue requestQueue = Volley.newRequestQueue(this);
        requestQueue.add(stringRequest);
    }

    private void loadUserSavedRoutes() {
        String url = "http://192.168.43.205/ride_matching/get_user_routes.php";

        StringRequest stringRequest = new StringRequest(Request.Method.POST, url,
                response -> {
                    llSavedRoutesContainer.removeAllViews();
                    try {
                        JSONObject jsonObject = new JSONObject(response);
                        String status = jsonObject.getString("status");

                        if (status.equals("success")) {
                            JSONArray dataArray = jsonObject.getJSONArray("data");
                            for (int i = 0; i < dataArray.length(); i++) {
                                JSONObject routeObj = dataArray.getJSONObject(i);
                                int routeId = routeObj.getInt("id");
                                String startLoc = routeObj.getString("current_location");
                                String dest = routeObj.getString("destination");
                                String time = routeObj.getString("travel_time");
                                String days = routeObj.getString("days");

                                addRouteCardToUI(routeId, startLoc, dest, time, days);
                            }
                        } else {
                            TextView tvEmpty = new TextView(NewRoots.this);
                            tvEmpty.setText("No regular routes saved yet.");
                            tvEmpty.setTextColor(Color.DKGRAY);
                            tvEmpty.setBackgroundColor(Color.parseColor("#CCFFFFFF"));
                            tvEmpty.setPadding(16, 12, 16, 12);
                            llSavedRoutesContainer.addView(tvEmpty);
                        }
                    } catch (JSONException e) {
                        e.printStackTrace();
                    }
                },
                error -> Toast.makeText(NewRoots.this, "Failed to load saved routes", Toast.LENGTH_SHORT).show()) {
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

    private void addRouteCardToUI(int routeId, String startLoc, String dest, String time, String days) {
        CardView cardView = new CardView(this);
        LinearLayout.LayoutParams cardParams = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
        );
        cardParams.setMargins(4, 10, 4, 10);
        cardView.setLayoutParams(cardParams);
        cardView.setRadius(24f);
        cardView.setCardElevation(6f);
        cardView.setCardBackgroundColor(Color.parseColor("#FFFFFF"));

        LinearLayout mainRow = new LinearLayout(this);
        mainRow.setOrientation(LinearLayout.HORIZONTAL);
        mainRow.setGravity(Gravity.CENTER_VERTICAL);
        mainRow.setPadding(32, 24, 24, 24);

        LinearLayout infoLayout = new LinearLayout(this);
        infoLayout.setOrientation(LinearLayout.VERTICAL);
        LinearLayout.LayoutParams infoParams = new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f);
        infoLayout.setLayoutParams(infoParams);

        TextView tvRouteTitle = new TextView(this);
        tvRouteTitle.setText("📍 " + startLoc + "  ➔  🎯 " + dest);
        tvRouteTitle.setTextSize(16f);
        tvRouteTitle.setTypeface(null, Typeface.BOLD);
        tvRouteTitle.setTextColor(Color.parseColor("#1B5E20"));

        TextView tvTime = new TextView(this);
        tvTime.setText("⏰ Time: " + time);
        tvTime.setTextSize(14f);
        tvTime.setTextColor(Color.parseColor("#212121"));
        tvTime.setPadding(0, 8, 0, 4);

        TextView tvDays = new TextView(this);
        tvDays.setText("📅 Days: " + days);
        tvDays.setTextSize(14f);
        tvDays.setTextColor(Color.parseColor("#424242"));

        infoLayout.addView(tvRouteTitle);
        infoLayout.addView(tvTime);
        infoLayout.addView(tvDays);

        // ডানপাশের ডিলিট বাটন
        TextView btnDelete = new TextView(this);
        btnDelete.setText("🗑️");
        btnDelete.setTextSize(20f);
        btnDelete.setPadding(20, 16, 20, 16);
        btnDelete.setOnClickListener(v -> {
            new AlertDialog.Builder(NewRoots.this)
                    .setTitle("Delete Route")
                    .setMessage("Are you sure you want to delete this route (" + startLoc + " ➔ " + dest + ")?")
                    .setPositiveButton("Yes, Delete", (dialog, which) -> deleteRouteFromServer(routeId))
                    .setNegativeButton("Cancel", null)
                    .show();
        });

        mainRow.addView(infoLayout);
        mainRow.addView(btnDelete);

        cardView.addView(mainRow);
        llSavedRoutesContainer.addView(cardView);
    }

    private void deleteRouteFromServer(int routeId) {
        String url = "http://192.168.43.205/ride_matching/delete_route.php";

        StringRequest stringRequest = new StringRequest(Request.Method.POST, url,
                response -> {
                    try {
                        JSONObject jsonObject = new JSONObject(response);
                        Toast.makeText(NewRoots.this, jsonObject.getString("message"), Toast.LENGTH_SHORT).show();
                        if (jsonObject.getString("status").equals("success")) {
                            loadUserSavedRoutes(); // ডিলিট হওয়ার পর লিস্ট রিফ্রেশ করা
                        }
                    } catch (JSONException e) {
                        e.printStackTrace();
                    }
                },
                error -> Toast.makeText(NewRoots.this, "Connection Error!", Toast.LENGTH_SHORT).show()) {
            @Override
            protected Map<String, String> getParams() {
                Map<String, String> params = new HashMap<>();
                params.put("id", String.valueOf(routeId));
                return params;
            }
        };

        RequestQueue requestQueue = Volley.newRequestQueue(this);
        requestQueue.add(stringRequest);
    }
}