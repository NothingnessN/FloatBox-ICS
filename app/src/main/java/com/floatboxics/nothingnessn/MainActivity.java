package com.floatboxics.nothingnessn;

import android.app.Activity;
import android.content.Intent;
import android.os.Bundle;

public class MainActivity extends Activity {
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        // Doğrudan SettingsActivity'yi başlat
        Intent intent = new Intent(this, SettingsActivity.class);
        startActivity(intent);
        finish(); // MainActivity'yi kapat, sadece SettingsActivity gösterilsin
    }
}

