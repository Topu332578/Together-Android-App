package com.example.together;

import android.app.AlertDialog;
import android.app.DatePickerDialog;
import android.app.TimePickerDialog;
import android.content.SharedPreferences;
import android.graphics.Color;
import android.graphics.Typeface;
import android.os.Bundle;
import android.view.Gravity;
import android.widget.Button;
import android.widget.EditText;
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
import org.json.JSONException;
import org.json.JSONObject;

import java.text.SimpleDateFormat;
import java.util.Calendar;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;

public class SetMovieInfo extends AppCompatActivity {

    EditText etMovieName, etCineplexName;
    Button btnSelectMovieDate, btnSelectMovieTime, btnSaveMovieInfo;
    LinearLayout llUserMoviesContainer;

    String selectedDate = "";
    String selectedTime = "";
    String userPhone = "";

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_set_movie_info);

        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main), (v, insets) -> {
            Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom);
            return insets;
        });

        etMovieName = findViewById(R.id.etMovieName);
        etCineplexName = findViewById(R.id.etCineplexName);
        btnSelectMovieDate = findViewById(R.id.btnSelectMovieDate);
        btnSelectMovieTime = findViewById(R.id.btnSelectMovieTime);
        btnSaveMovieInfo = findViewById(R.id.btnSaveMovieInfo);
        llUserMoviesContainer = findViewById(R.id.llUserMoviesContainer);

        SharedPreferences sharedPreferences = getSharedPreferences("UserPrefs", MODE_PRIVATE);
        userPhone = sharedPreferences.getString("logged_phone", "");

        // তারিখ সিলেক্ট করার ডায়ালগ
        btnSelectMovieDate.setOnClickListener(v -> {
            Calendar calendar = Calendar.getInstance();
            DatePickerDialog datePickerDialog = new DatePickerDialog(SetMovieInfo.this,
                    (view, year, month, dayOfMonth) -> {
                        Calendar chosenDate = Calendar.getInstance();
                        chosenDate.set(year, month, dayOfMonth);
                        SimpleDateFormat sdf = new SimpleDateFormat("dd MMM yyyy", Locale.ENGLISH);
                        selectedDate = sdf.format(chosenDate.getTime());
                        btnSelectMovieDate.setText("📅 " + selectedDate);
                    },
                    calendar.get(Calendar.YEAR),
                    calendar.get(Calendar.MONTH),
                    calendar.get(Calendar.DAY_OF_MONTH));
            datePickerDialog.getDatePicker().setMinDate(System.currentTimeMillis() - 1000);
            datePickerDialog.show();
        });

        // সময় সিলেক্ট করার ডায়ালগ
        btnSelectMovieTime.setOnClickListener(v -> {
            Calendar calendar = Calendar.getInstance();
            int hour = calendar.get(Calendar.HOUR_OF_DAY);
            int minute = calendar.get(Calendar.MINUTE);

            TimePickerDialog timePickerDialog = new TimePickerDialog(SetMovieInfo.this,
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
                        btnSelectMovieTime.setText("⏰ " + selectedTime);
                    }, hour, minute, false);
            timePickerDialog.show();
        });

        // সেভ বাটনে ক্লিক
        btnSaveMovieInfo.setOnClickListener(v -> saveMovieSchedule());

        // পেজ ওপেন হলেই আগে সেভ করা মুভিগুলো লোড করা
        if (!userPhone.isEmpty()) {
            loadUserScheduledMovies();
        }
    }

    private void saveMovieSchedule() {
        String movieName = etMovieName.getText().toString().trim();
        String cineplex = etCineplexName.getText().toString().trim();

        if (movieName.isEmpty() || selectedDate.isEmpty() || selectedTime.isEmpty()) {
            Toast.makeText(this, "Please enter movie name, date, and time!", Toast.LENGTH_LONG).show();
            return;
        }

        String url = "http://192.168.43.205/ride_matching/save_movie.php";

        StringRequest stringRequest = new StringRequest(Request.Method.POST, url,
                response -> {
                    try {
                        JSONObject jsonObject = new JSONObject(response);
                        Toast.makeText(SetMovieInfo.this, jsonObject.getString("message"), Toast.LENGTH_SHORT).show();

                        if (jsonObject.getString("status").equals("success")) {
                            etMovieName.setText("");
                            etCineplexName.setText("");
                            selectedDate = "";
                            selectedTime = "";
                            btnSelectMovieDate.setText("📅 Select Date (e.g. 22 Nov 2026)");
                            btnSelectMovieTime.setText("⏰ Select Time (e.g. 07:30 PM)");

                            loadUserScheduledMovies();
                        }
                    } catch (JSONException e) {
                        e.printStackTrace();
                        Toast.makeText(SetMovieInfo.this, "Parsing Error: " + response, Toast.LENGTH_SHORT).show();
                    }
                },
                error -> Toast.makeText(SetMovieInfo.this, "Connection Error: " + error.getMessage(), Toast.LENGTH_SHORT).show()) {
            @Override
            protected Map<String, String> getParams() {
                Map<String, String> params = new HashMap<>();
                params.put("phone", userPhone);
                params.put("movie_name", movieName);
                params.put("movie_date", selectedDate);
                params.put("movie_time", selectedTime);
                params.put("cineplex", cineplex);
                return params;
            }
        };

        RequestQueue requestQueue = Volley.newRequestQueue(this);
        requestQueue.add(stringRequest);
    }

    private void loadUserScheduledMovies() {
        String url = "http://192.168.43.205/ride_matching/get_user_movies.php";

        StringRequest stringRequest = new StringRequest(Request.Method.POST, url,
                response -> {
                    llUserMoviesContainer.removeAllViews();
                    try {
                        JSONObject jsonObject = new JSONObject(response);
                        String status = jsonObject.getString("status");

                        if (status.equals("success")) {
                            JSONArray dataArray = jsonObject.getJSONArray("data");
                            for (int i = 0; i < dataArray.length(); i++) {
                                JSONObject movieObj = dataArray.getJSONObject(i);
                                int scheduleId = movieObj.getInt("id");
                                String name = movieObj.getString("movie_name");
                                String date = movieObj.getString("movie_date");
                                String time = movieObj.getString("movie_time");
                                String cineplex = movieObj.optString("cineplex", "");

                                addMovieCardToUI(scheduleId, name, date, time, cineplex);
                            }
                        } else {
                            TextView tvEmpty = new TextView(SetMovieInfo.this);
                            tvEmpty.setText("No movies scheduled yet.");
                            tvEmpty.setTextColor(Color.GRAY);
                            tvEmpty.setPadding(8, 8, 8, 8);
                            llUserMoviesContainer.addView(tvEmpty);
                        }
                    } catch (JSONException e) {
                        e.printStackTrace();
                    }
                },
                error -> Toast.makeText(SetMovieInfo.this, "Failed to load movie schedules", Toast.LENGTH_SHORT).show()) {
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

    private void addMovieCardToUI(int scheduleId, String movieName, String date, String time, String cineplex) {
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

        LinearLayout mainRow = new LinearLayout(this);
        mainRow.setOrientation(LinearLayout.HORIZONTAL);
        mainRow.setGravity(Gravity.CENTER_VERTICAL);
        mainRow.setPadding(32, 24, 24, 24);

        LinearLayout infoLayout = new LinearLayout(this);
        infoLayout.setOrientation(LinearLayout.VERTICAL);
        LinearLayout.LayoutParams infoParams = new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f);
        infoLayout.setLayoutParams(infoParams);

        TextView tvTitle = new TextView(this);
        tvTitle.setText("🎬 " + movieName);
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

        if (!cineplex.isEmpty()) {
            TextView tvCineplex = new TextView(this);
            tvCineplex.setText("🍿 Cineplex: " + cineplex);
            tvCineplex.setTextSize(14f);
            tvCineplex.setTextColor(Color.parseColor("#424242"));
            infoLayout.addView(tvCineplex);
        }

        // ডানপাশের ডিলিট বাটন
        TextView btnDelete = new TextView(this);
        btnDelete.setText("🗑️");
        btnDelete.setTextSize(20f);
        btnDelete.setPadding(20, 16, 20, 16);
        btnDelete.setOnClickListener(v -> {
            new AlertDialog.Builder(SetMovieInfo.this)
                    .setTitle("Delete Movie Schedule")
                    .setMessage("Are you sure you want to remove '" + movieName + "'?")
                    .setPositiveButton("Yes, Delete", (dialog, which) -> deleteMovieSchedule(scheduleId))
                    .setNegativeButton("Cancel", null)
                    .show();
        });

        mainRow.addView(infoLayout);
        mainRow.addView(btnDelete);

        cardView.addView(mainRow);
        llUserMoviesContainer.addView(cardView);
    }

    private void deleteMovieSchedule(int scheduleId) {
        String url = "http://192.168.43.205/ride_matching/delete_movie.php";

        StringRequest stringRequest = new StringRequest(Request.Method.POST, url,
                response -> {
                    try {
                        JSONObject jsonObject = new JSONObject(response);
                        Toast.makeText(SetMovieInfo.this, jsonObject.getString("message"), Toast.LENGTH_SHORT).show();
                        if (jsonObject.getString("status").equals("success")) {
                            loadUserScheduledMovies();
                        }
                    } catch (JSONException e) {
                        e.printStackTrace();
                    }
                },
                error -> Toast.makeText(SetMovieInfo.this, "Connection Error!", Toast.LENGTH_SHORT).show()) {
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