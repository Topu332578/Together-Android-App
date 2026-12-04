package com.example.together;

import android.content.Intent;
import android.content.SharedPreferences;
import android.graphics.Bitmap;
import android.net.Uri;
import android.os.Bundle;
import android.provider.MediaStore;
import android.util.Base64;
import android.view.View;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.Spinner;
import android.widget.Toast;

import androidx.activity.EdgeToEdge;
import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

import com.android.volley.Request;
import com.android.volley.RequestQueue;
import com.android.volley.toolbox.StringRequest;
import com.android.volley.toolbox.Volley;

import org.json.JSONException;
import org.json.JSONObject;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.util.HashMap;
import java.util.Map;

public class EditProfile extends AppCompatActivity {

    EditText etEditFirstName, etEditLastName;
    Spinner spEditBloodGroup;
    Button btnChangeStudentId, btnChangeNid, btnSaveProfile;
    ImageView ivPreviewStudentId, ivPreviewNid;

    String newStudentIdBase64 = "", newNidBase64 = "";
    String activeSelection = "";
    ActivityResultLauncher<Intent> imagePickerLauncher;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_edit_profile);

        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main), (v, insets) -> {
            Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom);
            return insets;
        });

        etEditFirstName = findViewById(R.id.etEditFirstName);
        etEditLastName = findViewById(R.id.etEditLastName);
        spEditBloodGroup = findViewById(R.id.spEditBloodGroup);
        btnChangeStudentId = findViewById(R.id.btnChangeStudentId);
        btnChangeNid = findViewById(R.id.btnChangeNid);
        btnSaveProfile = findViewById(R.id.btnSaveProfile);
        ivPreviewStudentId = findViewById(R.id.ivPreviewStudentId);
        ivPreviewNid = findViewById(R.id.ivPreviewNid);

        // Blood Group Spinner সেটআপ
        String[] bloodGroups = {"A+", "A-", "B+", "B-", "O+", "O-", "AB+", "AB-"};
        ArrayAdapter<String> adapter = new ArrayAdapter<>(this, android.R.layout.simple_spinner_dropdown_item, bloodGroups);
        spEditBloodGroup.setAdapter(adapter);

        // গ্যালারি থেকে ছবি নেওয়ার লঞ্চার
        imagePickerLauncher = registerForActivityResult(
                new ActivityResultContracts.StartActivityForResult(),
                result -> {
                    if (result.getResultCode() == RESULT_OK && result.getData() != null) {
                        Uri imageUri = result.getData().getData();
                        try {
                            Bitmap bitmap = MediaStore.Images.Media.getBitmap(this.getContentResolver(), imageUri);
                            if (activeSelection.equals("student")) {
                                ivPreviewStudentId.setVisibility(View.VISIBLE);
                                ivPreviewStudentId.setImageBitmap(bitmap);
                                newStudentIdBase64 = bitmapToString(bitmap);
                            } else if (activeSelection.equals("nid")) {
                                ivPreviewNid.setVisibility(View.VISIBLE);
                                ivPreviewNid.setImageBitmap(bitmap);
                                newNidBase64 = bitmapToString(bitmap);
                            }
                        } catch (IOException e) {
                            e.printStackTrace();
                        }
                    }
                }
        );

        btnChangeStudentId.setOnClickListener(v -> {
            activeSelection = "student";
            Intent intent = new Intent(Intent.ACTION_PICK, MediaStore.Images.Media.EXTERNAL_CONTENT_URI);
            imagePickerLauncher.launch(intent);
        });

        btnChangeNid.setOnClickListener(v -> {
            activeSelection = "nid";
            Intent intent = new Intent(Intent.ACTION_PICK, MediaStore.Images.Media.EXTERNAL_CONTENT_URI);
            imagePickerLauncher.launch(intent);
        });

        btnSaveProfile.setOnClickListener(v -> updateProfileOnServer());
    }

    private String bitmapToString(Bitmap bitmap) {
        int maxDimension = 1000;
        int width = bitmap.getWidth();
        int height = bitmap.getHeight();
        if (width > maxDimension || height > maxDimension) {
            float ratio = Math.min((float) maxDimension / width, (float) maxDimension / height);
            int newWidth = Math.round(width * ratio);
            int newHeight = Math.round(height * ratio);
            bitmap = Bitmap.createScaledBitmap(bitmap, newWidth, newHeight, true);
        }

        ByteArrayOutputStream byteArrayOutputStream = new ByteArrayOutputStream();
        bitmap.compress(Bitmap.CompressFormat.JPEG, 65, byteArrayOutputStream);
        byte[] imageBytes = byteArrayOutputStream.toByteArray();
        return Base64.encodeToString(imageBytes, Base64.DEFAULT);
    }

    private void updateProfileOnServer() {
        String firstName = etEditFirstName.getText().toString().trim();
        String lastName = etEditLastName.getText().toString().trim();
        String bloodGroup = spEditBloodGroup.getSelectedItem().toString();

        if (firstName.isEmpty() || lastName.isEmpty()) {
            Toast.makeText(this, "First Name and Last Name are required!", Toast.LENGTH_SHORT).show();
            return;
        }

        SharedPreferences sharedPreferences = getSharedPreferences("UserPrefs", MODE_PRIVATE);
        String phone = sharedPreferences.getString("logged_phone", "");

        String url = "http://192.168.43.205/ride_matching/update_profile.php";

        StringRequest stringRequest = new StringRequest(Request.Method.POST, url,
                response -> {
                    try {
                        JSONObject jsonObject = new JSONObject(response);
                        Toast.makeText(EditProfile.this, jsonObject.getString("message"), Toast.LENGTH_LONG).show();
                        if (jsonObject.getString("status").equals("success")) {
                            finish(); // সেভ হয়ে গেলে আগের প্রোফাইল পেজে ফিরে যাবে
                        }
                    } catch (JSONException e) {
                        e.printStackTrace();
                        Toast.makeText(EditProfile.this, "Parsing Error: " + response, Toast.LENGTH_SHORT).show();
                    }
                },
                error -> Toast.makeText(EditProfile.this, "Connection Error: " + error.getMessage(), Toast.LENGTH_SHORT).show()) {
            @Override
            protected Map<String, String> getParams() {
                Map<String, String> params = new HashMap<>();
                params.put("phone", phone);
                params.put("first_name", firstName);
                params.put("last_name", lastName);
                params.put("blood_group", bloodGroup);
                params.put("student_id_image", newStudentIdBase64);
                params.put("nid_image", newNidBase64);
                return params;
            }
        };

        RequestQueue requestQueue = Volley.newRequestQueue(this);
        requestQueue.add(stringRequest);
    }
}