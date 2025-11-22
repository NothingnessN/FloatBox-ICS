package com.floatboxics.nothingnessn;

import android.app.Service;
import android.bluetooth.BluetoothAdapter;
import android.media.AudioManager;
import android.app.NotificationManager;
import android.content.Context;
import android.content.Intent;
import android.graphics.PixelFormat;
import android.net.Uri;
import android.net.wifi.WifiManager;
import android.os.IBinder;
import android.provider.MediaStore;
import android.util.DisplayMetrics;
import android.view.Gravity;
import android.view.LayoutInflater;
import android.view.MotionEvent;
import android.view.View;
import android.view.WindowManager;
import android.view.ViewGroup;
import android.widget.ImageButton;
import android.widget.ImageView;
import android.view.KeyEvent;
import android.os.Handler;
import android.content.SharedPreferences;
import android.graphics.Color;
import android.graphics.drawable.GradientDrawable;
import android.provider.Settings;
import android.content.ContentResolver;
import android.widget.Toast;
import android.net.ConnectivityManager;
import java.lang.reflect.Method;
import android.util.Log;
import android.view.InflateException;
import android.content.res.Resources;
import android.widget.FrameLayout;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.ShapeDrawable;
import android.graphics.drawable.LayerDrawable;
import android.os.Looper;
import android.content.BroadcastReceiver;

public class OverlayService extends Service {
    private WindowManager windowManager;
    private View bubbleView;
    private View menuView;
    private WindowManager.LayoutParams bubbleParams;
    private WindowManager.LayoutParams menuParams;
    private int layoutFlag;
    private boolean menuVisible = false;
    private int initialX, initialY;
    private float initialTouchX, initialTouchY;
    private Handler handler;
    private Runnable hideMenuRunnable;
    private static final int AUTO_HIDE_DELAY = 5000; // 5 saniye
    private BroadcastReceiver colorUpdateReceiver;

    @Override
    public void onCreate() {
        super.onCreate();
        
        // ensure handler uses main looper
        handler = new Handler(Looper.getMainLooper());
        
        windowManager = (WindowManager) getSystemService(WINDOW_SERVICE);
        SharedPreferences prefs = getSharedPreferences("FloatBoxPrefs", Context.MODE_PRIVATE);
        
        if (windowManager == null) {
            prefs.edit().putBoolean("overlay_running", false).apply();
            stopSelf();
            return;
        }

        LayoutInflater inflater = LayoutInflater.from(this);

        // Layout'ları inflate et
        try {
            bubbleView = inflater.inflate(R.layout.bubble_layout, null);
            menuView = inflater.inflate(R.layout.menu_layout, null);
        } catch (Exception e) {
            Log.e("OverlayService", "Layout inflation failed", e);
            prefs.edit().putBoolean("overlay_running", false).apply();
            stopSelf();
            return;
        }

        // Replace the theme-apply + menu add / toggleMenu menuParams creation parts with the updated block below
        try {
            // apply glass background if present
            int glassBg = getResources().getIdentifier("aero_glass_bg", "drawable", getPackageName());
            if (glassBg != 0 && menuView != null) {
                try { menuView.setBackgroundResource(glassBg); } catch (Throwable t) { Log.w("OverlayService","apply glass bg failed", t); }
            }

            // elevation / clipping best-effort
            try {
                if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.LOLLIPOP && menuView != null) {
                    menuView.setElevation(12f * getResources().getDisplayMetrics().density);
                    menuView.setTranslationZ(12f * getResources().getDisplayMetrics().density);
                    try { ((ViewGroup) menuView).setClipToPadding(false); } catch (Throwable t) { /* ignore */ }
                    try { menuView.setClipToOutline(true); } catch (Throwable t) { /* ignore */ }
                }
            } catch (Throwable ignore) {}

            // Create correct window type once and reuse
            if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.O) {
                layoutFlag = WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY;
            } else {
                // use TYPE_PHONE which is more compatible than TYPE_SYSTEM_ALERT on many devices
                layoutFlag = WindowManager.LayoutParams.TYPE_PHONE;
            }

