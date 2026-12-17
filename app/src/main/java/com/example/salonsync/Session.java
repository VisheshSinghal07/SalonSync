package com.example.salonsync;

import android.app.Activity;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;

/** Who is logged in on this phone. */
final class Session {
    private static final String PREFS = "UserProfile";

    private Session() {}

    static void loginUser(Context context, String name, String phone, String city, String gender) {
        prefs(context).edit().clear()
                .putString("role", "user")
                .putString("name", name)
                .putString("phone", phone)
                .putString("city", city)
                .putString("gender", gender)
                .apply();
    }

    static void loginAdmin(Context context) {
        prefs(context).edit().clear().putString("role", "admin").apply();
    }

    static void logout(Activity activity) {
        prefs(activity).edit().clear().apply();
        startFresh(activity, LoginPage.class);
    }

    /** Opens the first screen for whoever is logged in, clearing what was open before. */
    static void openStartScreen(Activity activity) {
        String role = prefs(activity).getString("role", "");
        startFresh(activity, "admin".equals(role) ? Dashboard.class
                : "user".equals(role) ? HomePage.class : LoginPage.class);
    }

    private static void startFresh(Activity activity, Class<?> screen) {
        activity.startActivity(new Intent(activity, screen)
                .setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK));
        activity.finish();
    }

    private static SharedPreferences prefs(Context context) {
        return context.getSharedPreferences(PREFS, Context.MODE_PRIVATE);
    }
}
