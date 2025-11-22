package com.floatboxics.nothingnessn;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.graphics.Color;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import android.provider.Settings;
import android.view.View;
import android.widget.Button;
import android.widget.CheckBox;
import android.widget.GridLayout;
import android.widget.TextView;
import android.widget.Toast;

public class SettingsActivity extends Activity {
    private SharedPreferences prefs;
    private CheckBox cbAutoStart;
    private Button btnStartService;
    private Button btnStopService;
    private Button btnColorPicker;
    private View colorPreview;
    private TextView tvStatus;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_settings);

        prefs = getSharedPreferences("FloatBoxPrefs", Context.MODE_PRIVATE);

        cbAutoStart = findViewById(R.id.cb_auto_start);
        btnStartService = findViewById(R.id.btn_start_service);
        btnStopService = findViewById(R.id.btn_stop_service);
        btnColorPicker = findViewById(R.id.btn_color_picker);
        colorPreview = findViewById(R.id.color_preview);
        tvStatus = findViewById(R.id.tv_status);

        cbAutoStart.setChecked(prefs.getBoolean("auto_start", false));
        cbAutoStart.setOnCheckedChangeListener((buttonView, isChecked) -> {
            prefs.edit().putBoolean("auto_start", isChecked).apply();
        });

        btnStartService.setOnClickListener(v -> {
            boolean running = prefs.getBoolean("overlay_running", false);
            if (running) {
                Toast.makeText(this, "Overlay zaten çalışıyor", Toast.LENGTH_SHORT).show();
                updateStatusText();
                return;
            }

            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M && !Settings.canDrawOverlays(this)) {
                // request overlay permission
                Intent intent = new Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, Uri.parse("package:" + getPackageName()));
                startActivity(intent);
                Toast.makeText(this, "Lütfen 'Diğer uygulamaların üzerine çizme' iznini verin.", Toast.LENGTH_LONG).show();
                return;
            }

            try {
                startService(new Intent(this, OverlayService.class));
                prefs.edit().putBoolean("overlay_running", true).apply();
                Toast.makeText(this, "Overlay başlatıldı", Toast.LENGTH_SHORT).show();
                updateStatusText();
            } catch (Exception e) {
                Toast.makeText(this, "Overlay başlatılamadı: " + e.getMessage(), Toast.LENGTH_LONG).show();
            }
        });

        btnStopService.setOnClickListener(v -> {
            boolean running = prefs.getBoolean("overlay_running", false);
            if (!running) {
                Toast.makeText(this, "Overlay zaten durdurulmuş", Toast.LENGTH_SHORT).show();
                updateStatusText();
                return;
            }

            try {
                // stop the service; OverlayService.onDestroy will remove views
                stopService(new Intent(this, OverlayService.class));
                prefs.edit().putBoolean("overlay_running", false).apply();
                Toast.makeText(this, "Overlay durduruldu", Toast.LENGTH_SHORT).show();
                updateStatusText();
            } catch (Exception e) {
                Toast.makeText(this, "Overlay durdurulamadı: " + e.getMessage(), Toast.LENGTH_LONG).show();
            }
        });

        // Renk seçici butonu
        btnColorPicker.setOnClickListener(v -> showColorPickerDialog());
        
        // Mevcut rengi göster
        updateColorPreview();

        updateStatusText();
    }

    @Override
    protected void onResume() {
        super.onResume();
        updateStatusText();
    }

    private void updateStatusText() {
        boolean running = prefs.getBoolean("overlay_running", false);
        if (tvStatus != null) {
            tvStatus.setText("Durum: " + (running ? "Overlay çalışıyor" : "Overlay kapalı"));
        }
    }

    private void updateColorPreview() {
        int color = prefs.getInt("bubble_color", 0xFFFF0000); // Varsayılan kırmızı
        if (colorPreview != null) {
            // Aero teması için gradient drawable oluştur
            android.graphics.drawable.GradientDrawable drawable = new android.graphics.drawable.GradientDrawable();
            drawable.setShape(android.graphics.drawable.GradientDrawable.OVAL);
            drawable.setColor(color);
            drawable.setStroke(2, 0xFFFFFFFF); // Beyaz kenarlık
            colorPreview.setBackgroundDrawable(drawable);
        }
    }

    private void showColorPickerDialog() {
        AlertDialog.Builder builder = new AlertDialog.Builder(this);
        builder.setTitle("Bubble Rengi Seç");

        // Renk paleti oluştur
        GridLayout colorGrid = new GridLayout(this);
        colorGrid.setColumnCount(8);
        colorGrid.setPadding(16, 16, 16, 16);

        // Popüler renkler
        int[] colors = {
            // Kırmızı tonları
            0xFFFF0000, 0xFFFF4444, 0xFFFF6666, 0xFFFF8888,
            // Turuncu tonları
            0xFFFF6600, 0xFFFF8844, 0xFFFFAA66, 0xFFFFCC88,
            // Sarı tonları
            0xFFFFCC00, 0xFFFFDD44, 0xFFFFEE66, 0xFFFFFF88,
            // Yeşil tonları
            0xFF00FF00, 0xFF44FF44, 0xFF66FF66, 0xFF88FF88,
            // Mavi tonları
            0xFF0000FF, 0xFF4444FF, 0xFF6666FF, 0xFF8888FF,
            // Mor tonları
            0xFF6600FF, 0xFF8844FF, 0xFFAA66FF, 0xFFCC88FF,
            // Pembe tonları
            0xFFFF00FF, 0xFFFF44FF, 0xFFFF66FF, 0xFFFF88FF,
            // Gri tonları
            0xFF000000, 0xFF333333, 0xFF666666, 0xFF999999,
            // Beyaz ve açık tonlar
            0xFFFFFFFF, 0xFFFFCCCC, 0xFFFFEECC, 0xFFCCFFCC,
            // Daha fazla renk
            0xFF00FFFF, 0xFF00FFCC, 0xFF00FF99, 0xFF00FF66,
            0xFFFF00CC, 0xFFFF0099, 0xFFFF0066, 0xFFFF0033,
            0xFFCC0000, 0xFF990000, 0xFF660000, 0xFF330000,
            0xFF0000CC, 0xFF000099, 0xFF000066, 0xFF000033,
            0xFF00CC00, 0xFF009900, 0xFF006600, 0xFF003300,
            0xFFCC00CC, 0xFF990099, 0xFF660066, 0xFF330033,
            0xFFCCCC00, 0xFF999900, 0xFF666600, 0xFF333300,
            0xFF00CCCC, 0xFF009999, 0xFF006666, 0xFF003333,
            0xFFFFCCFF, 0xFFFF99FF, 0xFFFF66FF, 0xFFFF33FF,
            0xFFCCFFCC, 0xFF99FF99, 0xFF66FF66, 0xFF33FF33,
            0xFFCCCCFF, 0xFF9999FF, 0xFF6666FF, 0xFF3333FF,
            0xFFFFCCCC, 0xFFFF9999, 0xFFFF6666, 0xFFFF3333,
            0xFFCCFFFF, 0xFF99FFFF, 0xFF66FFFF, 0xFF33FFFF,
            0xFFFFFFCC, 0xFFFFFF99, 0xFFFFFF66, 0xFFFFFF33
        };

        for (int color : colors) {
            View colorView = new View(this);
            int size = 40;
            GridLayout.LayoutParams params = new GridLayout.LayoutParams();
            params.width = size;
            params.height = size;
            params.setMargins(4, 4, 4, 4);
            colorView.setLayoutParams(params);
            colorView.setBackgroundColor(color);
            colorView.setOnClickListener(v -> {
                // Seçilen rengi kaydet
                prefs.edit().putInt("bubble_color", color).apply();
                updateColorPreview();
                
                // Overlay çalışıyorsa rengi güncelle
                if (prefs.getBoolean("overlay_running", false)) {
                    // OverlayService'e renk değişikliğini bildir
                    Intent updateIntent = new Intent("com.floatboxics.nothingnessn.UPDATE_BUBBLE_COLOR");
                    sendBroadcast(updateIntent);
                }
                
                Toast.makeText(this, "Renk değiştirildi!", Toast.LENGTH_SHORT).show();
            });
            colorGrid.addView(colorView);
        }

        // ScrollView içine al
        android.widget.ScrollView scrollView = new android.widget.ScrollView(this);
        scrollView.addView(colorGrid);

        builder.setView(scrollView);
        builder.setNegativeButton("İptal", null);
        builder.show();
    }
}