            if (bubbleParams == null) {
                bubbleParams = new WindowManager.LayoutParams(
                    WindowManager.LayoutParams.WRAP_CONTENT,
                    WindowManager.LayoutParams.WRAP_CONTENT,
                    layoutFlag,
                    WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE | WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
                    PixelFormat.TRANSLUCENT
                );
                bubbleParams.gravity = Gravity.TOP | Gravity.LEFT;
                bubbleParams.x = 0;
                bubbleParams.y = 100;
            }

            // apply button drawable to menu buttons AND bubble button
            int btnBg  = getResources().getIdentifier("aero_button_bg", "drawable", getPackageName());
            if (btnBg != 0) {
                if (menuView != null) {
                    int[] ids = new int[] {
                        R.id.btn_wifi, R.id.btn_bt, R.id.btn_music, R.id.btn_camera,
                        R.id.btn_sms, R.id.btn_dial, R.id.btn_data, R.id.btn_rotation,
                        R.id.btn_dnd, R.id.btn_browser, R.id.btn_settings, R.id.btn_data
                    };
                    for (int id : ids) {
                        try {
                            View v = menuView.findViewById(id);
                            if (v != null) v.setBackgroundResource(btnBg);
                        } catch (Throwable t) { /* ignore individual failures */ }
                    }
                }
                if (bubbleView != null) {
                    // Bubble butonuna arkaplanı buradan atamıyoruz. Renk değiştirme fonksiyonu bu işi yapacak.
                }
            }
            Log.d("OverlayService","adding bubbleView with type=" + layoutFlag);
            windowManager.addView(bubbleView, bubbleParams);
            Log.d("OverlayService","bubbleView added successfully");
            prefs.edit().putBoolean("overlay_running", true).apply();
        } catch (SecurityException e) {
            Log.e("OverlayService", "SecurityException: Cannot add view. Is 'Draw over other apps' permission granted?", e);
            prefs.edit().putBoolean("overlay_running", false).apply();
            stopSelf();
        } catch (Exception e) {
            Log.e("OverlayService", "Exception when adding bubbleView to WindowManager", e);
            prefs.edit().putBoolean("overlay_running", false).apply();
            stopSelf();
            return;
        } catch (Throwable themeEx) {
            Log.w("OverlayService","apply aero/glass theme or addView failed", themeEx);
        }

        View bubbleButton = bubbleView.findViewById(R.id.bubble_btn);
        if (bubbleButton == null) {
            // Bubble button bulunamadı, servisi durdur
            prefs.edit().putBoolean("overlay_running", false).apply();
            stopSelf();
            return;
        }

        // Renk değiştirme işlemini, tüm arkaplan atamaları bittikten sonra çağırıyoruz.
        // Bu, Aero temasını ezmemek için tema varlığını kontrol eder.
        updateBubbleColor();
        
        // Touch listener'ı güvenli şekilde ekle
        try {
            bubbleButton.setOnTouchListener(new View.OnTouchListener() {
        private long touchStart;
        private boolean isDragging = false;

        @Override
        public boolean onTouch(View v, MotionEvent event) {
            switch (event.getAction()) {
                case MotionEvent.ACTION_DOWN:
                    touchStart = System.currentTimeMillis();
                    initialX = bubbleParams.x;
                    initialY = bubbleParams.y;
                    initialTouchX = event.getRawX();
                    initialTouchY = event.getRawY();
                    isDragging = false;
                    handler.removeCallbacks(hideMenuRunnable);
                    return true;
                case MotionEvent.ACTION_MOVE:
                    float deltaX = event.getRawX() - initialTouchX;
                    float deltaY = event.getRawY() - initialTouchY;
                    if (Math.abs(deltaX) > 10 || Math.abs(deltaY) > 10) {
                        isDragging = true;
                    }
                    bubbleParams.x = initialX + (int) deltaX;
                    bubbleParams.y = initialY + (int) deltaY;
                    windowManager.updateViewLayout(bubbleView, bubbleParams);
                    return true;
                case MotionEvent.ACTION_UP:
                    long pressTime = System.currentTimeMillis() - touchStart;
                    if (pressTime < 200 && !isDragging) {
                        v.performHapticFeedback(android.view.HapticFeedbackConstants.VIRTUAL_KEY);
                        toggleMenu();
                    } else {
                        snapToEdge();
                    }
                    scheduleAutoHide();
                    return true;
            }
            return false;
        }
            });
        } catch (Exception e) {
            e.printStackTrace();
            // Touch listener eklenemedi ama devam et
        }
        
        // Menu butonlarını bağla - hata olsa bile devam et
        setupMenuButtons();
        
        // Renk güncelleme broadcast receiver'ı kaydet
        colorUpdateReceiver = new BroadcastReceiver() {
            @Override
            public void onReceive(Context context, Intent intent) {
                if ("com.floatboxics.nothingnessn.UPDATE_BUBBLE_COLOR".equals(intent.getAction())) {
                    handler.post(new Runnable() {
                        @Override
                        public void run() {
                            updateBubbleColor();
                        }
                    });
                }
            }
        };
        registerReceiver(colorUpdateReceiver, new android.content.IntentFilter("com.floatboxics.nothingnessn.UPDATE_BUBBLE_COLOR"));
    }
    
    private void setupMenuButtons() {
    if (menuView == null) return;

    final float SCALE_UP = 1.22f;
    final long ANIM_MS = 80;

    // Buton ID'lerini ve gösterilecek harfleri eşleştiren bir Map oluşturalım.
    final java.util.Map<Integer, String> buttonLabels = new java.util.HashMap<>();
    buttonLabels.put(R.id.btn_wifi, "W");
    buttonLabels.put(R.id.btn_bt, "B");
    buttonLabels.put(R.id.btn_music, "♪"); // Müzik için nota ikonu
    buttonLabels.put(R.id.btn_camera, "K");
    buttonLabels.put(R.id.btn_sms, "M");
    buttonLabels.put(R.id.btn_dial, "T");
    buttonLabels.put(R.id.btn_data, "D");
    buttonLabels.put(R.id.btn_rotation, "R");
    buttonLabels.put(R.id.btn_dnd, "S"); // Sessiz
    buttonLabels.put(R.id.btn_browser, "G"); // Google

    final java.util.Map<Integer, Runnable> actions = new java.util.HashMap<>();
    actions.put(R.id.btn_wifi, new Runnable() { public void run() { toggleWifi(); } });
    actions.put(R.id.btn_bt, new Runnable() { public void run() { toggleBluetooth(); } });
    actions.put(R.id.btn_music, new Runnable() { public void run() { sendMediaButton(KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE); } });
    actions.put(R.id.btn_camera, new Runnable() { public void run() { openCamera(); } });
    actions.put(R.id.btn_sms, new Runnable() { public void run() { openSms(); } });
    actions.put(R.id.btn_dial, new Runnable() { public void run() { openDialer(); } });
    actions.put(R.id.btn_data, new Runnable() { public void run() { toggleMobileData(); } });
    actions.put(R.id.btn_rotation, new Runnable() { public void run() { toggleRotation(); } });
    actions.put(R.id.btn_dnd, new Runnable() { public void run() { toggleDoNotDisturb(); } });
    actions.put(R.id.btn_browser, new Runnable() { public void run() { openBrowser(); } });
    actions.put(R.id.btn_settings, new Runnable() { public void run() { openSettings(); } });

    for (final Integer vid : actions.keySet()) {
        final View v = menuView.findViewById(vid);
        final Runnable action = actions.get(vid);
        if (v == null) continue;

        // Buton bir TextView ise, metnini ayarla
        if (v instanceof android.widget.TextView) {
            String label = buttonLabels.get(vid);
            if (label != null) {
                android.widget.TextView tv = (android.widget.TextView) v;
                tv.setText(label);
                tv.setTextColor(Color.BLACK); // Metin rengini siyah yap
            }
        }

        v.setOnTouchListener(new View.OnTouchListener() {
            @Override
            public boolean onTouch(View view, MotionEvent ev) {
                int a = ev.getActionMasked();
                if (a == MotionEvent.ACTION_DOWN) {
                    view.animate().scaleX(SCALE_UP).scaleY(SCALE_UP).setDuration(ANIM_MS).start();
                    return true;
                } else if (a == MotionEvent.ACTION_UP || a == MotionEvent.ACTION_CANCEL) {
                    view.animate().scaleX(1f).scaleY(1f).setDuration(ANIM_MS).start();
                    if (a == MotionEvent.ACTION_UP) {
                        view.performHapticFeedback(android.view.HapticFeedbackConstants.VIRTUAL_KEY);
                        if (action != null) {
                            try { action.run(); } catch (Throwable t) { t.printStackTrace(); }
                        }
                    }
                    return true;
                }
                return false;
            }
        });
    }
}

    @Override
    public void onDestroy() {
        super.onDestroy();
        try {
            if (bubbleView != null) windowManager.removeView(bubbleView);
            if (menuView != null && menuVisible) windowManager.removeView(menuView);
        } catch (Exception e) {
            Log.w("OverlayService", "Error removing views on destroy", e);
        }
        
        // Broadcast receiver'ı kaldır
        if (colorUpdateReceiver != null) {
            try {
                unregisterReceiver(colorUpdateReceiver);
            } catch (Exception e) {
                Log.w("OverlayService", "Error unregistering receiver", e);
            }
        }
        
        SharedPreferences prefs = getSharedPreferences("FloatBoxPrefs", Context.MODE_PRIVATE);
        prefs.edit().putBoolean("overlay_running", false).apply();
        Log.d("OverlayService", "Service destroyed and views removed.");
    }

