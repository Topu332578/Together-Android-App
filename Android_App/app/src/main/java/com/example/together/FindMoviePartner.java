package com.example.together;

import android.app.DatePickerDialog;
import android.app.TimePickerDialog;
import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.BaseAdapter;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ListView;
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
import org.json.JSONException;
import org.json.JSONObject;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;

public class FindMoviePartner extends AppCompatActivity {

    EditText etSearchMovieName, etSearchCineplex;
    Button btnSearchMovieDate, btnSearchMovieTime, btnSearchMoviePartner;
    ListView lvMoviePartners;

    String selectedDate = "";
    String selectedTime = "";
    String myPhone = "";

    ArrayList<JSONObject> partnerList;
    MoviePartnerAdapter adapter;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_find_movie_partner);

        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main), (v, insets) -> {
            Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom);
            return insets;
        });

        etSearchMovieName = findViewById(R.id.etSearchMovieName);
        etSearchCineplex = findViewById(R.id.etSearchCineplex);
        btnSearchMovieDate = findViewById(R.id.btnSearchMovieDate);
        btnSearchMovieTime = findViewById(R.id.btnSearchMovieTime);
        btnSearchMoviePartner = findViewById(R.id.btnSearchMoviePartner);
        lvMoviePartners = findViewById(R.id.lvMoviePartners);

        SharedPreferences sharedPreferences = getSharedPreferences("UserPrefs", MODE_PRIVATE);
        myPhone = sharedPreferences.getString("logged_phone", "");

        // Date Picker (Mandatory)
        btnSearchMovieDate.setOnClickListener(v -> {
            Calendar calendar = Calendar.getInstance();
            DatePickerDialog datePickerDialog = new DatePickerDialog(FindMoviePartner.this,
                    (view, year, month, dayOfMonth) -> {
                        Calendar chosenDate = Calendar.getInstance();
                        chosenDate.set(year, month, dayOfMonth);
                        SimpleDateFormat sdf = new SimpleDateFormat("dd MMM yyyy", Locale.ENGLISH);
                        selectedDate = sdf.format(chosenDate.getTime());
                        btnSearchMovieDate.setText("📅 " + selectedDate);
                    },
                    calendar.get(Calendar.YEAR),
                    calendar.get(Calendar.MONTH),
                    calendar.get(Calendar.DAY_OF_MONTH));
            datePickerDialog.getDatePicker().setMinDate(System.currentTimeMillis() - 1000);
            datePickerDialog.show();
        });

        // Time Picker (Optional)
        btnSearchMovieTime.setOnClickListener(v -> {
            Calendar calendar = Calendar.getInstance();
            int hour = calendar.get(Calendar.HOUR_OF_DAY);
            int minute = calendar.get(Calendar.MINUTE);

            TimePickerDialog timePickerDialog = new TimePickerDialog(FindMoviePartner.this,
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
                        btnSearchMovieTime.setText("⏰ " + selectedTime);
                    }, hour, minute, false);
            timePickerDialog.show();
        });

        // ListView ও কাস্টম অ্যাডাপ্টার সেটআপ
        partnerList = new ArrayList<>();
        adapter = new MoviePartnerAdapter();
        lvMoviePartners.setAdapter(adapter);

        // কার্ডে ক্লিক করলে ওই পার্টনারের Profile পেজ ওপেন হবে (যেখানে Call ও WhatsApp বাটন আছে)
        lvMoviePartners.setOnItemClickListener((parent, view, position, id) -> {
            try {
                JSONObject clickedPartner = partnerList.get(position);
                String partnerPhone = clickedPartner.getString("phone");

                Intent intent = new Intent(FindMoviePartner.this, Profile.class);
                intent.putExtra("target_phone", partnerPhone);
                startActivity(intent);
            } catch (JSONException e) {
                e.printStackTrace();
                Toast.makeText(FindMoviePartner.this, "Error opening profile!", Toast.LENGTH_SHORT).show();
            }
        });

        // Search বাটনে ক্লিক
        btnSearchMoviePartner.setOnClickListener(v -> {
            String movieName = etSearchMovieName.getText().toString().trim();
            String cineplex = etSearchCineplex.getText().toString().trim();

            if (movieName.isEmpty() || selectedDate.isEmpty()) {
                Toast.makeText(this, "Please enter Movie Name and select Date!", Toast.LENGTH_LONG).show();
                return;
            }

            searchMoviePartnersFromServer(movieName, selectedDate, selectedTime, cineplex);
        });
    }

    private void searchMoviePartnersFromServer(String movieName, String date, String time, String cineplex) {
        String url = "http://192.168.43.205/ride_matching/find_movie_partner.php";

        StringRequest stringRequest = new StringRequest(Request.Method.POST, url,
                response -> {
                    partnerList.clear();
                    try {
                        JSONObject jsonObject = new JSONObject(response);
                        String status = jsonObject.getString("status");

                        if (status.equals("success")) {
                            JSONArray dataArray = jsonObject.getJSONArray("data");
                            for (int i = 0; i < dataArray.length(); i++) {
                                partnerList.add(dataArray.getJSONObject(i));
                            }
                            adapter.notifyDataSetChanged();
                        } else {
                            adapter.notifyDataSetChanged();
                            Toast.makeText(FindMoviePartner.this, jsonObject.getString("message"), Toast.LENGTH_LONG).show();
                        }
                    } catch (JSONException e) {
                        e.printStackTrace();
                        Toast.makeText(FindMoviePartner.this, "Parsing Error: " + response, Toast.LENGTH_SHORT).show();
                    }
                },
                error -> Toast.makeText(FindMoviePartner.this, "Connection Error: " + error.getMessage(), Toast.LENGTH_SHORT).show()) {
            @Override
            protected Map<String, String> getParams() {
                Map<String, String> params = new HashMap<>();
                params.put("my_phone", myPhone);
                params.put("movie_name", movieName);
                params.put("movie_date", date);
                params.put("movie_time", time);
                params.put("cineplex", cineplex);
                return params;
            }
        };

        RequestQueue requestQueue = Volley.newRequestQueue(this);
        requestQueue.add(stringRequest);
    }

    // কাস্টম কার্ড অ্যাডাপ্টার
    private class MoviePartnerAdapter extends BaseAdapter {

        @Override
        public int getCount() {
            return partnerList.size();
        }

        @Override
        public Object getItem(int position) {
            return partnerList.get(position);
        }

        @Override
        public long getItemId(int position) {
            return position;
        }

        @Override
        public View getView(int position, View convertView, ViewGroup parent) {
            if (convertView == null) {
                convertView = LayoutInflater.from(FindMoviePartner.this).inflate(R.layout.item_movie_partner, parent, false);
            }

            TextView tvName = convertView.findViewById(R.id.tvMoviePartnerName);
            TextView tvMatchBadge = convertView.findViewById(R.id.tvMovieMatchBadge);
            TextView tvBlood = convertView.findViewById(R.id.tvMoviePartnerBlood);
            TextView tvPhone = convertView.findViewById(R.id.tvMoviePartnerPhone);
            TextView tvSchedule = convertView.findViewById(R.id.tvMoviePartnerSchedule);
            TextView tvCineplex = convertView.findViewById(R.id.tvMoviePartnerCineplex);

            try {
                JSONObject partner = partnerList.get(position);
                String fullName = partner.getString("first_name") + " " + partner.getString("last_name");
                String blood = partner.getString("blood_group");
                String phone = partner.getString("phone");
                String movieName = partner.getString("movie_name");
                String date = partner.getString("movie_date");
                String time = partner.getString("movie_time");
                String cineplex = partner.optString("cineplex", "");
                int matchScore = partner.getInt("match_score");

                tvName.setText("👤 " + fullName);
                tvMatchBadge.setText("⭐ " + matchScore + "/4 Match");
                tvBlood.setText("🩸 " + blood);
                tvPhone.setText("📞 " + phone);
                tvSchedule.setText("🎬 " + movieName + " • 📅 " + date + " • ⏰ " + time);

                if (!cineplex.isEmpty()) {
                    tvCineplex.setVisibility(View.VISIBLE);
                    tvCineplex.setText("🍿 Cineplex: " + cineplex);
                } else {
                    tvCineplex.setVisibility(View.GONE);
                }

            } catch (JSONException e) {
                e.printStackTrace();
            }

            return convertView;
        }
    }
}