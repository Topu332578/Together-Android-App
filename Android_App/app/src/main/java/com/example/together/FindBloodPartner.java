package com.example.together;

import android.content.Intent;
import android.content.SharedPreferences;
import android.graphics.Color;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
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

import java.util.ArrayList;
import java.util.HashMap;
import java.util.Map;

public class FindBloodPartner extends AppCompatActivity {

    Spinner spSearchBloodGroup;
    EditText etSearchDonorDistrict, etSearchDonorArea;
    Button btnSearchBloodDonor;
    ListView lvBloodDonors;

    String myPhone = "";
    ArrayList<JSONObject> donorList;
    BloodDonorAdapter adapter;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_find_blood_partner);

        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main), (v, insets) -> {
            Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom);
            return insets;
        });

        spSearchBloodGroup = findViewById(R.id.spSearchBloodGroup);
        etSearchDonorDistrict = findViewById(R.id.etSearchDonorDistrict);
        etSearchDonorArea = findViewById(R.id.etSearchDonorArea);
        btnSearchBloodDonor = findViewById(R.id.btnSearchBloodDonor);
        lvBloodDonors = findViewById(R.id.lvBloodDonors);

        SharedPreferences sharedPreferences = getSharedPreferences("UserPrefs", MODE_PRIVATE);
        myPhone = sharedPreferences.getString("logged_phone", "");

        // Blood Group Spinner সেটআপ
        String[] bloodGroups = {"A+", "A-", "B+", "B-", "O+", "O-", "AB+", "AB-"};
        ArrayAdapter<String> bloodAdapter = new ArrayAdapter<>(this, android.R.layout.simple_spinner_dropdown_item, bloodGroups);
        spSearchBloodGroup.setAdapter(bloodAdapter);

        // ListView ও কাস্টম অ্যাডাপ্টার সেটআপ
        donorList = new ArrayList<>();
        adapter = new BloodDonorAdapter();
        lvBloodDonors.setAdapter(adapter);

        // কার্ডে ক্লিক করলে ডোনারের Profile পেজ ওপেন হবে (যেখানে Call ও WhatsApp বাটন আছে)
        lvBloodDonors.setOnItemClickListener((parent, view, position, id) -> {
            try {
                JSONObject clickedDonor = donorList.get(position);
                String donorPhone = clickedDonor.getString("phone");

                Intent intent = new Intent(FindBloodPartner.this, Profile.class);
                intent.putExtra("target_phone", donorPhone);
                startActivity(intent);
            } catch (JSONException e) {
                e.printStackTrace();
                Toast.makeText(FindBloodPartner.this, "Error opening donor profile!", Toast.LENGTH_SHORT).show();
            }
        });

        // Search বাটনে ক্লিক
        btnSearchBloodDonor.setOnClickListener(v -> {
            String bloodGroup = spSearchBloodGroup.getSelectedItem().toString();
            String district = etSearchDonorDistrict.getText().toString().trim();
            String area = etSearchDonorArea.getText().toString().trim();

            searchBloodDonorsFromServer(bloodGroup, district, area);
        });
    }

    private void searchBloodDonorsFromServer(String bloodGroup, String district, String area) {
        String url = "http://192.168.43.205/ride_matching/find_blood_donor.php";

        StringRequest stringRequest = new StringRequest(Request.Method.POST, url,
                response -> {
                    donorList.clear();
                    try {
                        JSONObject jsonObject = new JSONObject(response);
                        String status = jsonObject.getString("status");

                        if (status.equals("success")) {
                            JSONArray dataArray = jsonObject.getJSONArray("data");
                            for (int i = 0; i < dataArray.length(); i++) {
                                donorList.add(dataArray.getJSONObject(i));
                            }
                            adapter.notifyDataSetChanged();
                        } else {
                            adapter.notifyDataSetChanged();
                            Toast.makeText(FindBloodPartner.this, jsonObject.getString("message"), Toast.LENGTH_LONG).show();
                        }
                    } catch (JSONException e) {
                        e.printStackTrace();
                        Toast.makeText(FindBloodPartner.this, "Parsing Error: " + response, Toast.LENGTH_SHORT).show();
                    }
                },
                error -> Toast.makeText(FindBloodPartner.this, "Connection Error: " + error.getMessage(), Toast.LENGTH_SHORT).show()) {
            @Override
            protected Map<String, String> getParams() {
                Map<String, String> params = new HashMap<>();
                params.put("my_phone", myPhone);
                params.put("blood_group", bloodGroup);
                params.put("district", district);
                params.put("area", area);
                return params;
            }
        };

        RequestQueue requestQueue = Volley.newRequestQueue(this);
        requestQueue.add(stringRequest);
    }

    // কাস্টম কার্ড অ্যাডাপ্টার
    private class BloodDonorAdapter extends BaseAdapter {

        @Override
        public int getCount() {
            return donorList.size();
        }

        @Override
        public Object getItem(int position) {
            return donorList.get(position);
        }

        @Override
        public long getItemId(int position) {
            return position;
        }

        @Override
        public View getView(int position, View convertView, ViewGroup parent) {
            if (convertView == null) {
                convertView = LayoutInflater.from(FindBloodPartner.this).inflate(R.layout.item_blood_donor, parent, false);
            }

            TextView tvName = convertView.findViewById(R.id.tvDonorItemName);
            TextView tvMatchBadge = convertView.findViewById(R.id.tvDonorMatchBadge);
            TextView tvBlood = convertView.findViewById(R.id.tvDonorItemBlood);
            TextView tvPhone = convertView.findViewById(R.id.tvDonorItemPhone);
            TextView tvEligibility = convertView.findViewById(R.id.tvDonorEligibility);
            TextView tvLocation = convertView.findViewById(R.id.tvDonorItemLocation);
            TextView tvLastDate = convertView.findViewById(R.id.tvDonorItemLastDate);

            try {
                JSONObject donor = donorList.get(position);
                String name = donor.getString("donor_name");
                String blood = donor.getString("blood_group");
                String phone = donor.getString("phone");
                String district = donor.getString("district");
                String area = donor.getString("area");
                String lastDonation = donor.getString("last_donation_date");
                int matchScore = donor.getInt("match_score");
                boolean isEligible = donor.getBoolean("is_eligible");
                String eligibilityText = donor.getString("eligibility_text");

                tvName.setText("👤 " + name);
                tvMatchBadge.setText("⭐ " + matchScore + "/3 Match");
                tvBlood.setText("🩸 " + blood);
                tvPhone.setText("📞 " + phone);
                tvLocation.setText("📍 " + area + ", " + district);
                tvLastDate.setText("📅 Last Donation: " + lastDonation);

                if (isEligible) {
                    tvEligibility.setText("✅ " + eligibilityText);
                    tvEligibility.setBackgroundColor(Color.parseColor("#E8F5E9"));
                    tvEligibility.setTextColor(Color.parseColor("#2E7D32"));
                } else {
                    tvEligibility.setText("⏳ " + eligibilityText);
                    tvEligibility.setBackgroundColor(Color.parseColor("#FFF3E0"));
                    tvEligibility.setTextColor(Color.parseColor("#E65100"));
                }

            } catch (JSONException e) {
                e.printStackTrace();
            }

            return convertView;
        }
    }
}