@Override
public IBinder onBind(Intent intent) {
    return null;
}

// basic helpers / stubs to satisfy references and avoid crashes
private void openSettings() {
    try {
        Intent i = new Intent(Settings.ACTION_SETTINGS);
        i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
        startActivity(i);
    } catch (Exception e) {
        Toast.makeText(this, "Ayarlar açılamıyor", Toast.LENGTH_SHORT).show();
    }
}

private void updateBubbleColor() {
    if (bubbleView == null) return;

    SharedPreferences prefs = getSharedPreferences("FloatBoxPrefs", Context.MODE_PRIVATE);
    // Varsayılan renk olarak kırmızı
    int color = prefs.getInt("bubble_color", 0xFFFF0000);

    // Sadece bubble'ın rengini değiştir, menü butonlarına dokunma
    View bubbleButton = bubbleView.findViewById(R.id.bubble_btn);
    applyColorToView(bubbleButton, color, true);
    
    // Menü butonları şeffaf/aero temasında kalacak, renk değişmeyecek
}

private void applyColorToView(View view, int color, boolean isBubble) {
    if (view == null) return;
    try {
        Drawable currentBackground = view.getBackground();
        GradientDrawable newDrawable;

        if (currentBackground instanceof GradientDrawable) {
            // Eğer mevcut arkaplan zaten bir GradientDrawable ise, onu kullan ve rengini değiştir.
            newDrawable = (GradientDrawable) currentBackground.mutate();
        } else {
            // Değilse veya null ise, yeni bir tane oluştur.
            newDrawable = new GradientDrawable();
        }

        // Şekli ve rengi ayarla
        newDrawable.setShape(isBubble ? GradientDrawable.OVAL : GradientDrawable.RECTANGLE);
        newDrawable.setColor(color);
        if (isBubble) {
            newDrawable.setStroke(2, Color.WHITE); // Bubble için beyaz kenarlık
        }

        // EN BASİT VE GARANTİ ÇÖZÜM: Her zaman eski ve uyumlu metodu kullan.
        // Bu metod "deprecated" (kullanımdan kaldırılmış) olsa da, hem eski hem yeni tüm API seviyelerinde çalışır.
        view.setBackgroundDrawable(newDrawable);

    } catch (Throwable e) {
        Log.e("OverlayService", "Görünüme renk uygulanamadı", e);
    }
}

