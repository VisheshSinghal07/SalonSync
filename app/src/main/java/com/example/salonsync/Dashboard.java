package com.example.salonsync;

import android.content.Intent;
import android.os.Bundle;
import android.util.Log;
import android.widget.TextView;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;

import com.google.firebase.database.DataSnapshot;
import com.google.firebase.database.DatabaseError;
import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.FirebaseDatabase;
import com.google.firebase.database.ValueEventListener;

import java.util.Locale;

public class Dashboard extends AppCompatActivity {

    private TextView tvTodayEarnings, tvTotalBookings, tvActiveHrs, tvAvailableSlots, tvBookedSlots;
    private DatabaseReference bookingsRef, slotsRef, busyRef;
    private int openMinutes, bookedMinutes;
    private static final String TAG = "DashboardDebug";

    private final String openedOn = BookingDates.todayKey();

    @Override
    protected void onResume() {
        super.onResume();
        if (!openedOn.equals(BookingDates.todayKey())) recreate();
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_dashboard);

        tvTodayEarnings = findViewById(R.id.tvTodayEarnings);
        tvTotalBookings = findViewById(R.id.tvTotalBookings);
        tvActiveHrs = findViewById(R.id.tvActiveHrs);
        tvAvailableSlots = findViewById(R.id.tvAvailableSlots);
        tvBookedSlots = findViewById(R.id.tvBookedSlots);

        FirebaseDatabase db = FirebaseDatabase.getInstance(Db.URL);
        bookingsRef = db.getReference("bookings");
        slotsRef = db.getReference("salons").child("LuxeBeautyLounge").child("slots");
        busyRef = db.getReference("salons").child("LuxeBeautyLounge").child("busy");

        loadDashboardData();
        setupNavigation();
    }

    private void loadDashboardData() {
        String todayKey = BookingDates.todayKey();

        // 1. Load Bookings
        bookingsRef.addValueEventListener(new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot snapshot) {
                int totalToday = 0;
                int activeMinutes = 0;
                double earningsToday = 0;
                
                for (DataSnapshot postSnapshot : snapshot.getChildren()) {
                    Booking booking = postSnapshot.getValue(Booking.class);
                    if (booking != null && todayKey.equals(booking.getDate())
                            && !"Cancelled".equalsIgnoreCase(booking.getStatus())) {
                        totalToday++;
                        activeMinutes += booking.getDuration();
                        try {
                            String priceStr = booking.getPrice().replace("₹", "").trim();
                            earningsToday += Double.parseDouble(priceStr);
                        } catch (Exception e) {
                            Log.e(TAG, "Price parse error: " + e.getMessage());
                        }
                    }
                }
                tvTodayEarnings.setText("₹" + (int)earningsToday);
                tvTotalBookings.setText(totalToday + " Bookings");
                tvActiveHrs.setText(String.format(Locale.getDefault(), "%.1f hrs active", activeMinutes / 60.0));
            }

            @Override
            public void onCancelled(@NonNull DatabaseError error) {}
        });

        // 2. Load Slots (Total Available)
        slotsRef.child(todayKey).addValueEventListener(new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot snapshot) {
                int total = 0;
                for (Schedule.Window window : Schedule.windows(snapshot)) {
                    total += (window.end - window.start) * window.chairs;
                }
                openMinutes = total;
                showSlotCounts();
            }

            @Override
            public void onCancelled(@NonNull DatabaseError error) {}
        });

        // 3. Chair time already booked
        busyRef.child(todayKey).addValueEventListener(new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot snapshot) {
                int total = 0;
                for (Schedule.Visit visit : Schedule.visits(snapshot.getChildren())) {
                    total += visit.duration;
                }
                bookedMinutes = total;
                showSlotCounts();
            }

            @Override
            public void onCancelled(@NonNull DatabaseError error) {}
        });
    }

    private void showSlotCounts() {
        tvBookedSlots.setText(hours(bookedMinutes) + " booked");
        tvAvailableSlots.setText(hours(Math.max(0, openMinutes - bookedMinutes)) + " free");
    }

    private static String hours(int minutes) {
        return String.format(Locale.US, "%.1f hrs", minutes / 60.0);
    }

    private void setupNavigation() {
        Nav.admin(this, R.id.navDashboard);
    }
}