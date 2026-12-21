package id.oskeys.keyboard;

import android.content.Context;
import android.content.SharedPreferences;
import android.content.res.Configuration;

final class Prefs {
    static final String NAME = "oskeys_settings";
    final SharedPreferences store;
    final Context context;
    Prefs(Context c) { context = c; store = c.getSharedPreferences(NAME, Context.MODE_PRIVATE); }
    String glass() { return store.getString("glass", "Hybrid"); }
    String profile() { return store.getString("profile", "Normal"); }
    String theme() { return store.getString("theme", "Sistem"); }
    String language() { return store.getString("language", "Auto"); }
    int height() { return Math.max(75, Math.min(135, store.getInt("height", 100))); }
    int brightness() { return Math.max(0, Math.min(100, store.getInt("brightness", 42))); }
    boolean get(String key, boolean fallback) { return store.getBoolean(key, fallback); }
    boolean eco() { return "Hemat".equals(profile()); }
    boolean beta() { return "Beta".equals(profile()); }
    boolean dark() {
        return "Gelap".equals(theme()) || ("Sistem".equals(theme()) &&
            (context.getResources().getConfiguration().uiMode & Configuration.UI_MODE_NIGHT_MASK) != Configuration.UI_MODE_NIGHT_NO);
    }
    void set(String k,String v) { store.edit().putString(k,v).apply(); }
    void set(String k,int v) { store.edit().putInt(k,v).apply(); }
    void set(String k,boolean v) { store.edit().putBoolean(k,v).apply(); }
}