// Replace existing toggleMenu() with animated show/hide that enhances "glass" feeling:
private void toggleMenu() {
    if (menuView == null || windowManager == null) return;
    try {
        if (menuVisible) {
            // animate hide then remove
            try {
                menuView.animate().alpha(0f).scaleX(0.9f).scaleY(0.9f).setDuration(160).withEndAction(new Runnable() {
                    @Override public void run() {
                        try { windowManager.removeView(menuView); } catch (Throwable t) { /* ignore */ }
                    }
                }).start();
            } catch (Throwable t) {
                try { windowManager.removeView(menuView); } catch (Throwable ex) { /* ignore */ }
            }
            menuVisible = false;
        } else {
            // ensure layout params exist and initial state for animation
            if (menuParams == null) {
                // fallback: create sensible params near bubble
                menuParams = new WindowManager.LayoutParams(
                    WindowManager.LayoutParams.WRAP_CONTENT,
                    WindowManager.LayoutParams.WRAP_CONTENT,
                    layoutFlag, // <-- use computed layoutFlag compatible with device
                    WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE | WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
                    PixelFormat.TRANSLUCENT);
                menuParams.gravity = Gravity.TOP | Gravity.LEFT;
                menuParams.x = bubbleParams != null ? bubbleParams.x : 100;
                menuParams.y = bubbleParams != null ? bubbleParams.y + 60 : 100;
            }
            // prepare animation start state
            menuView.setAlpha(0f);
            menuView.setScaleX(0.92f);
            menuView.setScaleY(0.92f);
            try {
                windowManager.addView(menuView, menuParams);
            } catch (IllegalStateException ise) {
                // already added? ignore
            } catch (Throwable t) {
                Log.w("OverlayService","addView(menuView) failed", t);
                return;
            }

            // subtle entrance animation (fade + scale + slight overshoot)
            menuView.animate().alpha(1f).scaleX(1f).scaleY(1f).setDuration(200).setStartDelay(10).start();
            menuVisible = true;
        }
    } catch (Exception e) {
        Log.w("OverlayService", "toggleMenu failed", e);
    }
}

