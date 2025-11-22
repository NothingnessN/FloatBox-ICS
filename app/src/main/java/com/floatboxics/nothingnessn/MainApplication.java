package com.floatboxics.nothingnessn;

import android.content.Context;
import androidx.multidex.MultiDex;
import androidx.multidex.MultiDexApplication;

public class MainApplication extends MultiDexApplication {
    // Bu metod, eski Android sürümlerinde (API < 21) multidex'i etkinleştirmek için KESİNLİKLE gereklidir.
    // Uygulama kodunun geri kalanı yüklenmeden önce çalışır.
    @Override
    protected void attachBaseContext(Context base) {
        super.attachBaseContext(base);
        MultiDex.install(this);
    }
}

