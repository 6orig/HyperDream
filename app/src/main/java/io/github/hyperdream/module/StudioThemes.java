package io.github.hyperdream.module;

import android.content.Context;

/** In-app appearance only. Does not change the system, launcher, or animation hook settings. */
final class StudioThemes {
    static final String MATERIAL = "material", COLOROS = "coloros", GLASS = "glass", XIAOMI = "xiaomi";
    static final String[] IDS = {MATERIAL, COLOROS, GLASS, XIAOMI};
    private StudioThemes() {}
    static String sanitize(String id) {
        for (String candidate : IDS) { if (candidate.equals(id)) return id; }
        return MATERIAL;
    }
    static String read(Context context) {
        return sanitize(context.getSharedPreferences("studio_theme", Context.MODE_PRIVATE).getString("theme", MATERIAL));
    }
    static boolean chosen(Context context) {
        return context.getSharedPreferences("studio_theme", Context.MODE_PRIVATE).contains("theme");
    }
    static void select(Context context, String id) {
        context.getSharedPreferences("studio_theme", Context.MODE_PRIVATE).edit().putString("theme", sanitize(id)).apply();
    }
    static boolean opaque(Context context) {
        return context.getSharedPreferences("studio_theme", Context.MODE_PRIVATE).getBoolean("opaque_glass", false);
    }
    static void opaque(Context context, boolean enabled) {
        context.getSharedPreferences("studio_theme", Context.MODE_PRIVATE).edit().putBoolean("opaque_glass", enabled).apply();
    }
    static int index(String id) {
        for (int i = 0; i < IDS.length; i++) if (IDS[i].equals(id)) return i;
        return 0;
    }
    static int style(String id) {
        switch (sanitize(id)) {
            case COLOROS: return R.style.Theme_HyperDream_ColorOS;
            case GLASS: return R.style.Theme_HyperDream_Glass;
            case XIAOMI: return R.style.Theme_HyperDream_Xiaomi;
            default: return R.style.Theme_HyperDream;
        }
    }
    static String name(Context context, String id) {
        return context.getResources().getStringArray(R.array.studio_theme_names)[index(id)];
    }
}
