package com.example.together;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.LinearLayout;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

public class BloodPartnerHome extends AppCompatActivity {

    LinearLayout SetBloodInfo;
    LinearLayout FindBloodPartner;






    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_blood_partner_home);
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main), (v, insets) -> {
            Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom);
            return insets;
        });


        SetBloodInfo = findViewById(R.id.SetBloodInfo);
        FindBloodPartner = findViewById(R.id.FindBloodPartner);






        SetBloodInfo.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                Intent SetBloodInfo = new Intent(BloodPartnerHome.this,SetBloodInfo.class);
                startActivity(SetBloodInfo);
            }
        });



        FindBloodPartner.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                Intent FindBloodPartner = new Intent(BloodPartnerHome.this,FindBloodPartner.class);
                startActivity(FindBloodPartner);
            }
        });








    }
}