private void snapToEdge() {
    if (bubbleParams == null) return;
    try {
        DisplayMetrics dm = getResources().getDisplayMetrics();
        int mid = dm.widthPixels / 2;
        if (bubbleParams.x <= mid) {
            bubbleParams.x = 0;
        } else {
            bubbleParams.x = dm.widthPixels;
        }
        if (windowManager != null && bubbleView != null) {
            windowManager.updateViewLayout(bubbleView, bubbleParams);
        }
    } catch (Exception e) {
        Log.w("OverlayService", "snapToEdge failed", e);
    }
}

private void scheduleAutoHide() {
    // AUTO-HIDE KAPATILDI: Menü artık otomatik kapanmayacak.
    // Kullanıcı tekrar balona bastığında toggleMenu() ile kapanacak.
    // Eğer ileride tekrar auto-hide isterseniz, buraya handler.postDelayed(...) ekleyin.
}

// action stubs for menu buttons (minimal, safe implementations)
private void toggleWifi() {
    try {
        WifiManager wm = (WifiManager) getApplicationContext().getSystemService(Context.WIFI_SERVICE);
        if (wm != null) {
            boolean newState = !wm.isWifiEnabled();
            wm.setWifiEnabled(newState);
            Toast.makeText(this, "Wi‑Fi " + (newState ? "açıldı" : "kapatıldı"), Toast.LENGTH_SHORT).show();
        }
    } catch (Exception e) {
        Log.w("OverlayService", "toggleWifi failed", e);
        Toast.makeText(this, "Wi‑Fi değiştirilemedi", Toast.LENGTH_SHORT).show();
    }
}

