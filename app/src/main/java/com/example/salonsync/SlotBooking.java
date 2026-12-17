package com.example.salonsync;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.google.firebase.database.DataSnapshot;
import com.google.firebase.database.DatabaseError;
import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.FirebaseDatabase;
import com.google.firebase.database.MutableData;
import com.google.firebase.database.Transaction;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/** Creates and cancels bookings, keeping salons/{salonId}/busy/{date} in step with them. */
final class SlotBooking {


    interface Callback {
        void onBooked();
        void onFailed(String reason);
    }

    private SlotBooking() {}

    static DatabaseReference salon(String salonId) {
        return FirebaseDatabase.getInstance(Db.URL).getReference("salons").child(salonId);
    }

    static int intValue(DataSnapshot snapshot, int fallback) {
        Object value = snapshot.getValue();
        return value instanceof Number ? ((Number) value).intValue() : fallback;
    }

    /**
     * Claims a chair for the visit, then stores the booking. The claim is one transaction over the
     * whole day, so two people cannot take the last chair at overlapping times.
     */
    static void book(String salonId, String date, int start, int duration,
                     Map<String, Object> booking, Callback callback) {
        salon(salonId).child("slots").child(date).get().addOnCompleteListener(task -> {
            if (!task.isSuccessful()) {
                callback.onFailed("Could not check the time. Check your connection.");
                return;
            }
            List<Schedule.Window> windows = Schedule.windows(task.getResult());
            DatabaseReference bookings = FirebaseDatabase.getInstance(Db.URL).getReference("bookings");
            String bookingId = bookings.push().getKey();
            salon(salonId).child("busy").child(date).runTransaction(new Transaction.Handler() {
                @NonNull
                @Override
                public Transaction.Result doTransaction(@NonNull MutableData data) {
                    List<Schedule.Visit> visits = new ArrayList<>();
                    for (MutableData child : data.getChildren()) {
                        Integer from = child.child("start").getValue(Integer.class);
                        Integer length = child.child("duration").getValue(Integer.class);
                        if (from != null && length != null) visits.add(new Schedule.Visit(from, length));
                    }
                    if (Schedule.freeChairs(windows, visits, start, duration) < 1) {
                        return Transaction.abort();
                    }
                    data.child(bookingId).child("start").setValue(start);
                    data.child(bookingId).child("duration").setValue(duration);
                    return Transaction.success(data);
                }

                @Override
                public void onComplete(@Nullable DatabaseError error, boolean committed, @Nullable DataSnapshot snapshot) {
                    if (error != null) {
                        callback.onFailed("Booking failed: " + error.getMessage());
                    } else if (!committed) {
                        callback.onFailed("Sorry, that time has just been taken.");
                    } else {
                        booking.put("bookingId", bookingId);
                        bookings.child(bookingId).setValue(booking).addOnCompleteListener(saved -> {
                            if (saved.isSuccessful()) {
                                callback.onBooked();
                            } else {
                                release(salonId, date, bookingId);
                                callback.onFailed("Failed to save the booking.");
                            }
                        });
                    }
                }
            });
        });
    }

    /** Deletes the booking and frees its place, at most once even if two people cancel it. */
    static void cancel(Booking booking, Runnable onCancelled) {
        DatabaseReference ref = FirebaseDatabase.getInstance(Db.URL).getReference("bookings")
                .child(booking.getBookingId());
        ref.runTransaction(new Transaction.Handler() {
            private boolean existed;

            @NonNull
            @Override
            public Transaction.Result doTransaction(@NonNull MutableData data) {
                existed = data.getValue() != null;
                data.setValue(null);
                return Transaction.success(data);
            }

            @Override
            public void onComplete(@Nullable DatabaseError error, boolean committed, @Nullable DataSnapshot snapshot) {
                if (error != null || !committed || !existed) return;
                // Very old bookings have no date.
                if (booking.getSalonId() != null && booking.getDate() != null) {
                    release(booking.getSalonId(), booking.getDate(), booking.getBookingId());
                }
                if (onCancelled != null) onCancelled.run();
            }
        });
    }

    private static void release(String salonId, String date, String bookingId) {
        salon(salonId).child("busy").child(date).child(bookingId).removeValue();
    }
}
