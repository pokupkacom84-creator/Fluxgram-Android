package org.telegram.messenger;

import android.content.SharedPreferences;

/**
 * Local settings of the FluxGram mod.
 */
public class FluxGramConfig {

    private static final String PREF_HIDE_TYPING = "fluxgram_hide_typing";
    private static final String PREF_KEEP_OFFLINE = "fluxgram_keep_offline";
    private static final String PREF_SHOW_IDS = "fluxgram_show_ids";

    private static SharedPreferences preferences() {
        return MessagesController.getGlobalMainSettings();
    }

    public static boolean hideTyping() {
        return preferences().getBoolean(PREF_HIDE_TYPING, false);
    }

    public static void setHideTyping(boolean value) {
        preferences().edit().putBoolean(PREF_HIDE_TYPING, value).apply();
    }

    public static boolean keepOffline() {
        return preferences().getBoolean(PREF_KEEP_OFFLINE, false);
    }

    public static void setKeepOffline(boolean value) {
        preferences().edit().putBoolean(PREF_KEEP_OFFLINE, value).apply();
    }

    public static boolean showIds() {
        return preferences().getBoolean(PREF_SHOW_IDS, false);
    }

    public static void setShowIds(boolean value) {
        preferences().edit().putBoolean(PREF_SHOW_IDS, value).apply();
    }

    public static boolean isMenuOptionHidden(int option) {
        return preferences().getBoolean("fluxgram_menu_hide_" + option, false);
    }

    public static void setMenuOptionHidden(int option, boolean hidden) {
        preferences().edit().putBoolean("fluxgram_menu_hide_" + option, hidden).apply();
    }
}