private void toggleBluetooth() {
    try {
        BluetoothAdapter ba = BluetoothAdapter.getDefaultAdapter();
        if (ba != null) {
            boolean prev = ba.isEnabled();
            if (prev) ba.disable(); else ba.enable();
            Toast.makeText(this, "Bluetooth " + (prev ? "kapatıldı" : "açıldı"), Toast.LENGTH_SHORT).show();
        }
    } catch (Exception e) {
        Log.w("OverlayService", "toggleBluetooth failed", e);
        Toast.makeText(this, "Bluetooth değiştirilemedi", Toast.LENGTH_SHORT).show();
    }
}

private void sendMediaButton(int keyCode) {
    Log.d("OverlayService", "sendMediaButton: " + keyCode);
    // AudioManager kullanmak yerine, daha geniş uyumluluk için Intent göndermek
    // genellikle daha güvenilirdir.
    try {
        Intent downIntent = new Intent(Intent.ACTION_MEDIA_BUTTON);
        downIntent.putExtra(Intent.EXTRA_KEY_EVENT, new KeyEvent(KeyEvent.ACTION_DOWN, keyCode));
        sendBroadcast(downIntent);

        Intent upIntent = new Intent(Intent.ACTION_MEDIA_BUTTON);
        upIntent.putExtra(Intent.EXTRA_KEY_EVENT, new KeyEvent(KeyEvent.ACTION_UP, keyCode));
        sendBroadcast(upIntent);
    } catch (Exception e) {
        Log.e("OverlayService", "sendMediaButton failed", e);
        Toast.makeText(this, "Müzik kontrolü başarısız", Toast.LENGTH_SHORT).show();
    }
}

private void openCamera() {
    try {
        Intent intent = new Intent(MediaStore.ACTION_IMAGE_CAPTURE);
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
        startActivity(intent);
    } catch (Exception e) {
        Toast.makeText(this, "Kamera açılamıyor", Toast.LENGTH_SHORT).show();
    }
}

private void openSms() {
    try {
        Intent intent = new Intent(Intent.ACTION_SENDTO, Uri.parse("smsto:"));
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
        startActivity(intent);
    } catch (Exception e) {
        Toast.makeText(this, "SMS uygulaması açılamıyor", Toast.LENGTH_SHORT).show();
    }
}

private void openDialer() {
    try {
        Intent intent = new Intent(Intent.ACTION_DIAL);
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
        startActivity(intent);
    } catch (Exception e) {
        Toast.makeText(this, "Telefon uygulaması açılamıyor", Toast.LENGTH_SHORT).show();
    }
}

private void openBrowser() {
    try {
        Intent intent = new Intent(Intent.ACTION_VIEW, Uri.parse("https://www.google.com"));
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
        startActivity(intent);
    } catch (Exception e) {
        Toast.makeText(this, "Tarayıcı açılamıyor", Toast.LENGTH_SHORT).show();
    }
}

private void toggleMobileData() {
    try {
        ConnectivityManager cm = (ConnectivityManager) getSystemService(Context.CONNECTIVITY_SERVICE);
        if (cm != null) {
            try {
                Method m = cm.getClass().getDeclaredMethod("getMobileDataEnabled");
                m.setAccessible(true);
                boolean enabled = (Boolean) m.invoke(cm);

                Method setMethod = cm.getClass().getDeclaredMethod("setMobileDataEnabled", boolean.class);
                setMethod.setAccessible(true);
                setMethod.invoke(cm, !enabled);

                Toast.makeText(this, "Mobil veri " + (!enabled ? "açıldı" : "kapatıldı"), Toast.LENGTH_SHORT).show();
                return;
            } catch (NoSuchMethodException nsme) {
                // reflection not available -> fallthrough to open settings
            } catch (Throwable t) {
                Log.w("OverlayService","reflection toggleMobileData failed", t);
            }
        }
    } catch (Throwable t) {
        Log.w("OverlayService","toggleMobileData error", t);
    }

    try {
        Intent intent = new Intent(Settings.ACTION_DATA_ROAMING_SETTINGS);
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
        startActivity(intent);
        Toast.makeText(this, "Mobil veri programatik olarak değiştirilemiyor; lütfen ayarlardan yapın.", Toast.LENGTH_LONG).show();
    } catch (Exception e) {
        try {
            Intent intent = new Intent(Settings.ACTION_WIRELESS_SETTINGS);
            intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            startActivity(intent);
            Toast.makeText(this, "Mobil veri ayarları açılamadı; lütfen Ayarlar > Ağ kısmına gidin.", Toast.LENGTH_LONG).show();
        } catch (Exception ex) {
            Toast.makeText(this, "Mobil veri ayarlarına ulaşılamıyor", Toast.LENGTH_SHORT).show();
        }
    }
}

