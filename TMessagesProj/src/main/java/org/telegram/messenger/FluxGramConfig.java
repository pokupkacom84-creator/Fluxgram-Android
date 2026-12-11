package org.telegram.messenger;

import android.content.SharedPreferences;

/**
 * Local settings of the FluxGram mod.
 *
 * Ghost mode options are stored per profile: a common profile that is used as a
 * fallback, plus one profile per Telegram account. This mirrors the account
 * switcher on the Ghost mode screen.
 */
public class FluxGramConfig {

    public static final int PROFILE_COMMON = -1;

    /* Ghost mode option keys */
    public static final String GHOST_ENABLED = "enabled";
    public static final String GHOST_NO_READ = "no_read";
    public static final String GHOST_NO_STORIES = "no_stories";
    public static final String GHOST_NO_ONLINE = "no_online";
    public static final String GHOST_NO_TYPING = "no_typing";
    public static final String GHOST_AUTO_OFFLINE = "auto_offline";
    public static final String GHOST_READ_ON_ACTION = "read_on_action";
    public static final String GHOST_DELAYED_SEND = "delayed_send";
    public static final String GHOST_SILENT = "silent";

    public static final String[] GHOST_MAIN_OPTIONS = {
            GHOST_NO_READ, GHOST_NO_STORIES, GHOST_NO_ONLINE, GHOST_NO_TYPING, GHOST_AUTO_OFFLINE
    };

    private static final String GHOST_PREFIX = "fluxgram_ghost_";
    private static final String GHOST_LOCK_PREFIX = "fluxgram_ghost_lock_";

    private static final String PREF_HIDE_TYPING = "fluxgram_hide_typing";
    private static final String PREF_KEEP_OFFLINE = "fluxgram_keep_offline";
    private static final String PREF_SHOW_IDS = "fluxgram_show_ids";

    private static final String PREF_SPY_SAVE_DELETED = "fluxgram_spy_save_deleted";
    private static final String PREF_SPY_SAVE_EDITS = "fluxgram_spy_save_edits";
    private static final String PREF_SPY_SAVE_READ_DATE = "fluxgram_spy_save_read_date";
    private static final String PREF_SPY_SAVE_LAST_ONLINE = "fluxgram_spy_save_last_online";
    private static final String PREF_SPY_SAVE_ATTACHMENTS = "fluxgram_spy_save_attachments";
    private static final String PREF_SPY_ATTACHMENTS_FOLDER = "fluxgram_spy_attachments_folder";
    private static final String PREF_SPY_CACHE_LIMIT = "fluxgram_spy_cache_limit";

    private static final String PREF_DELETED_SEMI_TRANSPARENT = "fluxgram_deleted_semi";
    private static final String PREF_DELETED_MARKER = "fluxgram_deleted_marker";
    private static final String PREF_DELETED_MARKER_COLOR = "fluxgram_deleted_marker_color";
    private static final String PREF_DELETED_EXCLUDED = "fluxgram_spy_excluded_dialogs";

    private static final String PREF_BACKGROUND_WORK = "fluxgram_background_work";
    private static final String PREF_LOCAL_PREMIUM = "fluxgram_local_premium";
    private static final String PREF_DISABLE_ADS = "fluxgram_disable_ads";
    private static final String PREF_GHOST_STATUS = "fluxgram_ghost_status";

    private static final String PREF_AVATAR_SHAPE = "fluxgram_avatar_shape";

    public static final int MARKER_NONE = 0;
    public static final int MARKER_TRASH = 1;
    public static final int MARKER_CROSS = 2;
    public static final int MARKER_EYE = 3;

    public static final long[] SPY_CACHE_LIMITS = {
            300L * 1024 * 1024,
            1024L * 1024 * 1024,
            2L * 1024 * 1024 * 1024,
            5L * 1024 * 1024 * 1024,
            16L * 1024 * 1024 * 1024,
            -1L
    };

    private static SharedPreferences preferences() {
        return MessagesController.getGlobalMainSettings();
    }

    private static int currentAccount() {
        return UserConfig.selectedAccount;
    }

