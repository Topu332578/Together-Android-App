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

public class RidePartnerHome extends AppCompatActivity {

    LinearLayout Routes;
    LinearLayout partner;
    LinearLayout partnernow;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_ride_partner_home);
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main), (v, insets) -> {
            Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom);
            return insets;
        });

        Routes = findViewById(R.id.Routes);
        partner = findViewById(R.id.partner);
        partnernow = findViewById(R.id.partnernow);

        Routes.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                Intent Routes = new Intent(RidePartnerHome.this, NewRoots.class);
                startActivity(Routes);
            }
        });

        partner.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                Intent partner = new Intent(RidePartnerHome.this, RidePartner.class);
                startActivity(partner);
            }
        });

        // Need Ride Partner Now? বাটনে ক্লিক
        partnernow.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                Intent intent = new Intent(RidePartnerHome.this, InstantRideActivity.class);
                startActivity(intent);
            }
        });
    }
}