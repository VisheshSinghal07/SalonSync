package com.example.salonsync;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.Button;
import android.widget.ImageButton;
import android.widget.TextView;
import android.widget.Toast;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.GridLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import com.google.firebase.database.DataSnapshot;
import com.google.firebase.database.DatabaseError;
import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.FirebaseDatabase;
import com.google.firebase.database.ValueEventListener;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

public class TimeSelectionActivity extends AppCompatActivity {

    private String selectedServiceName;
    private int totalDuration;
    private int totalPrice;
    private TimeSlot selection;
    private TextView tvSelectedService, tvSelectedTime;
    private String salonId, salonName, salonAddress;
    private String selectedDate = BookingDates.todayKey();

    private DatabaseReference slotsRef, busyRef;
    private ValueEventListener slotsListener, busyListener;
    private DataSnapshot slotsData, busyData;

    private List<TimeSlot> morningSlots = new ArrayList<>();
    private List<TimeSlot> afternoonSlots = new ArrayList<>();
    private List<TimeSlot> eveningSlots = new ArrayList<>();
    
    private TimeSlotAdapter morningAdapter, afternoonAdapter, eveningAdapter;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_time_selection);

        salonId = getIntent().getStringExtra("salon_id");
        if (salonId == null) salonId = "LuxeBeautyLounge";

        selectedServiceName = getIntent().getStringExtra("service_name");
        totalDuration = getIntent().getIntExtra("total_duration", Schedule.DEFAULT_DURATION);
        totalPrice = getIntent().getIntExtra("total_price", 0);
        
        // Fetch Salon details to pass along
        DatabaseReference salonRef = FirebaseDatabase.getInstance(Db.URL)
                .getReference("salons").child(salonId);
        salonRef.addListenerForSingleValueEvent(new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot snapshot) {
                if (snapshot.exists()) {
                    salonName = snapshot.child("name").getValue(String.class);
                    salonAddress = snapshot.child("location").getValue(String.class);
                }
            }

            @Override
            public void onCancelled(@NonNull DatabaseError error) {}
        });

        if (selectedServiceName == null) selectedServiceName = "Service";

        tvSelectedService = findViewById(R.id.tvSelectedService);
        tvSelectedTime = findViewById(R.id.tvSelectedTime);
        tvSelectedService.setText(selectedServiceName + " • " + Schedule.length(totalDuration));

        ImageButton btnBack = findViewById(R.id.btnBack);
        btnBack.setOnClickListener(v -> finish());

        Button btnContinue = findViewById(R.id.btnContinue);
        btnContinue.setOnClickListener(v -> {
            if (selection != null) {
                Intent intent = new Intent(TimeSelectionActivity.this, PaymentActivity.class);
                intent.putExtra("salon_id", salonId);
                intent.putExtra("salon_name", salonName);
                intent.putExtra("salon_address", salonAddress);
                intent.putExtra("service_name", selectedServiceName);
                intent.putExtra("total_price", totalPrice);
                intent.putExtra("selected_time", BookingDates.display(selectedDate) + " • " + range(selection));
                intent.putExtra("date_key", selectedDate);
                intent.putExtra("slot_range", range(selection));
                intent.putExtra("start_minute", selection.getStart());
                intent.putExtra("duration", totalDuration);
                startActivity(intent);
            } else {
                Toast.makeText(this, "Please select a time slot", Toast.LENGTH_SHORT).show();
            }
        });

        setupRecyclerViews();
        BookingDates.setupChips(findViewById(R.id.dateContainer), date -> {
            selectedDate = date;
            clearSelection();
            loadSlotsFromFirebase();
        });
        loadSlotsFromFirebase();
    }

    private void setupRecyclerViews() {
        // Morning
        RecyclerView rvMorning = findViewById(R.id.rvMorningSlots);
        rvMorning.setLayoutManager(new GridLayoutManager(this, 3));
        morningAdapter = new TimeSlotAdapter(morningSlots, this::updateSelection);
        rvMorning.setAdapter(morningAdapter);
        rvMorning.setItemAnimator(null);

        // Afternoon
        RecyclerView rvAfternoon = findViewById(R.id.rvAfternoonSlots);
        rvAfternoon.setLayoutManager(new GridLayoutManager(this, 3));
        afternoonAdapter = new TimeSlotAdapter(afternoonSlots, this::updateSelection);
        rvAfternoon.setAdapter(afternoonAdapter);
        rvAfternoon.setItemAnimator(null);

        // Evening
        RecyclerView rvEvening = findViewById(R.id.rvEveningSlots);
        rvEvening.setLayoutManager(new GridLayoutManager(this, 3));
        eveningAdapter = new TimeSlotAdapter(eveningSlots, this::updateSelection);
        rvEvening.setAdapter(eveningAdapter);
        rvEvening.setItemAnimator(null);
    }

    private void loadSlotsFromFirebase() {
        removeSlotListeners();
        slotsData = null;
        busyData = null;
        showSlots();

        slotsRef = SlotBooking.salon(salonId).child("slots").child(selectedDate);
        busyRef = SlotBooking.salon(salonId).child("busy").child(selectedDate);

        slotsListener = slotsRef.addValueEventListener(new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot snapshot) {
                slotsData = snapshot;
                showSlots();
            }

            @Override
            public void onCancelled(@NonNull DatabaseError error) {}
        });
        busyListener = busyRef.addValueEventListener(new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot snapshot) {
                busyData = snapshot;
                showSlots();
            }

            @Override
            public void onCancelled(@NonNull DatabaseError error) {}
        });
    }

    private void removeSlotListeners() {
        if (slotsListener != null) slotsRef.removeEventListener(slotsListener);
        if (busyListener != null) busyRef.removeEventListener(busyListener);
    }

    @Override
    protected void onDestroy() {
        removeSlotListeners();
        super.onDestroy();
    }

    /** Lists the start times where the whole visit fits, once hours and bookings have arrived. */
    private void showSlots() {
        morningSlots.clear();
        afternoonSlots.clear();
        eveningSlots.clear();

        boolean loaded = slotsData != null && busyData != null;
        boolean selectionStillOpen = false;
        if (loaded) {
            List<Schedule.Window> windows = Schedule.windows(slotsData);
            List<Schedule.Visit> visits = Schedule.visits(busyData.getChildren());
            for (int start : Schedule.candidates(windows)) {
                int chairs = Schedule.freeChairs(windows, visits, start, totalDuration);
                if (chairs < 1 || BookingDates.hasStarted(selectedDate, Schedule.format(start))) continue;
                TimeSlot slot = new TimeSlot(start, chairs);
                if (selection != null && selection.getStart() == start) {
                    slot.setSelected(true);
                    selection = slot;
                    selectionStillOpen = true;
                }
                if (start < 12 * 60) morningSlots.add(slot);
                else if (start < 17 * 60) afternoonSlots.add(slot);
                else eveningSlots.add(slot);
            }
            if (!selectionStillOpen) clearSelection();
        }
        showSection(R.id.tvMorning, morningSlots);
        showSection(R.id.tvAfternoon, afternoonSlots);
        showSection(R.id.tvEvening, eveningSlots);
        boolean none = morningSlots.isEmpty() && afternoonSlots.isEmpty() && eveningSlots.isEmpty();
        TextView empty = findViewById(R.id.tvNoTimes);
        empty.setText("No free time fits " + Schedule.length(totalDuration) + " on this day.");
        empty.setVisibility(loaded && none ? View.VISIBLE : View.GONE);
        refreshAdapters();
    }

    private void showSection(int headingId, List<TimeSlot> slots) {
        findViewById(headingId).setVisibility(slots.isEmpty() ? View.GONE : View.VISIBLE);
    }

    private void refreshAdapters() {
        morningAdapter.notifyDataSetChanged();
        afternoonAdapter.notifyDataSetChanged();
        eveningAdapter.notifyDataSetChanged();
    }

    private void clearSelection() {
        selection = null;
        tvSelectedTime.setText("Select a start time");
    }

    private String range(TimeSlot slot) {
        return Schedule.format(slot.getStart()) + " - " + Schedule.format(slot.getStart() + totalDuration);
    }

    private void updateSelection(TimeSlot selected) {
        for (List<TimeSlot> list : Arrays.asList(morningSlots, afternoonSlots, eveningSlots)) {
            for (TimeSlot slot : list) slot.setSelected(slot == selected);
        }
        refreshAdapters();
        selection = selected;
        tvSelectedTime.setText(range(selected));
    }
}
