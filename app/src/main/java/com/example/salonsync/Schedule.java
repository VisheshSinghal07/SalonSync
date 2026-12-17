package com.example.salonsync;

import com.google.firebase.database.DataSnapshot;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.TreeSet;

/**
 * Works out which start times fit a visit of a given length. The owner sets opening hours with a
 * number of chairs; bookings occupy one chair from their start for as long as their services take.
 * Times are minutes after midnight.
 */
final class Schedule {
    /** Gap between the start times offered to customers. */
    private static final int STEP = 30;
    static final int DEFAULT_DURATION = 30;

    static final class Window {
        final int start, end, chairs;
        Window(int start, int end, int chairs) {
            this.start = start;
            this.end = end;
            this.chairs = chairs;
        }
    }

    static final class Visit {
        final int start, duration;
        Visit(int start, int duration) {
            this.start = start;
            this.duration = duration;
        }
    }

    private Schedule() {}

    /** Reads salons/{id}/slots/{date}. */
    static List<Window> windows(DataSnapshot slots) {
        List<Window> result = new ArrayList<>();
        for (DataSnapshot snap : slots.getChildren()) {
            String range = snap.child("time").getValue(String.class); // "09:00 AM - 10:00 AM"
            Boolean enabled = snap.child("available").getValue(Boolean.class);
            if (range == null || Boolean.FALSE.equals(enabled)) continue;
            String[] ends = range.split(" - ");
            if (ends.length != 2) continue;
            int start = parse(ends[0]);
            int end = parse(ends[1]);
            if (start < 0 || end < 0) continue;
            if (end <= start) end = 24 * 60; // runs up to midnight
            result.add(new Window(start, end, SlotBooking.intValue(snap.child("maleCapacity"), 0)));
        }
        return result;
    }

    /** Reads salons/{id}/busy/{date}. */
    static List<Visit> visits(Iterable<DataSnapshot> busy) {
        List<Visit> result = new ArrayList<>();
        for (DataSnapshot snap : busy) {
            result.add(new Visit(SlotBooking.intValue(snap.child("start"), 0),
                    SlotBooking.intValue(snap.child("duration"), DEFAULT_DURATION)));
        }
        return result;
    }

    /** Chairs that stay free for the whole visit; 0 if it does not fit. */
    static int freeChairs(List<Window> windows, List<Visit> visits, int start, int duration) {
        int free = Integer.MAX_VALUE;
        for (int minute = start; minute < start + duration && free > 0; minute++) {
            int chairs = 0;
            for (Window w : windows) {
                if (minute >= w.start && minute < w.end) chairs = Math.max(chairs, w.chairs);
            }
            for (Visit v : visits) {
                if (minute >= v.start && minute < v.start + v.duration) chairs--;
            }
            free = Math.min(free, Math.max(0, chairs));
        }
        return free == Integer.MAX_VALUE ? 0 : free;
    }

    /** Every start time worth offering, whether or not it is still free. */
    static TreeSet<Integer> candidates(List<Window> windows) {
        TreeSet<Integer> result = new TreeSet<>();
        for (Window w : windows) {
            for (int start = w.start; start < w.end; start += STEP) result.add(start);
        }
        return result;
    }

    /** "09:30 AM" to minutes, or -1. */
    static int parse(String time) {
        try {
            String[] parts = time.trim().split("[: ]");
            int hour = Integer.parseInt(parts[0]) % 12;
            if ("PM".equalsIgnoreCase(parts[2])) hour += 12;
            return hour * 60 + Integer.parseInt(parts[1]);
        } catch (RuntimeException e) {
            return -1;
        }
    }

    static String format(int minutes) {
        int hour = (minutes / 60) % 24;
        return String.format(Locale.US, "%02d:%02d %s",
                hour % 12 == 0 ? 12 : hour % 12, minutes % 60, hour < 12 ? "AM" : "PM");
    }

    /** "45 min", "1 hr", "1 hr 30 min". */
    static String length(int minutes) {
        if (minutes < 60) return minutes + " min";
        return minutes / 60 + " hr" + (minutes % 60 == 0 ? "" : " " + minutes % 60 + " min");
    }
}
