package com.example.salonsync;

import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.PagerSnapHelper;
import androidx.recyclerview.widget.RecyclerView;

import com.google.firebase.database.DataSnapshot;
import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.FirebaseDatabase;

import java.util.ArrayList;
import java.util.List;

/**
 * Swipeable salon photos with a "1 / 3" counter. Photos live in salonPhotos/{salonId}, apart from
 * the salon itself, so the home list only downloads each salon's cover (salons/{id}/imageEncoded).
 */
final class Gallery extends RecyclerView.Adapter<Gallery.Page> {
    static final int MAX_PHOTOS = 8;

    private final List<String> photos = new ArrayList<>();
    private final RecyclerView pager;
    private final TextView counter;
    private final LinearLayoutManager layout;

    Gallery(RecyclerView pager, TextView counter) {
        this.pager = pager;
        this.counter = counter;
        layout = new LinearLayoutManager(pager.getContext(), RecyclerView.HORIZONTAL, false);
        pager.setLayoutManager(layout);
        pager.setAdapter(this);
        new PagerSnapHelper().attachToRecyclerView(pager);
        pager.addOnScrollListener(new RecyclerView.OnScrollListener() {
            @Override
            public void onScrolled(@NonNull RecyclerView view, int dx, int dy) {
                showCounter();
            }
        });
    }

    static DatabaseReference photosOf(String salonId) {
        return FirebaseDatabase.getInstance(Db.URL).getReference("salonPhotos").child(salonId);
    }

    static List<String> read(DataSnapshot snapshot) {
        List<String> result = new ArrayList<>();
        for (DataSnapshot child : snapshot.getChildren()) {
            String photo = child.getValue(String.class);
            if (photo != null) result.add(photo);
        }
        return result;
    }

    /** Shows the photos; with none, the cover or the stock picture. */
    void show(List<String> newPhotos, String cover) {
        photos.clear();
        photos.addAll(newPhotos);
        if (photos.isEmpty()) photos.add(cover == null ? "" : cover);
        notifyDataSetChanged();
        pager.post(this::showCounter);
    }

    int current() {
        return Math.max(0, layout.findFirstCompletelyVisibleItemPosition());
    }

    private void showCounter() {
        int position = layout.findFirstVisibleItemPosition();
        counter.setVisibility(photos.size() > 1 ? View.VISIBLE : View.GONE);
        counter.setText((Math.max(0, position) + 1) + " / " + photos.size());
    }

    @NonNull
    @Override
    public Page onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        ImageView image = new ImageView(parent.getContext());
        image.setLayoutParams(new RecyclerView.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
        image.setScaleType(ImageView.ScaleType.CENTER_CROP);
        image.setContentDescription("Salon photo");
        return new Page(image);
    }

    @Override
    public void onBindViewHolder(@NonNull Page page, int position) {
        SalonImages.show((ImageView) page.itemView, photos.get(position));
    }

    @Override
    public int getItemCount() {
        return photos.size();
    }

    static final class Page extends RecyclerView.ViewHolder {
        Page(View view) {
            super(view);
        }
    }
}
