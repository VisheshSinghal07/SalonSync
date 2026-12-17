package com.example.salonsync;

import android.app.Activity;
import android.content.Intent;

import com.google.android.material.bottomnavigation.BottomNavigationView;

/**
 * Bottom tabs. Each tab is opened once and then brought back to the front.
 * Switching tabs is instant.
 */
final class Nav {

    private Nav() {}

    static void customer(Activity activity, int selected) {
        setup(activity, R.id.bottomNavigation, selected, id ->
                id == R.id.nav_bookings ? MyBookingsActivity.class
                        : id == R.id.nav_profile ? ViewProfileActivity.class : HomePage.class);
    }

    static void admin(Activity activity, int selected) {
        setup(activity, R.id.bottom_navigation, selected, id ->
                id == R.id.navBookings ? AdminBookingsActivity.class
                        : id == R.id.navServices ? ManageSlotsActivity.class
                        : id == R.id.navSalon ? AdminSalonProfileActivity.class : Dashboard.class);
    }

    private interface Screens {
        Class<?> of(int itemId);
    }

    private static void setup(Activity activity, int viewId, int selected, Screens screens) {
        BottomNavigationView bar = activity.findViewById(viewId);
        bar.setSelectedItemId(selected);
        bar.setItemActiveIndicatorEnabled(false); // tint alone marks the tab
        bar.setOnItemSelectedListener(item -> {
            int id = item.getItemId();
            if (id == selected) return true;
            // Reuse the tab's screen if it is already open, so it shows at once without reloading.
            activity.startActivity(new Intent(activity, screens.of(id))
                    .addFlags(Intent.FLAG_ACTIVITY_REORDER_TO_FRONT));
            activity.overridePendingTransition(0, 0);
            // Leave this screen's own tab highlighted for when it is returned to.
            return false;
        });
    }
}
