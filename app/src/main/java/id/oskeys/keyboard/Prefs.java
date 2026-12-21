package id.oskeys.keyboard;

import android.content.Context;
import android.content.SharedPreferences;
import android.content.res.Configuration;

final class Prefs {
    static final String NAME = "oskeys_settings";
    final SharedPreferences store;
    final Context context;
    Prefs(Context c) { context = c; store = c.getSharedPreferences(NAME, Context.MODE_PRIVATE); }
    String glass() { return store.getString("glass", "Frosted"); }
    String profile() { return store.getString("profile", "Normal"); }
    String theme() { String t=store.getString("theme","Hitam"); return "Gelap".equals(t)?"Hitam":"Terang".equals(t)?"Putih":t; }
    String language() { return store.getString("language", "Auto"); }
    int height() { return Math.max(75, Math.min(135, store.getInt("height", 100))); }
    int opacity() { return Math.max(0,Math.min(100,store.getInt("opacity",94))); }
    int keyOpacity() { return Math.max(25,Math.min(100,store.getInt("key_opacity",96))); }
    int waterIntensity() { return Math.max(0,Math.min(100,store.getInt("water_intensity",34))); }
    int fontSize() { return Math.max(16,Math.min(27,store.getInt("font",22))); }
    int radius() { return Math.max(4,Math.min(18,store.getInt("radius",9))); }
    int gap() { return Math.max(1,Math.min(5,store.getInt("gap",2))); }
    int repeatDelay() { return Math.max(200,Math.min(700,store.getInt("repeat_delay",360))); }
    boolean get(String key, boolean fallback) { return store.getBoolean(key, fallback); }
    boolean eco() { return "Hemat".equals(profile()); }
    boolean beta() { return "Beta".equals(profile()); }
    boolean dark() {
        return "Hitam".equals(theme()) || ("Sistem".equals(theme()) &&
            (context.getResources().getConfiguration().uiMode & Configuration.UI_MODE_NIGHT_MASK) != Configuration.UI_MODE_NIGHT_NO);
    }
    void set(String k,String v) { store.edit().putString(k,v).apply(); }
    void set(String k,int v) { store.edit().putInt(k,v).apply(); }
    void set(String k,boolean v) { store.edit().putBoolean(k,v).apply(); }
}