private void toggleDoNotDisturb() {
    try {
        NotificationManager nm = (NotificationManager) getSystemService(Context.NOTIFICATION_SERVICE);
        if (nm == null) {
            Toast.makeText(this, "DND yöneticisi bulunamadı", Toast.LENGTH_SHORT).show();
            return;
        }

        if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.M) {
            if (!nm.isNotificationPolicyAccessGranted()) {
                Intent intent = new Intent(Settings.ACTION_NOTIFICATION_POLICY_ACCESS_SETTINGS);
                intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
                startActivity(intent);
                Toast.makeText(this, "Rahatsız Etme izni gerekli. Açılan ekranda uygulamaya izin verin.", Toast.LENGTH_LONG).show();
                return;
            }

            int cur = nm.getCurrentInterruptionFilter();
            if (cur == NotificationManager.INTERRUPTION_FILTER_ALL) {
                nm.setInterruptionFilter(NotificationManager.INTERRUPTION_FILTER_NONE);
                Toast.makeText(this, "Rahatsız Etme açıldı", Toast.LENGTH_SHORT).show();
            } else {
                nm.setInterruptionFilter(NotificationManager.INTERRUPTION_FILTER_ALL);
                Toast.makeText(this, "Rahatsız Etme kapatıldı", Toast.LENGTH_SHORT).show();
            }
            return;
        } else {
            Toast.makeText(this, "DND programatik olarak desteklenmiyor (eski Android).", Toast.LENGTH_SHORT).show();
        }
    } catch (Throwable t) {
        Log.w("OverlayService","toggleDoNotDisturb failed", t);
        Toast.makeText(this, "DND değiştirilemedi: " + t.getMessage(), Toast.LENGTH_SHORT).show();
    }
}

private void toggleRotation() {
    try {
        ContentResolver cr = getContentResolver();
        int cur = 0;
        try {
            cur = Settings.System.getInt(cr, Settings.System.ACCELEROMETER_ROTATION);
        } catch (Settings.SettingNotFoundException e) {
            cur = 0;
        }
        int next = (cur == 0) ? 1 : 0;
        boolean ok = Settings.System.putInt(cr, Settings.System.ACCELEROMETER_ROTATION, next);
        if (ok) {
            Toast.makeText(this, "Ekran yönü " + (next == 1 ? "otomatik açıldı" : "kilitlendi"), Toast.LENGTH_SHORT).show();
            return;
        }

        // Eğer putInt başarısız olduysa ve API >= M ise kullanıcıya izin ekranını aç
        if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.M) {
            try {
                Intent intent = new Intent(Settings.ACTION_MANAGE_WRITE_SETTINGS, Uri.parse("package:" + getPackageName()));
                intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
                startActivity(intent);
                Toast.makeText(this, "Ekran yönü değiştirilemiyor. Açılan ekranda 'Sistem ayarlarını değiştir' iznini verin.", Toast.LENGTH_LONG).show();
            } catch (Exception ex) {
                Toast.makeText(this, "Ekran yönü ayarları açılamıyor", Toast.LENGTH_SHORT).show();
            }
        } else {
            Toast.makeText(this, "Ekran yönü değiştirilemedi", Toast.LENGTH_SHORT).show();
        }
    } catch (Throwable t) {
        Log.w("OverlayService", "toggleRotation failed", t);
        Toast.makeText(this, "Ekran yönü değiştirilemedi", Toast.LENGTH_SHORT).show();
    }
}

// ensure class ends
}
