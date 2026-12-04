package com.example.together;

import android.content.Intent;
import android.graphics.Bitmap;
import android.net.Uri;
import android.os.Bundle;
import android.provider.MediaStore;
import android.util.Base64;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.Spinner;
import android.widget.TextView;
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
import com.android.volley.Response;
import com.android.volley.VolleyError;
import com.android.volley.toolbox.StringRequest;
import com.android.volley.toolbox.Volley;

import org.json.JSONException;
import org.json.JSONObject;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.util.HashMap;
import java.util.Map;

public class Register extends AppCompatActivity {

    EditText etFirstName, etLastName, etPhone, etPassword;
    Spinner spBloodGroup;
    ImageView ivStudentId, ivNid;
    TextView tvStudentIdHint, tvNidHint, tvGoLogin;
    Button btnUploadStudentId, btnUploadNid, btnRegister;

    Bitmap studentIdBitmap, nidBitmap;
    String studentIdBase64 = "", nidBase64 = "";
    String activeImageSelection = ""; // ট্র্যাক করার জন্য কোন ছবিটি সিলেক্ট করা হচ্ছে

    ActivityResultLauncher<Intent> imagePickerLauncher;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_register);

        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main), (v, insets) -> {
            Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom);
            return insets;
        });

        // UI কম্পোনেন্টগুলো ইনিশিয়ালাইজ করা
        etFirstName = findViewById(R.id.etFirstName);
        etLastName = findViewById(R.id.etLastName);
        etPhone = findViewById(R.id.etPhone);
        etPassword = findViewById(R.id.etPassword);
        spBloodGroup = findViewById(R.id.spBloodGroup);
        ivStudentId = findViewById(R.id.ivStudentId);
        ivNid = findViewById(R.id.ivNid);
        tvStudentIdHint = findViewById(R.id.tvStudentIdHint);
        tvNidHint = findViewById(R.id.tvNidHint);
        btnUploadStudentId = findViewById(R.id.btnUploadStudentId);
        btnUploadNid = findViewById(R.id.btnUploadNid);
        btnRegister = findViewById(R.id.btnRegister);
        tvGoLogin = findViewById(R.id.tvGoLogin);

        // গ্যালারি থেকে ছবি তোলার জন্য রেজাল্ট লঞ্চার
        imagePickerLauncher = registerForActivityResult(
                new ActivityResultContracts.StartActivityForResult(),
                result -> {
                    if (result.getResultCode() == RESULT_OK && result.getData() != null) {
                        Uri imageUri = result.getData().getData();
                        try {
                            Bitmap bitmap = MediaStore.Images.Media.getBitmap(this.getContentResolver(), imageUri);
                            if (activeImageSelection.equals("student")) {
                                studentIdBitmap = bitmap;
                                ivStudentId.setImageBitmap(bitmap);
                                tvStudentIdHint.setVisibility(View.GONE);
                                studentIdBase64 = bitmapToString(bitmap);
                            } else if (activeImageSelection.equals("nid")) {
                                nidBitmap = bitmap;
                                ivNid.setImageBitmap(bitmap);
                                tvNidHint.setVisibility(View.GONE);
                                nidBase64 = bitmapToString(bitmap);
                            }
                        } catch (IOException e) {
                            e.printStackTrace();
                        }
                    }
                }
        );

        // স্টুডেন্ট আইডি কার্ড আপলোড বাটন ক্লিক
        btnUploadStudentId.setOnClickListener(v -> {
            activeImageSelection = "student";
            openGallery();
        });

        // এনআইডি কার্ড আপলোড বাটন ক্লিক
        btnUploadNid.setOnClickListener(v -> {
            activeImageSelection = "nid";
            openGallery();
        });

        // লগইন পেজে ফিরে যাওয়া
        if (tvGoLogin != null) {
            tvGoLogin.setOnClickListener(v -> finish());
        }

        // রেজিস্টার বাটন ক্লিক
        btnRegister.setOnClickListener(v -> registerUser());
    }

    private void openGallery() {
        Intent intent = new Intent(Intent.ACTION_PICK, MediaStore.Images.Media.EXTERNAL_CONTENT_URI);
        imagePickerLauncher.launch(intent);
    }

    private String bitmapToString(Bitmap bitmap) {
        // কার্ডের লেখা স্পষ্ট রাখার জন্য অনুপাত ঠিক রেখে রিসাইজ করা (সর্বোচ্চ 1000px)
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

    private void registerUser() {
        String firstName = etFirstName.getText().toString().trim();
        String lastName = etLastName.getText().toString().trim();
        String phone = etPhone.getText().toString().trim();
        String password = etPassword.getText().toString().trim();
        String bloodGroup = spBloodGroup.getSelectedItem().toString();

        if (firstName.isEmpty() || lastName.isEmpty() || phone.isEmpty() || password.isEmpty()) {
            Toast.makeText(this, "Please fill all fields", Toast.LENGTH_SHORT).show();
            return;
        }

        String url = "http://192.168.43.205/ride_matching/register.php";

        StringRequest stringRequest = new StringRequest(Request.Method.POST, url,
                new Response.Listener<String>() {
                    @Override
                    public void onResponse(String response) {
                        try {
                            JSONObject jsonObject = new JSONObject(response);
                            String status = jsonObject.getString("status");
                            String message = jsonObject.getString("message");

                            Toast.makeText(Register.this, message, Toast.LENGTH_LONG).show();

                            if (status.equals("success")) {
                                finish();
                            }
                        } catch (JSONException e) {
                            e.printStackTrace();
                            Toast.makeText(Register.this, "Parsing Error: " + response, Toast.LENGTH_SHORT).show();
                        }
                    }
                },
                new Response.ErrorListener() {
                    @Override
                    public void onErrorResponse(VolleyError error) {
                        Toast.makeText(Register.this, "Connection Error: " + error.getMessage(), Toast.LENGTH_SHORT).show();
                    }
                }) {
            @Override
            protected Map<String, String> getParams() {
                Map<String, String> params = new HashMap<>();
                params.put("first_name", firstName);
                params.put("last_name", lastName);
                params.put("phone", phone);
                params.put("password", password);
                params.put("blood_group", bloodGroup);
                params.put("student_id_image", studentIdBase64);
                params.put("nid_image", nidBase64);
                return params;
            }
        };

        RequestQueue requestQueue = Volley.newRequestQueue(this);
        requestQueue.add(stringRequest);
    }
}