    /* ------------------------------------------------------------------ */
    /* Appearance                                                          */
    /* ------------------------------------------------------------------ */

    public static boolean showIds() {
        return preferences().getBoolean(PREF_SHOW_IDS, false);
    }

    public static void setShowIds(boolean value) {
        preferences().edit().putBoolean(PREF_SHOW_IDS, value).apply();
    }

    /* Avatar shapes (Material You Expressive 3) */

    public static int avatarShape() {
        int value = preferences().getInt(PREF_AVATAR_SHAPE, FluxGramAvatarShape.SHAPE_CIRCLE);
        return FluxGramAvatarShape.normalize(value);
    }

    public static void setAvatarShape(int value) {
        value = FluxGramAvatarShape.normalize(value);
        preferences().edit().putInt(PREF_AVATAR_SHAPE, value).apply();
        FluxGramAvatarShape.updateMorphScheduling();
        NotificationCenter.getGlobalInstance().postNotificationName(NotificationCenter.didSetNewTheme, false, false);
    }

    /* ------------------------------------------------------------------ */
    /* Ghost mode                                                          */
    /* ------------------------------------------------------------------ */

    private static String ghostKey(String key, int profile) {
        return GHOST_PREFIX + key + (profile == PROFILE_COMMON ? "_common" : "_acc" + profile);
    }

    public static boolean getGhostOption(String key, int profile) {
        return preferences().getBoolean(ghostKey(key, profile), false);
    }

    /** Value of an option for a profile, falling back to the common profile when not set. */
    public static boolean ghostOptionValue(String key, int profile) {
        SharedPreferences prefs = preferences();
        if (prefs.contains(ghostKey(key, profile))) {
            return prefs.getBoolean(ghostKey(key, profile), false);
        }
        return prefs.getBoolean(ghostKey(key, PROFILE_COMMON), false);
    }

    public static void setGhostOption(String key, int profile, boolean value) {
        preferences().edit().putBoolean(ghostKey(key, profile), value).apply();
    }

    public static boolean isGhostOptionLocked(String key, int profile) {
        return preferences().getBoolean(GHOST_LOCK_PREFIX + key + (profile == PROFILE_COMMON ? "_common" : "_acc" + profile), false);
    }

    public static void setGhostOptionLocked(String key, int profile, boolean locked) {
        preferences().edit().putBoolean(GHOST_LOCK_PREFIX + key + (profile == PROFILE_COMMON ? "_common" : "_acc" + profile), locked).apply();
    }

    /** Value of an option for an account, taking the common profile and locks into account. */
    public static boolean ghostOptionEffective(String key, int account) {
        final boolean value = ghostOptionValue(key, account);
        if (key.equals(GHOST_ENABLED) || isGhostOptionLocked(key, account)) {
            return value;
        }
        return ghostOptionValue(GHOST_ENABLED, account) && value;
    }

    public static boolean ghostNoRead() {
        return ghostOptionEffective(GHOST_NO_READ, currentAccount());
    }

    public static boolean ghostNoRead(int account) {
        return ghostOptionEffective(GHOST_NO_READ, account);
    }

    public static boolean ghostNoStories() {
        return ghostOptionEffective(GHOST_NO_STORIES, currentAccount());
    }

    public static boolean ghostNoStories(int account) {
        return ghostOptionEffective(GHOST_NO_STORIES, account);
    }

    public static boolean ghostNoOnline() {
        return ghostOptionEffective(GHOST_NO_ONLINE, currentAccount());
    }

    public static boolean ghostNoOnline(int account) {
        return ghostOptionEffective(GHOST_NO_ONLINE, account);
    }

    public static boolean ghostNoTyping() {
        return ghostOptionEffective(GHOST_NO_TYPING, currentAccount());
    }

    public static boolean ghostNoTyping(int account) {
        return ghostOptionEffective(GHOST_NO_TYPING, account);
    }

    public static boolean ghostAutoOffline() {
        return ghostOptionEffective(GHOST_AUTO_OFFLINE, currentAccount());
    }

    public static boolean ghostAutoOffline(int account) {
        return ghostOptionEffective(GHOST_AUTO_OFFLINE, account);
    }

