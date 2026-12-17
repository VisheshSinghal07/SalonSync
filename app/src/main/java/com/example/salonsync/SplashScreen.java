package com.example.salonsync;

import android.os.Bundle;

import androidx.appcompat.app.AppCompatActivity;

/** Entry point: goes straight to the home, dashboard or login screen. */
public class SplashScreen extends AppCompatActivity {

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        Session.openStartScreen(this);
    }
}
