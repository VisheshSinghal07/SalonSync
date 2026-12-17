package com.example.salonsync;

import android.content.Context;
import android.view.LayoutInflater;
import android.widget.LinearLayout;
import android.widget.TextView;

import java.text.ParseException;
import java.text.SimpleDateFormat;
import java.util.Calendar;
import java.util.Date;
import java.util.Locale;
import java.util.function.Consumer;

/** Dates used by booking: the database key, the on-screen text and the date chips. */
final class BookingDates {

    private static final int DAYS_AHEAD = 7;

    private BookingDates() {}

    /** Database key, e.g. "2026-12-17". */
    static String key(Date date) {
        return new SimpleDateFormat("yyyy-MM-dd", Locale.US).format(date);
    }

    static String todayKey() {
        return key(new Date());
    }

    /** Text shown to people, e.g. "Thu, 17 Dec 2026". */
    static String display(String key) {
        try {
            Date date = new SimpleDateFormat("yyyy-MM-dd", Locale.US).parse(key);
            return new SimpleDateFormat("EEE, dd MMM yyyy", Locale.US).format(date);
        } catch (ParseException e) {
            return key;
        }
    }

    /** True if a slot starting at e.g. "09:00 AM" on the given day has already begun. */
    static boolean hasStarted(String dateKey, String startTime) {
        try {
            Date start = new SimpleDateFormat("yyyy-MM-dd hh:mm a", Locale.US).parse(dateKey + " " + startTime);
            return start.before(new Date());
        } catch (ParseException e) {
            return false;
        }
    }

    /** Fills the container with one chip per upcoming day, today selected. */
    static void setupChips(LinearLayout container, Consumer<String> onSelected) {
        container.removeAllViews();
        Calendar day = Calendar.getInstance();
        for (int i = 0; i < DAYS_AHEAD; i++) {
            TextView chip = (TextView) LayoutInflater.from(container.getContext())
                    .inflate(R.layout.item_day_chip, container, false);
            chip.setText(new SimpleDateFormat("EEE\ndd", Locale.US).format(day.getTime()));
            String key = key(day.getTime());
            chip.setOnClickListener(v -> {
                highlight(container, chip);
                onSelected.accept(key);
            });
            container.addView(chip);
            day.add(Calendar.DAY_OF_MONTH, 1);
        }
        highlight(container, (TextView) container.getChildAt(0));
    }

    private static void highlight(LinearLayout container, TextView selected) {
        Context context = container.getContext();
        for (int i = 0; i < container.getChildCount(); i++) {
            TextView chip = (TextView) container.getChildAt(i);
            chip.setBackgroundResource(R.drawable.card_bg);
            chip.setTextColor(context.getColor(R.color.text_muted));
        }
        selected.setBackgroundResource(R.drawable.bg_selected);
        selected.setTextColor(context.getColor(R.color.white));
    }
}