    public static boolean ghostReadOnAction() {
        return ghostOptionEffective(GHOST_READ_ON_ACTION, currentAccount());
    }

    public static boolean ghostDelayedSend() {
        return ghostOptionEffective(GHOST_DELAYED_SEND, currentAccount());
    }

    public static boolean ghostSendSilent() {
        return ghostOptionEffective(GHOST_SILENT, currentAccount());
    }

    public static boolean ghostEnabled(int account) {
        return ghostOptionEffective(GHOST_ENABLED, account);
    }

    public static int ghostActiveOptions(int profile) {
        int count = 0;
        for (String key : GHOST_MAIN_OPTIONS) {
            if (ghostOptionValue(key, profile)) {
                count++;
            }
        }
        return count;
    }

    /* Legacy shortcuts used by the old settings screen */
    public static boolean legacyHideTyping() {
        return preferences().getBoolean(PREF_HIDE_TYPING, false);
    }

    public static boolean legacyKeepOffline() {
        return preferences().getBoolean(PREF_KEEP_OFFLINE, false);
    }

    public static boolean hideTyping() {
        return legacyHideTyping() || ghostNoTyping();
    }

    public static void setHideTyping(boolean value) {
        preferences().edit().putBoolean(PREF_HIDE_TYPING, value).apply();
    }

    public static boolean keepOffline() {
        return legacyKeepOffline() || ghostNoOnline() || ghostAutoOffline();
    }

    public static void setKeepOffline(boolean value) {
        preferences().edit().putBoolean(PREF_KEEP_OFFLINE, value).apply();
    }

    /* ------------------------------------------------------------------ */
    /* Spy mode                                                            */
    /* ------------------------------------------------------------------ */

    public static boolean spySaveDeleted() {
        return preferences().getBoolean(PREF_SPY_SAVE_DELETED, false);
    }

    public static void setSpySaveDeleted(boolean value) {
        preferences().edit().putBoolean(PREF_SPY_SAVE_DELETED, value).apply();
    }

    public static boolean spySaveEdits() {
        return preferences().getBoolean(PREF_SPY_SAVE_EDITS, false);
    }

    public static void setSpySaveEdits(boolean value) {
        preferences().edit().putBoolean(PREF_SPY_SAVE_EDITS, value).apply();
    }

    public static boolean spySaveReadDate() {
        return preferences().getBoolean(PREF_SPY_SAVE_READ_DATE, false);
    }

    public static void setSpySaveReadDate(boolean value) {
        preferences().edit().putBoolean(PREF_SPY_SAVE_READ_DATE, value).apply();
    }

    public static boolean spySaveLastOnline() {
        return preferences().getBoolean(PREF_SPY_SAVE_LAST_ONLINE, false);
    }

    public static void setSpySaveLastOnline(boolean value) {
        preferences().edit().putBoolean(PREF_SPY_SAVE_LAST_ONLINE, value).apply();
    }

    public static boolean spySaveAttachments() {
        return preferences().getBoolean(PREF_SPY_SAVE_ATTACHMENTS, false);
    }

    public static void setSpySaveAttachments(boolean value) {
        preferences().edit().putBoolean(PREF_SPY_SAVE_ATTACHMENTS, value).apply();
    }

    public static String spyAttachmentsFolder() {
        return preferences().getString(PREF_SPY_ATTACHMENTS_FOLDER, "Saved Attachments");
    }

    public static void setSpyAttachmentsFolder(String value) {
        preferences().edit().putString(PREF_SPY_ATTACHMENTS_FOLDER, value).apply();
    }

    public static long spyCacheLimit() {
        return preferences().getLong(PREF_SPY_CACHE_LIMIT, -1L);
    }

    public static void setSpyCacheLimit(long value) {
        preferences().edit().putLong(PREF_SPY_CACHE_LIMIT, value).apply();
        FluxGramSpyDatabase.enforceLimitAsync();
    }

    public static String[] spyExcludedDialogs() {
        String raw = preferences().getString(PREF_DELETED_EXCLUDED, "");
        if (raw == null || raw.isEmpty()) {
            return new String[0];
        }
        return raw.split(",");
    }

