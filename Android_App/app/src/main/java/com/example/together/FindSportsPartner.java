package com.example.together;

import android.app.DatePickerDialog;
import android.app.TimePickerDialog;
import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.AdapterView;
import android.widget.ArrayAdapter;
import android.widget.BaseAdapter;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ListView;
import android.widget.Spinner;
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

public class FindSportsPartner extends AppCompatActivity {

    Spinner spSearchSportName;
    EditText etSearchCustomSport, etSearchStadium;
    Button btnSearchSportDate, btnSearchSportTime, btnSearchSportsPartner;
    ListView lvSportsPartners;

    String selectedDate = "";
    String selectedTime = "";
    String myPhone = "";

    ArrayList<JSONObject> partnerList;
    SportsPartnerAdapter adapter;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_find_sports_partner);

        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main), (v, insets) -> {
            Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom);
            return insets;
        });

        spSearchSportName = findViewById(R.id.spSearchSportName);
        etSearchCustomSport = findViewById(R.id.etSearchCustomSport);
        etSearchStadium = findViewById(R.id.etSearchStadium);
        btnSearchSportDate = findViewById(R.id.btnSearchSportDate);
        btnSearchSportTime = findViewById(R.id.btnSearchSportTime);
        btnSearchSportsPartner = findViewById(R.id.btnSearchSportsPartner);
        lvSportsPartners = findViewById(R.id.lvSportsPartners);

        SharedPreferences sharedPreferences = getSharedPreferences("UserPrefs", MODE_PRIVATE);
        myPhone = sharedPreferences.getString("logged_phone", "");

        // Spinner সেটআপ
        String[] sportsList = {"Cricket", "Football", "Badminton", "Basketball", "Table Tennis", "Chess", "Volleyball", "Other"};
        ArrayAdapter<String> sportAdapter = new ArrayAdapter<>(this, android.R.layout.simple_spinner_dropdown_item, sportsList);
        spSearchSportName.setAdapter(sportAdapter);

        spSearchSportName.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            @Override
            public void onItemSelected(AdapterView<?> parent, View view, int position, long id) {
                if (sportsList[position].equals("Other")) {
                    etSearchCustomSport.setVisibility(View.VISIBLE);
                } else {
                    etSearchCustomSport.setVisibility(View.GONE);
                }
            }

            @Override
            public void onNothingSelected(AdapterView<?> parent) { }
        });

        // Date Picker (Mandatory)
        btnSearchSportDate.setOnClickListener(v -> {
            Calendar calendar = Calendar.getInstance();
            DatePickerDialog datePickerDialog = new DatePickerDialog(FindSportsPartner.this,
                    (view, year, month, dayOfMonth) -> {
                        Calendar chosenDate = Calendar.getInstance();
                        chosenDate.set(year, month, dayOfMonth);
                        SimpleDateFormat sdf = new SimpleDateFormat("dd MMM yyyy", Locale.ENGLISH);
                        selectedDate = sdf.format(chosenDate.getTime());
                        btnSearchSportDate.setText("📅 " + selectedDate);
                    },
                    calendar.get(Calendar.YEAR),
                    calendar.get(Calendar.MONTH),
                    calendar.get(Calendar.DAY_OF_MONTH));
            datePickerDialog.getDatePicker().setMinDate(System.currentTimeMillis() - 1000);
            datePickerDialog.show();
        });

        // Time Picker (Optional)
        btnSearchSportTime.setOnClickListener(v -> {
            Calendar calendar = Calendar.getInstance();
            int hour = calendar.get(Calendar.HOUR_OF_DAY);
            int minute = calendar.get(Calendar.MINUTE);

            TimePickerDialog timePickerDialog = new TimePickerDialog(FindSportsPartner.this,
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
                        btnSearchSportTime.setText("⏰ " + selectedTime);
                    }, hour, minute, false);
            timePickerDialog.show();
        });

        // ListView ও কাস্টম অ্যাডাপ্টার সেটআপ
        partnerList = new ArrayList<>();
        adapter = new SportsPartnerAdapter();
        lvSportsPartners.setAdapter(adapter);

        // কার্ডে ক্লিক করলে ওই পার্টনারের Profile পেজ ওপেন হবে
        lvSportsPartners.setOnItemClickListener((parent, view, position, id) -> {
            try {
                JSONObject clickedPartner = partnerList.get(position);
                String partnerPhone = clickedPartner.getString("phone");

                Intent intent = new Intent(FindSportsPartner.this, Profile.class);
                intent.putExtra("target_phone", partnerPhone);
                startActivity(intent);
            } catch (JSONException e) {
                e.printStackTrace();
                Toast.makeText(FindSportsPartner.this, "Error opening profile!", Toast.LENGTH_SHORT).show();
            }
        });

        // Search বাটনে ক্লিক
        btnSearchSportsPartner.setOnClickListener(v -> {
            String sportName = spSearchSportName.getSelectedItem().toString();
            if (sportName.equals("Other")) {
                sportName = etSearchCustomSport.getText().toString().trim();
            }
            String stadium = etSearchStadium.getText().toString().trim();

            if (sportName.isEmpty() || selectedDate.isEmpty()) {
                Toast.makeText(this, "Please select Sport Name and Date!", Toast.LENGTH_LONG).show();
                return;
            }

            searchPartnersFromServer(sportName, selectedDate, selectedTime, stadium);
        });
    }

    private void searchPartnersFromServer(String sportName, String date, String time, String stadium) {
        String url = "http://192.168.43.205/ride_matching/find_sports_partner.php";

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
                            Toast.makeText(FindSportsPartner.this, jsonObject.getString("message"), Toast.LENGTH_LONG).show();
                        }
                    } catch (JSONException e) {
                        e.printStackTrace();
                        Toast.makeText(FindSportsPartner.this, "Parsing Error: " + response, Toast.LENGTH_SHORT).show();
                    }
                },
                error -> Toast.makeText(FindSportsPartner.this, "Connection Error: " + error.getMessage(), Toast.LENGTH_SHORT).show()) {
            @Override
            protected Map<String, String> getParams() {
                Map<String, String> params = new HashMap<>();
                params.put("my_phone", myPhone);
                params.put("sport_name", sportName);
                params.put("sport_date", date);
                params.put("sport_time", time);
                params.put("stadium", stadium);
                return params;
            }
        };

        RequestQueue requestQueue = Volley.newRequestQueue(this);
        requestQueue.add(stringRequest);
    }

    // কাস্টম কার্ড অ্যাডাপ্টার
    private class SportsPartnerAdapter extends BaseAdapter {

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
                convertView = LayoutInflater.from(FindSportsPartner.this).inflate(R.layout.item_sport_partner, parent, false);
            }

            TextView tvName = convertView.findViewById(R.id.tvSportPartnerName);
            TextView tvMatchBadge = convertView.findViewById(R.id.tvMatchBadge);
            TextView tvBlood = convertView.findViewById(R.id.tvSportPartnerBlood);
            TextView tvPhone = convertView.findViewById(R.id.tvSportPartnerPhone);
            TextView tvSchedule = convertView.findViewById(R.id.tvSportPartnerSchedule);
            TextView tvStadium = convertView.findViewById(R.id.tvSportPartnerStadium);

            try {
                JSONObject partner = partnerList.get(position);
                String fullName = partner.getString("first_name") + " " + partner.getString("last_name");
                String blood = partner.getString("blood_group");
                String phone = partner.getString("phone");
                String sportName = partner.getString("sport_name");
                String date = partner.getString("sport_date");
                String time = partner.getString("sport_time");
                String stadium = partner.optString("stadium", "");
                int matchScore = partner.getInt("match_score");

                tvName.setText("👤 " + fullName);
                tvMatchBadge.setText("⭐ " + matchScore + "/4 Match");
                tvBlood.setText("🩸 " + blood);
                tvPhone.setText("📞 " + phone);
                tvSchedule.setText("🏆 " + sportName + " • 📅 " + date + " • ⏰ " + time);

                if (!stadium.isEmpty()) {
                    tvStadium.setVisibility(View.VISIBLE);
                    tvStadium.setText("🏟️ Location: " + stadium);
                } else {
                    tvStadium.setVisibility(View.GONE);
                }

            } catch (JSONException e) {
                e.printStackTrace();
            }

            return convertView;
        }
    }
}