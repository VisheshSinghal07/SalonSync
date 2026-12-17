package com.example.salonsync;

import android.content.Intent;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.net.Uri;
import android.os.Bundle;
import android.util.Base64;
import android.util.Log;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.PickVisualMediaRequest;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.slider.Slider;
import com.google.android.material.textfield.TextInputEditText;
import com.google.firebase.database.DataSnapshot;
import com.google.firebase.database.DatabaseError;
import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.FirebaseDatabase;
import com.google.firebase.database.ValueEventListener;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class AdminSalonProfileActivity extends AppCompatActivity {

    private List<ServiceItem> servicesList;
    private ServiceAdapter adapter;
    private EditText etSalonName, etLocation;
    private static final String SALON_ID = "LuxeBeautyLounge";
    private DatabaseReference salonRef;
    private String encodedImage;

    private final ActivityResultLauncher<PickVisualMediaRequest> pickPhotos = registerForActivityResult(
            new ActivityResultContracts.PickMultipleVisualMedia(Gallery.MAX_PHOTOS), this::addPhotos);

    private Gallery gallery;
    private final List<String> photoKeys = new ArrayList<>();
    private final List<String> photos = new ArrayList<>();

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_admin_salon_profile);

        etSalonName = findViewById(R.id.etSalonName);
        etLocation = findViewById(R.id.etLocation);
        gallery = new Gallery(findViewById(R.id.rvPhotos), findViewById(R.id.tvPhotoCount));
        
        RecyclerView rvAdminServices = findViewById(R.id.rvAdminServices);
        rvAdminServices.setLayoutManager(new LinearLayoutManager(this));

        servicesList = new ArrayList<>();
        adapter = new ServiceAdapter(servicesList);
        rvAdminServices.setAdapter(adapter);

        salonRef = FirebaseDatabase.getInstance(Db.URL)
                .getReference("salons").child("LuxeBeautyLounge");

        loadSalonData();

        findViewById(R.id.btnUploadImage).setOnClickListener(v -> choosePhotos());
        findViewById(R.id.btnRemovePhoto).setOnClickListener(v -> confirmRemovePhoto());
        showPhotos();
        loadPhotos();
        findViewById(R.id.btnLogout).setOnClickListener(v -> Session.logout(this));

        findViewById(R.id.btnAddService).setOnClickListener(v -> showServiceDialog(null, -1));
        findViewById(R.id.btnSaveProfile).setOnClickListener(v -> saveSalonData());

        setupNavigation();
    }

    private void choosePhotos() {
        if (photos.size() >= Gallery.MAX_PHOTOS) {
            Toast.makeText(this, "You can add up to " + Gallery.MAX_PHOTOS + " photos", Toast.LENGTH_SHORT).show();
            return;
        }
        pickPhotos.launch(new PickVisualMediaRequest.Builder()
                .setMediaType(ActivityResultContracts.PickVisualMedia.ImageOnly.INSTANCE)
                .build());
    }

    // Phone photos are large, so they are read and compressed away from the screen's thread.
    private void addPhotos(List<Uri> uris) {
        if (uris.isEmpty()) return;
        int room = Gallery.MAX_PHOTOS - photos.size();
        List<Uri> chosen = new ArrayList<>(uris.subList(0, Math.min(room, uris.size())));
        Toast.makeText(this, "Adding photos…", Toast.LENGTH_SHORT).show();
        new Thread(() -> {
            List<String> added = new ArrayList<>();
            for (Uri uri : chosen) {
                try {
                    added.add(encode(uri));
                } catch (Exception e) {
                    Log.e("UploadError", "Could not read a photo", e);
                }
            }
            runOnUiThread(() -> savePhotos(added));
        }).start();
    }

    private String encode(Uri uri) throws IOException {
        BitmapFactory.Options options = new BitmapFactory.Options();
        options.inJustDecodeBounds = true;
        try (InputStream in = getContentResolver().openInputStream(uri)) {
            BitmapFactory.decodeStream(in, null, options);
        }
        options.inSampleSize = 1;
        while (Math.max(options.outWidth, options.outHeight) / options.inSampleSize > 2048) {
            options.inSampleSize *= 2;
        }
        options.inJustDecodeBounds = false;
        try (InputStream in = getContentResolver().openInputStream(uri)) {
            Bitmap bitmap = SalonImages.shrink(BitmapFactory.decodeStream(in, null, options));
            ByteArrayOutputStream out = new ByteArrayOutputStream();
            bitmap.compress(Bitmap.CompressFormat.JPEG, 70, out);
            return Base64.encodeToString(out.toByteArray(), Base64.DEFAULT);
        }
    }

    private void savePhotos(List<String> added) {
        if (added.isEmpty()) {
            Toast.makeText(this, "Could not read those photos", Toast.LENGTH_SHORT).show();
            return;
        }
        List<String> all = new ArrayList<>(added);
        // A cover set before there was a gallery stays as the first photo.
        if (photos.isEmpty() && encodedImage != null) all.add(0, encodedImage);
        for (String photo : all) {
            String key = Gallery.photosOf(SALON_ID).push().getKey();
            Gallery.photosOf(SALON_ID).child(key).setValue(photo);
            photoKeys.add(key);
            photos.add(photo);
        }
        showPhotos();
        saveCover();
        Toast.makeText(this, "Photos saved", Toast.LENGTH_SHORT).show();
    }

    private void confirmRemovePhoto() {
        int position = gallery.current();
        if (position >= photos.size()) {
            Toast.makeText(this, "There is no added photo to remove", Toast.LENGTH_SHORT).show();
            return;
        }
        new AlertDialog.Builder(this)
                .setTitle("Remove this photo?")
                .setPositiveButton("Remove", (dialog, which) -> {
                    Gallery.photosOf(SALON_ID).child(photoKeys.remove(position)).removeValue();
                    photos.remove(position);
                    showPhotos();
                    saveCover();
                })
                .setNegativeButton("Cancel", null)
                .show();
    }

    /** The first photo is the one customers see in the salon list. */
    private void saveCover() {
        encodedImage = photos.isEmpty() ? null : photos.get(0);
        salonRef.child("imageEncoded").setValue(encodedImage);
    }

    private void showPhotos() {
        gallery.show(photos, encodedImage);
        findViewById(R.id.btnRemovePhoto).setVisibility(photos.isEmpty() ? View.GONE : View.VISIBLE);
    }

    private void loadPhotos() {
        Gallery.photosOf(SALON_ID).get().addOnCompleteListener(task -> {
            if (!task.isSuccessful()) return;
            photoKeys.clear();
            photos.clear();
            for (DataSnapshot child : task.getResult().getChildren()) {
                String photo = child.getValue(String.class);
                if (photo == null) continue;
                photoKeys.add(child.getKey());
                photos.add(photo);
            }
            showPhotos();
        });
    }

    private void loadSalonData() {
        salonRef.addListenerForSingleValueEvent(new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot snapshot) {
                if (snapshot.exists()) {
                    etSalonName.setText(snapshot.child("name").getValue(String.class));
                    etLocation.setText(snapshot.child("location").getValue(String.class));
                    
                    String loadedEncoded = snapshot.child("imageEncoded").getValue(String.class);
                    if (loadedEncoded != null && !loadedEncoded.isEmpty()) {
                        encodedImage = loadedEncoded;
                    }
                    if (photos.isEmpty()) showPhotos();

                    servicesList.clear();
                    DataSnapshot servicesSnap = snapshot.child("services");
                    for (DataSnapshot s : servicesSnap.getChildren()) {
                        String name = s.child("name").getValue(String.class);
                        String price = s.child("price").getValue(String.class);
                        servicesList.add(new ServiceItem(name, price,
                                SlotBooking.intValue(s.child("duration"), Schedule.DEFAULT_DURATION)));
                    }
                    adapter.notifyDataSetChanged();
                }
            }

            @Override
            public void onCancelled(@NonNull DatabaseError error) {}
        });
    }

    private void saveSalonData() {
        String name = etSalonName.getText().toString().trim();
        String location = etLocation.getText().toString().trim();

        if (name.isEmpty() || location.isEmpty()) {
            Toast.makeText(this, "Please fill salon name and location", Toast.LENGTH_SHORT).show();
            return;
        }

        Map<String, Object> salonData = new HashMap<>();
        salonData.put("name", name);
        salonData.put("location", location);
        salonData.put("rating", "4.9");
        if (encodedImage != null) {
            salonData.put("imageEncoded", encodedImage);
        }

        salonData.put("services", servicesMap());

        salonRef.updateChildren(salonData).addOnCompleteListener(task -> {
            if (task.isSuccessful()) {
                Toast.makeText(this, "Salon Profile Updated", Toast.LENGTH_SHORT).show();
            }
        });
    }

    private Map<String, Object> servicesMap() {
        Map<String, Object> servicesMap = new HashMap<>();
        for (int i = 0; i < servicesList.size(); i++) {
            Map<String, Object> s = new HashMap<>();
            s.put("name", servicesList.get(i).name);
            s.put("price", servicesList.get(i).price);
            s.put("duration", servicesList.get(i).duration);
            servicesMap.put("service" + i, s);
        }
        return servicesMap;
    }

    private void showServiceDialog(ServiceItem item, int position) {
        View dialogView = LayoutInflater.from(this).inflate(R.layout.dialog_add_service, null);
        TextInputEditText etName = dialogView.findViewById(R.id.etDialogServiceName);
        TextInputEditText etPrice = dialogView.findViewById(R.id.etDialogServicePrice);

        Slider slider = dialogView.findViewById(R.id.sliderDuration);
        TextView tvDuration = dialogView.findViewById(R.id.tvDialogDuration);
        slider.addOnChangeListener((view, value, fromUser) ->
                tvDuration.setText("Duration: " + Schedule.length((int) value)));
        slider.setLabelFormatter(value -> Schedule.length((int) value));
        int minutes = item == null ? Schedule.DEFAULT_DURATION : item.duration;
        slider.setValue(Math.max(15, Math.min(240, minutes / 15 * 15)));
        tvDuration.setText("Duration: " + Schedule.length((int) slider.getValue()));

        if (item != null) {
            etName.setText(item.name);
            etPrice.setText(item.price.replace("₹ ", ""));
        }

        new AlertDialog.Builder(this)
                .setTitle(item == null ? "Add Service" : "Edit Service")
                .setView(dialogView)
                .setPositiveButton("Save", (dialog, which) -> {
                    String name = etName.getText().toString().trim();
                    String price = etPrice.getText().toString().trim();
                    if (!name.isEmpty() && !price.isEmpty()) {
                        if (item == null) {
                            servicesList.add(new ServiceItem(name, "₹ " + price, (int) slider.getValue()));
                        } else {
                            item.name = name;
                            item.price = "₹ " + price;
                            item.duration = (int) slider.getValue();
                        }
                        adapter.notifyDataSetChanged();
                        saveServices();
                    }
                })
                .setNegativeButton("Cancel", null)
                .show();
    }

    // Saved straight away, so a duration change reaches customers without a second button.
    private void saveServices() {
        salonRef.child("services").setValue(servicesMap()).addOnCompleteListener(task ->
                Toast.makeText(this, task.isSuccessful() ? "Service saved" : "Could not save the service",
                        Toast.LENGTH_SHORT).show());
    }

    private void setupNavigation() {
        Nav.admin(this, R.id.navSalon);
    }

    public static class ServiceItem {
        public String name, price;
        public int duration;
        public ServiceItem(String name, String price, int duration) {
            this.duration = duration;
            this.name = name;
            this.price = price;
        }
    }

    public class ServiceAdapter extends RecyclerView.Adapter<ServiceAdapter.ServiceViewHolder> {
        List<ServiceItem> serviceList;
        public ServiceAdapter(List<ServiceItem> serviceList) { this.serviceList = serviceList; }

        @NonNull
        @Override
        public ServiceViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
            View v = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_admin_service, parent, false);
            return new ServiceViewHolder(v);
        }

        @Override
        public void onBindViewHolder(@NonNull ServiceViewHolder holder, int position) {
            ServiceItem item = serviceList.get(position);
            holder.name.setText(item.name);
            holder.price.setText(item.price + " • " + Schedule.length(item.duration));
            holder.btnEdit.setOnClickListener(v -> showServiceDialog(item, position));
        }

        @Override
        public int getItemCount() { return serviceList.size(); }

        class ServiceViewHolder extends RecyclerView.ViewHolder {
            TextView name, price;
            ImageView btnEdit;
            public ServiceViewHolder(View v) {
                super(v);
                name = v.findViewById(R.id.txtServiceName);
                price = v.findViewById(R.id.txtServicePrice);
                btnEdit = v.findViewById(R.id.btnEditService);
            }
        }
    }
}