    public static boolean isDialogExcluded(long dialogId) {
        for (String id : spyExcludedDialogs()) {
            try {
                if (Long.parseLong(id.trim()) == dialogId) {
                    return true;
                }
            } catch (Exception ignore) {
            }
        }
        return false;
    }

    public static void setDialogExcluded(long dialogId, boolean excluded) {
        StringBuilder sb = new StringBuilder();
        boolean found = false;
        for (String id : spyExcludedDialogs()) {
            long value;
            try {
                value = Long.parseLong(id.trim());
            } catch (Exception e) {
                continue;
            }
            if (value == dialogId && excluded) {
                found = true;
            }
            if (value == dialogId) {
                continue;
            }
            if (sb.length() != 0) {
                sb.append(',');
            }
            sb.append(value);
        }
        if (excluded && !found) {
            if (sb.length() != 0) {
                sb.append(',');
            }
            sb.append(dialogId);
        }
        preferences().edit().putString(PREF_DELETED_EXCLUDED, sb.toString()).apply();
    }

    /* ------------------------------------------------------------------ */
    /* Deleted message customization                                       */
    /* ------------------------------------------------------------------ */

    public static boolean deletedSemiTransparent() {
        return preferences().getBoolean(PREF_DELETED_SEMI_TRANSPARENT, false);
    }

    public static void setDeletedSemiTransparent(boolean value) {
        preferences().edit().putBoolean(PREF_DELETED_SEMI_TRANSPARENT, value).apply();
    }

    public static int deletedMarker() {
        return preferences().getInt(PREF_DELETED_MARKER, MARKER_TRASH);
    }

    public static void setDeletedMarker(int value) {
        preferences().edit().putInt(PREF_DELETED_MARKER, value).apply();
    }

    public static int deletedMarkerColor() {
        return preferences().getInt(PREF_DELETED_MARKER_COLOR, 0xFFEE4444);
    }

    public static void setDeletedMarkerColor(int value) {
        preferences().edit().putInt(PREF_DELETED_MARKER_COLOR, value).apply();
    }

    /* ------------------------------------------------------------------ */
    /* Useful features                                                     */
    /* ------------------------------------------------------------------ */

    public static boolean backgroundWork() {
        return preferences().getBoolean(PREF_BACKGROUND_WORK, false);
    }

    public static void setBackgroundWork(boolean value) {
        preferences().edit().putBoolean(PREF_BACKGROUND_WORK, value).apply();
        if (value) {
            MessagesController.getGlobalNotificationsSettings().edit().putBoolean("pushService", true).apply();
            ApplicationLoader.startPushService();
        }
    }

    public static boolean localPremium() {
        return preferences().getBoolean(PREF_LOCAL_PREMIUM, false);
    }

    public static void setLocalPremium(boolean value) {
        preferences().edit().putBoolean(PREF_LOCAL_PREMIUM, value).apply();
        NotificationCenter.getGlobalInstance().postNotificationName(NotificationCenter.premiumStatusChangedGlobal);
    }

    public static boolean disableAds() {
        return preferences().getBoolean(PREF_DISABLE_ADS, false);
    }

    public static void setDisableAds(boolean value) {
        preferences().edit().putBoolean(PREF_DISABLE_ADS, value).apply();
    }

    public static boolean ghostStatusInDialogs() {
        return preferences().getBoolean(PREF_GHOST_STATUS, false);
    }

    public static void setGhostStatusInDialogs(boolean value) {
        preferences().edit().putBoolean(PREF_GHOST_STATUS, value).apply();
    }

    /* ------------------------------------------------------------------ */
    /* Message context menu                                                */
    /* ------------------------------------------------------------------ */

    public static boolean isMenuOptionHidden(int option) {
        return preferences().getBoolean("fluxgram_menu_hide_" + option, false);
    }

    public static void setMenuOptionHidden(int option, boolean hidden) {
        preferences().edit().putBoolean("fluxgram_menu_hide_" + option, hidden).apply();
    }
}
