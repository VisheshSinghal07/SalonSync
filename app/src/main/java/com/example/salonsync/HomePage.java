package com.example.salonsync;

import android.view.View;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.widget.EditText;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import com.google.firebase.database.DataSnapshot;
import com.google.firebase.database.DatabaseError;
import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.FirebaseDatabase;
import com.google.firebase.database.ValueEventListener;
import java.util.ArrayList;
import java.util.List;

public class HomePage extends AppCompatActivity {

    private List<Salon> salonList;
    private SalonAdapter adapter;
    private DatabaseReference salonsRef;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_home_page);

        salonList = new ArrayList<>();
        RecyclerView recyclerView = findViewById(R.id.rvSalons);
        recyclerView.setLayoutManager(new LinearLayoutManager(this));
        adapter = new SalonAdapter(salonList);
        recyclerView.setAdapter(adapter);

        // Firebase reference
        salonsRef = FirebaseDatabase.getInstance(Db.URL)
                .getReference("salons");

        String name = getSharedPreferences("UserProfile", MODE_PRIVATE).getString("name", "").trim();
        ((android.widget.TextView) findViewById(R.id.tvGreeting))
                .setText(name.isEmpty() ? "Hello" : "Hello, " + name.split(" ")[0]);

        loadSalons();

        // Search Logic
        EditText etSearch = findViewById(R.id.etSearch);
        etSearch.addTextChangedListener(new TextWatcher() {
            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
                filter(s.toString());
            }
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {}
            @Override
            public void afterTextChanged(Editable s) {}
        });

        Nav.customer(this, R.id.nav_home);
    }

    private void loadSalons() {
        salonsRef.addValueEventListener(new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot snapshot) {
                salonList.clear();
                for (DataSnapshot salonSnap : snapshot.getChildren()) {
                    String id = salonSnap.getKey();
                    String name = salonSnap.child("name").getValue(String.class);
                    String rating = salonSnap.child("rating").getValue(String.class);
                    
                    // Prioritize encoded image for free storage
                    String image = salonSnap.child("imageEncoded").getValue(String.class);
                    if (image == null || image.isEmpty()) {
                        image = salonSnap.child("imageUrl").getValue(String.class);
                    }
                    
                    if (name != null) {
                        salonList.add(new Salon(id, name, rating, image));
                    }
                }
                findViewById(R.id.progress).setVisibility(View.GONE);
                // Re-apply the search, so new data does not leave a stale list.
                filter(((EditText) findViewById(R.id.etSearch)).getText().toString());
            }

            @Override
            public void onCancelled(@NonNull DatabaseError error) {
                findViewById(R.id.progress).setVisibility(View.GONE);
                android.widget.Toast.makeText(HomePage.this, "Could not load salons", android.widget.Toast.LENGTH_SHORT).show();
            }
        });
    }

    private void filter(String text) {
        List<Salon> filteredList = new ArrayList<>();
        for (Salon item : salonList) {
            if (item.getName().toLowerCase().contains(text.toLowerCase())) {
                filteredList.add(item);
            }
        }
        adapter.filterList(filteredList);
        findViewById(R.id.tvEmpty).setVisibility(filteredList.isEmpty() ? View.VISIBLE : View.GONE);
    }
}