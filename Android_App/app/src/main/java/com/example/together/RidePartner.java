package com.example.together;

import android.app.TimePickerDialog;
import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.AdapterView;
import android.widget.BaseAdapter;
import android.widget.Button;
import android.widget.CheckBox;
import android.widget.EditText;
import android.widget.ListView;
import android.widget.TextView;
import android.widget.TimePicker;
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

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.Calendar;
import java.util.HashMap;
import java.util.Map;

public class RidePartner extends AppCompatActivity {

    EditText etSearchLocation, etSearchDestination;
    Button btnSearchTime, btnFindPartner;
    CheckBox cbSearchSaturday, cbSearchSunday, cbSearchMonday, cbSearchTuesday, cbSearchWednesday, cbSearchThursday, cbSearchFriday;
    ListView lvPartners;

    String selectedTime = "";
    String myPhone = "";
    ArrayList<JSONObject> partnerDataList;
    PartnerAdapter adapter;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_ride_partner);

        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main), (v, insets) -> {
            Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom);
            return insets;
        });

        etSearchLocation = findViewById(R.id.etSearchLocation);
        etSearchDestination = findViewById(R.id.etSearchDestination);
        btnSearchTime = findViewById(R.id.btnSearchTime);
        btnFindPartner = findViewById(R.id.btnFindPartner);
        lvPartners = findViewById(R.id.lvPartners);

        cbSearchSaturday = findViewById(R.id.cbSearchSaturday);
        cbSearchSunday = findViewById(R.id.cbSearchSunday);
        cbSearchMonday = findViewById(R.id.cbSearchMonday);
        cbSearchTuesday = findViewById(R.id.cbSearchTuesday);
        cbSearchWednesday = findViewById(R.id.cbSearchWednesday);
        cbSearchThursday = findViewById(R.id.cbSearchThursday);
        cbSearchFriday = findViewById(R.id.cbSearchFriday);

        // নিজের ফোন নম্বর সংগ্রহ করা যাতে সার্চ রেজাল্টে নিজেকে না দেখায়
        SharedPreferences sharedPreferences = getSharedPreferences("UserPrefs", MODE_PRIVATE);
        myPhone = sharedPreferences.getString("logged_phone", "");

        partnerDataList = new ArrayList<>();
        adapter = new PartnerAdapter();
        lvPartners.setAdapter(adapter);

        // কার্ডে ক্লিক করলে প্রোফাইল পেজে যাওয়া
        lvPartners.setOnItemClickListener(new AdapterView.OnItemClickListener() {
            @Override
            public void onItemClick(AdapterView<?> parent, View view, int position, long id) {
                try {
                    JSONObject clickedPartner = partnerDataList.get(position);
                    String partnerPhone = clickedPartner.getString("phone");

                    Intent intent = new Intent(RidePartner.this, Profile.class);
                    intent.putExtra("target_phone", partnerPhone);
                    startActivity(intent);
                } catch (JSONException e) {
                    e.printStackTrace();
                    Toast.makeText(RidePartner.this, "Error loading partner info!", Toast.LENGTH_SHORT).show();
                }
            }
        });

        // টাইম পিকার ডায়ালগ
        btnSearchTime.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                Calendar calendar = Calendar.getInstance();
                int hour = calendar.get(Calendar.HOUR_OF_DAY);
                int minute = calendar.get(Calendar.MINUTE);

                TimePickerDialog timePickerDialog = new TimePickerDialog(RidePartner.this, new TimePickerDialog.OnTimeSetListener() {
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
                        btnSearchTime.setText("⏰ " + selectedTime);
                    }
                }, hour, minute, false);

                timePickerDialog.show();
            }
        });

        // Find Ride Partner বাটনে ক্লিক
        btnFindPartner.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                String currentLoc = etSearchLocation.getText().toString().trim();
                String destination = etSearchDestination.getText().toString().trim();

                StringBuilder selectedDays = new StringBuilder();
                if (cbSearchSaturday.isChecked()) selectedDays.append("Saturday,");
                if (cbSearchSunday.isChecked()) selectedDays.append("Sunday,");
                if (cbSearchMonday.isChecked()) selectedDays.append("Monday,");
                if (cbSearchTuesday.isChecked()) selectedDays.append("Tuesday,");
                if (cbSearchWednesday.isChecked()) selectedDays.append("Wednesday,");
                if (cbSearchThursday.isChecked()) selectedDays.append("Thursday,");
                if (cbSearchFriday.isChecked()) selectedDays.append("Friday,");

                if (currentLoc.isEmpty() || destination.isEmpty() || selectedTime.isEmpty() || selectedDays.length() == 0) {
                    Toast.makeText(RidePartner.this, "Please fill all fields, select time and days!", Toast.LENGTH_LONG).show();
                    return;
                }

                String daysStr = selectedDays.toString();
                if (daysStr.endsWith(",")) {
                    daysStr = daysStr.substring(0, daysStr.length() - 1);
                }

                findPartnersFromServer(currentLoc, destination, selectedTime, daysStr);
            }
        });
    }

    private void findPartnersFromServer(String currentLoc, String destination, String time, String days) {
        String url = "http://192.168.43.205/ride_matching/find_partner.php";

        StringRequest stringRequest = new StringRequest(Request.Method.POST, url,
                new Response.Listener<String>() {
                    @Override
                    public void onResponse(String response) {
                        partnerDataList.clear();

                        try {
                            JSONObject jsonObject = new JSONObject(response);
                            String status = jsonObject.getString("status");

                            if (status.equals("success")) {
                                JSONArray dataArray = jsonObject.getJSONArray("data");

                                for (int i = 0; i < dataArray.length(); i++) {
                                    partnerDataList.add(dataArray.getJSONObject(i));
                                }
                                adapter.notifyDataSetChanged();
                            } else {
                                adapter.notifyDataSetChanged();
                                Toast.makeText(RidePartner.this, jsonObject.getString("message"), Toast.LENGTH_LONG).show();
                            }
                        } catch (JSONException e) {
                            e.printStackTrace();
                            Toast.makeText(RidePartner.this, "Parsing Error: " + response, Toast.LENGTH_SHORT).show();
                        }
                    }
                },
                new Response.ErrorListener() {
                    @Override
                    public void onErrorResponse(VolleyError error) {
                        Toast.makeText(RidePartner.this, "Connection Error: " + error.getMessage(), Toast.LENGTH_SHORT).show();
                    }
                }) {
            @Override
            protected Map<String, String> getParams() {
                Map<String, String> params = new HashMap<>();
                params.put("my_phone", myPhone);
                params.put("current_location", currentLoc);
                params.put("destination", destination);
                params.put("travel_time", time);
                params.put("search_days", days);
                return params;
            }
        };

        RequestQueue requestQueue = Volley.newRequestQueue(this);
        requestQueue.add(stringRequest);
    }

    // কাস্টম কার্ড অ্যাডাপ্টার ক্লাস
    private class PartnerAdapter extends BaseAdapter {

        @Override
        public int getCount() {
            return partnerDataList.size();
        }

        @Override
        public Object getItem(int position) {
            return partnerDataList.get(position);
        }

        @Override
        public long getItemId(int position) {
            return position;
        }

        @Override
        public View getView(int position, View convertView, ViewGroup parent) {
            if (convertView == null) {
                convertView = LayoutInflater.from(RidePartner.this).inflate(R.layout.item_partner, parent, false);
            }

            TextView tvName = convertView.findViewById(R.id.tvItemName);
            TextView tvMatchPercent = convertView.findViewById(R.id.tvItemMatchPercent);
            TextView tvBlood = convertView.findViewById(R.id.tvItemBlood);
            TextView tvPhone = convertView.findViewById(R.id.tvItemPhone);
            TextView tvRoute = convertView.findViewById(R.id.tvItemRoute);
            TextView tvDays = convertView.findViewById(R.id.tvItemDays);

            try {
                JSONObject partner = partnerDataList.get(position);
                String fullName = partner.getString("first_name") + " " + partner.getString("last_name");
                String blood = partner.getString("blood_group");
                String phone = partner.getString("phone");
                String route = partner.getString("current_location") + " ➔ " + partner.getString("destination") + " • ⏰ " + partner.getString("travel_time");
                String days = partner.getString("days");
                int matchPercent = partner.optInt("match_percentage", 100);

                tvName.setText("👤 " + fullName);
                tvMatchPercent.setText("⭐ " + matchPercent + "% Match");
                tvBlood.setText("🩸 " + blood);
                tvPhone.setText("📞 " + phone);
                tvRoute.setText("🛣️ " + route);
                tvDays.setText("📅 " + days);

            } catch (JSONException e) {
                e.printStackTrace();
            }

            return convertView;
        }
    }
}