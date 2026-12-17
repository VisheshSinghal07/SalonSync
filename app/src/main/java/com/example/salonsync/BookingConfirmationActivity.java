package com.example.salonsync;

import android.content.Intent;
import android.os.Bundle;
import android.widget.Button;
import android.widget.TextView;
import androidx.appcompat.app.AppCompatActivity;




public class BookingConfirmationActivity extends AppCompatActivity {

    private String salonName, salonAddress, service, time, price;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_booking_confirmation);

        salonName = getIntent().getStringExtra("salon_name");
        salonAddress = getIntent().getStringExtra("salon_address");
        service = getIntent().getStringExtra("service");
        time = getIntent().getStringExtra("time");
        price = getIntent().getStringExtra("price");

        TextView tvService = findViewById(R.id.tvConfirmService);
        TextView tvTime = findViewById(R.id.tvConfirmDateTime);
        TextView tvPrice = findViewById(R.id.tvConfirmPayment);
        TextView tvName = findViewById(R.id.tvSalonName);
        TextView tvAddress = findViewById(R.id.tvSalonAddress);

        if (salonName != null) tvName.setText(salonName);
        if (salonAddress != null) tvAddress.setText(salonAddress);
        if (service != null) tvService.setText(service);
        if (time != null) tvTime.setText(time);
        if (price != null) tvPrice.setText("₹" + price);

        Button btnBackHome = findViewById(R.id.btnBackHome);
        btnBackHome.setOnClickListener(v -> {
            Intent intent = new Intent(this, HomePage.class);
            intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
            startActivity(intent);
        });

        Button btnViewBookings = findViewById(R.id.btnViewBookings);
        btnViewBookings.setOnClickListener(v -> {
            // Home underneath, so Back from My Bookings does not return into the booking steps.
            Intent home = new Intent(this, HomePage.class)
                    .setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
            startActivities(new Intent[]{home, new Intent(this, MyBookingsActivity.class)});
        });
    }
}