# FloatBox ICS - ProGuard Rules
# Release build'de servis ve sınıfların korunması için

# OverlayService ve ilgili sınıfları koru
-keep class com.floatboxics.nothingnessn.OverlayService { *; }
-keep class com.floatboxics.nothingnessn.BootReceiver { *; }
-keep class com.floatboxics.nothingnessn.SettingsActivity { *; }
-keep class com.floatboxics.nothingnessn.MainActivity { *; }

# WindowManager ve LayoutParams kullanımını koru
-keep class android.view.WindowManager { *; }
-keep class android.view.WindowManager$LayoutParams { *; }

# SharedPreferences kullanımını koru
-keepclassmembers class * extends android.content.Context {
    android.content.SharedPreferences getSharedPreferences(java.lang.String, int);
}

# Reflection kullanılan sınıflar
-keepattributes *Annotation*
-keepattributes Signature
-keepattributes Exceptions

# Native metodlar
-keepclasseswithmembernames class * {
    native <methods>;
}

# Parcelable
-keep class * implements android.os.Parcelable {
    public static final android.os.Parcelable$Creator *;
}

# Serializable
-keepclassmembers class * implements java.io.Serializable {
    static final long serialVersionUID;
    private static final java.io.ObjectStreamField[] serialPersistentFields;
    private void writeObject(java.io.ObjectOutputStream);
    private void readObject(java.io.ObjectInputStream);
    java.lang.Object writeReplace();
    java.lang.Object readResolve();
}

# R sınıflarını koru
-keepclassmembers class **.R$* {
    public static <fields>;
}

# Layout dosyalarındaki view'lar
-keep class * extends android.view.View {
    public <init>(android.content.Context);
    public <init>(android.content.Context, android.util.AttributeSet);
    public <init>(android.content.Context, android.util.AttributeSet, int);
}

