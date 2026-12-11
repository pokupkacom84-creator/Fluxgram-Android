package org.telegram.ui.ActionBar;

import android.content.Context;
import android.content.res.Resources;
import android.os.Build;

import org.telegram.messenger.ApplicationLoader;
import org.telegram.messenger.FileLog;

import java.io.File;
import java.io.FileOutputStream;
import java.io.OutputStreamWriter;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Material You 3 (Material Design 3 / Material Expressive) themes for FluxGram.
 *
 * <p>Builds light &amp; dark Material 3 color schemes. On Android 12+ the scheme
 * is derived from the system dynamic-color palette ("Material You", wallpaper
 * based); on older versions the Material 3 baseline palette is used. Schemes
 * are rendered to {@code .attheme} files and registered as built-in themes.</p>
 */
public final class MaterialYouTheme {

    public static final String NAME_LIGHT = "Material You 3";
    public static final String NAME_DARK = "Material You 3 Dark";

    private static final String FILE_LIGHT = "material_you_3_light.attheme";
    private static final String FILE_DARK = "material_you_3_dark.attheme";

    /* ------------------------------------------------------------------ */
    /* Registration                                                        */
    /* ------------------------------------------------------------------ */

    public static void register(ArrayList<Theme.ThemeInfo> themes, HashMap<String, Theme.ThemeInfo> themesDict) {
        Context context = ApplicationLoader.applicationContext;
        try {
            File dir = context != null ? context.getFilesDir() : null;
            if (dir == null) return;
            if (!dir.exists()) dir.mkdirs();

            Scheme lightScheme = lightScheme(context);
            Scheme darkScheme = darkScheme(context);

            File lightFile = new File(dir, FILE_LIGHT);
            File darkFile = new File(dir, FILE_DARK);
            writeThemeFile(lightFile, lightScheme, false);
            writeThemeFile(darkFile, darkScheme, true);

            Theme.ThemeInfo light = new Theme.ThemeInfo();
            light.name = NAME_LIGHT;
            light.pathToFile = lightFile.getAbsolutePath();
            light.sortIndex = 6;
            light.setPreviewBackgroundColor(lightScheme.surfaceContainerLow);
            light.setPreviewInColor(lightScheme.surfaceContainerHigh);
            light.setPreviewOutColor(lightScheme.primaryContainer);
            themes.add(light);
            themesDict.put(NAME_LIGHT, light);

            Theme.ThemeInfo dark = new Theme.ThemeInfo();
            dark.name = NAME_DARK;
            dark.pathToFile = darkFile.getAbsolutePath();
            dark.sortIndex = 7;
            dark.setPreviewBackgroundColor(darkScheme.surfaceContainerLow);
            dark.setPreviewInColor(darkScheme.surfaceContainerHigh);
            dark.setPreviewOutColor(darkScheme.primaryContainer);
            themes.add(dark);
            themesDict.put(NAME_DARK, dark);
        } catch (Throwable e) {
            FileLog.e(e);
        }
    }

    /** Regenerate the generated Material You themes from the current system palette. */
    public static void refresh() {
        Context context = ApplicationLoader.applicationContext;
        if (context == null) return;
        try {
            File dir = context.getFilesDir();
            if (dir == null) return;
            writeThemeFile(new File(dir, FILE_LIGHT), lightScheme(context), false);
            writeThemeFile(new File(dir, FILE_DARK), darkScheme(context), true);
        } catch (Throwable e) {
            FileLog.e(e);
        }
    }

    /** Regenerate if {@code themeInfo} is one of the Material You themes. */
    public static void refresh(Theme.ThemeInfo themeInfo) {
        if (themeInfo == null) return;
        if (NAME_LIGHT.equals(themeInfo.name) || NAME_DARK.equals(themeInfo.name)) {
            refresh();
        }
    }

    /* ------------------------------------------------------------------ */
    /* Scheme                                                              */
    /* ------------------------------------------------------------------ */

    private static final class Scheme {
        int primary, onPrimary, primaryContainer, onPrimaryContainer;
        int secondary, onSecondary, secondaryContainer, onSecondaryContainer;
        int tertiary, onTertiary, tertiaryContainer, onTertiaryContainer;
        int error, onError, errorContainer, onErrorContainer;
        int background, onBackground;
        int surface, onSurface, surfaceVariant, onSurfaceVariant;
        int surfaceContainerLowest, surfaceContainerLow, surfaceContainer, surfaceContainerHigh, surfaceContainerHighest;
        int outline, outlineVariant, shadow, scrim;
        int inverseSurface, inverseOnSurface, inversePrimary;
    }

    /* Material 3 baseline palette (fallback when no system dynamic colors). */

    private static Scheme lightScheme(Context context) {
        Scheme s = new Scheme();
        boolean dynamic = hasDynamicColor(context);
        Context c = context;

        // tonal palette shades (system dynamic on Android 12+, baseline otherwise)
        int a1_0   = dynamic ? sys(c, android.R.color.system_accent1_0,   0xFFFFFFFF) : 0xFFFFFFFF;
        int a1_50  = dynamic ? sys(c, android.R.color.system_accent1_50,  0xFFF6EDFF) : 0xFFF6EDFF;
        int a1_100 = dynamic ? sys(c, android.R.color.system_accent1_100, 0xFFEADDFF) : 0xFFEADDFF;
        int a1_200 = dynamic ? sys(c, android.R.color.system_accent1_200, 0xFFD0BCFF) : 0xFFD0BCFF;
        int a1_600 = dynamic ? sys(c, android.R.color.system_accent1_600, 0xFF6750A4) : 0xFF6750A4;
        int a1_700 = dynamic ? sys(c, android.R.color.system_accent1_700, 0xFF4F378B) : 0xFF4F378B;
        int a1_800 = dynamic ? sys(c, android.R.color.system_accent1_800, 0xFF381E72) : 0xFF381E72;
        int a1_900 = dynamic ? sys(c, android.R.color.system_accent1_900, 0xFF21005D) : 0xFF21005D;

        int a2_0   = dynamic ? sys(c, android.R.color.system_accent2_0,   0xFFFFFFFF) : 0xFFFFFFFF;
        int a2_100 = dynamic ? sys(c, android.R.color.system_accent2_100, 0xFFE8DEF8) : 0xFFE8DEF8;
        int a2_600 = dynamic ? sys(c, android.R.color.system_accent2_600, 0xFF625B71) : 0xFF625B71;
        int a2_700 = dynamic ? sys(c, android.R.color.system_accent2_700, 0xFF4A4458) : 0xFF4A4458;
        int a2_900 = dynamic ? sys(c, android.R.color.system_accent2_900, 0xFF1D192B) : 0xFF1D192B;

        int a3_0   = dynamic ? sys(c, android.R.color.system_accent3_0,   0xFFFFFFFF) : 0xFFFFFFFF;
        int a3_100 = dynamic ? sys(c, android.R.color.system_accent3_100, 0xFFFFD8E4) : 0xFFFFD8E4;
        int a3_600 = dynamic ? sys(c, android.R.color.system_accent3_600, 0xFF7D5260) : 0xFF7D5260;
        int a3_700 = dynamic ? sys(c, android.R.color.system_accent3_700, 0xFF633B48) : 0xFF633B48;
        int a3_900 = dynamic ? sys(c, android.R.color.system_accent3_900, 0xFF31111D) : 0xFF31111D;

        int n1_0   = dynamic ? sys(c, android.R.color.system_neutral1_0,   0xFFFFFFFF) : 0xFFFFFFFF;
        int n1_10  = dynamic ? sys(c, android.R.color.system_neutral1_10,  0xFFFBFBFE) : 0xFFFFFBFE;
        int n1_50  = dynamic ? sys(c, android.R.color.system_neutral1_50,  0xFFF6F4F9) : 0xFFFFFBFE;
        int n1_100 = dynamic ? sys(c, android.R.color.system_neutral1_100, 0xFFECE9EE) : 0xFFF3EDF7;
        int n1_200 = dynamic ? sys(c, android.R.color.system_neutral1_200, 0xFFD9D7DC) : 0xFFE7E0EC;
        int n1_900 = dynamic ? sys(c, android.R.color.system_neutral1_900, 0xFF1C1B1F) : 0xFF1C1B1F;

        int n2_100 = dynamic ? sys(c, android.R.color.system_neutral2_100, 0xFFEFF0F6) : 0xFFE7E0EC;
        int n2_200 = dynamic ? sys(c, android.R.color.system_neutral2_200, 0xFFD9DAE0) : 0xFFCAC4D0;
        int n2_500 = dynamic ? sys(c, android.R.color.system_neutral2_500, 0xFF8E8F96) : 0xFF79747E;
        int n2_600 = dynamic ? sys(c, android.R.color.system_neutral2_600, 0xFF6F7077) : 0xFF79747E;
        int n2_700 = dynamic ? sys(c, android.R.color.system_neutral2_700, 0xFF55565D) : 0xFF49454F;
        int n2_900 = dynamic ? sys(c, android.R.color.system_neutral2_900, 0xFF1B1C21) : 0xFF49454F;

        s.primary = a1_600;
        s.onPrimary = a1_0;
        s.primaryContainer = a1_100;
        s.onPrimaryContainer = a1_900;
        s.secondary = a2_600;
        s.onSecondary = a2_0;
        s.secondaryContainer = a2_100;
        s.onSecondaryContainer = a2_900;
        s.tertiary = a3_600;
        s.onTertiary = a3_0;
        s.tertiaryContainer = a3_100;
        s.onTertiaryContainer = a3_900;
        s.error = 0xFFB3261E;
        s.onError = 0xFFFFFFFF;
        s.errorContainer = 0xFFF9DEDC;
        s.onErrorContainer = 0xFF410E0B;
        s.background = n1_10;
        s.onBackground = n1_900;
        s.surface = n1_50;
        s.onSurface = n1_900;
        s.surfaceVariant = n2_100;
        s.onSurfaceVariant = n2_700;
        s.surfaceContainerLowest = n1_0;
        s.surfaceContainerLow = n1_50;
        s.surfaceContainer = n1_100;
        s.surfaceContainerHigh = n2_100;
        s.surfaceContainerHighest = n2_200;
        s.outline = n2_500;
        s.outlineVariant = n2_200;
        s.shadow = 0xFF000000;
        s.scrim = 0xFF000000;
        s.inverseSurface = n1_900;
        s.inverseOnSurface = n1_50;
        s.inversePrimary = a1_200;
        return s;
    }

    private static Scheme darkScheme(Context context) {
        Scheme s = new Scheme();
        boolean dynamic = hasDynamicColor(context);
        Context c = context;

        int a1_100 = dynamic ? sys(c, android.R.color.system_accent1_100, 0xFFEADDFF) : 0xFFEADDFF;
        int a1_200 = dynamic ? sys(c, android.R.color.system_accent1_200, 0xFFD0BCFF) : 0xFFD0BCFF;
        int a1_800 = dynamic ? sys(c, android.R.color.system_accent1_800, 0xFF381E72) : 0xFF381E72;
        int a1_700 = dynamic ? sys(c, android.R.color.system_accent1_700, 0xFF4F378B) : 0xFF4F378B;

        int a2_100 = dynamic ? sys(c, android.R.color.system_accent2_100, 0xFFE8DEF8) : 0xFFE8DEF8;
        int a2_200 = dynamic ? sys(c, android.R.color.system_accent2_200, 0xFFCCC2DC) : 0xFFCCC2DC;
        int a2_800 = dynamic ? sys(c, android.R.color.system_accent2_800, 0xFF332D41) : 0xFF332D41;
        int a2_700 = dynamic ? sys(c, android.R.color.system_accent2_700, 0xFF4A4458) : 0xFF4A4458;

        int a3_100 = dynamic ? sys(c, android.R.color.system_accent3_100, 0xFFFFD8E4) : 0xFFFFD8E4;
        int a3_200 = dynamic ? sys(c, android.R.color.system_accent3_200, 0xFFEFB8C8) : 0xFFEFB8C8;
        int a3_800 = dynamic ? sys(c, android.R.color.system_accent3_800, 0xFF492532) : 0xFF492532;
        int a3_700 = dynamic ? sys(c, android.R.color.system_accent3_700, 0xFF633B48) : 0xFF633B48;

        int n1_900 = dynamic ? sys(c, android.R.color.system_neutral1_900, 0xFF1C1B1F) : 0xFF1C1B1F;
        int n1_800 = dynamic ? sys(c, android.R.color.system_neutral1_800, 0xFF313033) : 0xFF313033;
        int n1_700 = dynamic ? sys(c, android.R.color.system_neutral1_700, 0xFF484649) : 0xFF484649;
        int n1_600 = dynamic ? sys(c, android.R.color.system_neutral1_600, 0xFF605D62) : 0xFF605D62;
        int n1_100 = dynamic ? sys(c, android.R.color.system_neutral1_100, 0xFFE6E1E5) : 0xFFE6E1E5;
        int n1_50  = dynamic ? sys(c, android.R.color.system_neutral1_50,  0xFFF6F4F9) : 0xFFF6F4F9;

        int n2_200 = dynamic ? sys(c, android.R.color.system_neutral2_200, 0xFFCAC4D0) : 0xFFCAC4D0;
        int n2_400 = dynamic ? sys(c, android.R.color.system_neutral2_400, 0xFF8E8F96) : 0xFF938F99;
        int n2_700 = dynamic ? sys(c, android.R.color.system_neutral2_700, 0xFF55565D) : 0xFF49454F;

        s.primary = a1_200;
        s.onPrimary = a1_800;
        s.primaryContainer = a1_700;
        s.onPrimaryContainer = a1_100;
        s.secondary = a2_200;
        s.onSecondary = a2_800;
        s.secondaryContainer = a2_700;
        s.onSecondaryContainer = a2_100;
        s.tertiary = a3_200;
        s.onTertiary = a3_800;
        s.tertiaryContainer = a3_700;
        s.onTertiaryContainer = a3_100;
        s.error = 0xFFF2B8B5;
        s.onError = 0xFF601410;
        s.errorContainer = 0xFF8C1D18;
        s.onErrorContainer = 0xFFF9DEDC;
        s.background = n1_900;
        s.onBackground = n1_100;
        s.surface = n1_900;
        s.onSurface = n1_100;
        s.surfaceVariant = n2_700;
        s.onSurfaceVariant = n2_200;
        s.surfaceContainerLowest = n1_900;
        s.surfaceContainerLow = n1_800;
        s.surfaceContainer = n1_700;
        s.surfaceContainerHigh = n1_600;
        s.surfaceContainerHighest = dynamic
                ? sys(c, android.R.color.system_neutral1_500, 0xFF484649)
                : 0xFF484649;
        s.outline = n2_400;
        s.outlineVariant = n2_700;
        s.shadow = 0xFF000000;
        s.scrim = 0xFF000000;
        s.inverseSurface = n1_100;
        s.inverseOnSurface = n1_900;
        s.inversePrimary = a1_800;
        return s;
    }

    /* ------------------------------------------------------------------ */
    /* Telegram key mapping                                                */
    /* ------------------------------------------------------------------ */

    private static void writeThemeFile(File file, Scheme s, boolean dark) throws Exception {
        Map<String, Integer> colors = new LinkedHashMap<>();

        int primary = s.primary;
        int onSurface = s.onSurface;
        int onSurfaceVariant = s.onSurfaceVariant;
        int surface = s.surface;
        int surfaceContainer = s.surfaceContainer;
        int surfaceContainerLow = s.surfaceContainerLow;
        int surfaceContainerHigh = s.surfaceContainerHigh;
        int outlineVariant = s.outlineVariant;

        /* Core pages */
        colors.put("windowBackgroundWhite", surfaceContainerLow);
        colors.put("windowBackgroundGray", s.background);
        colors.put("windowBackgroundWhiteBlackText", onSurface);
        colors.put("windowBackgroundWhiteGrayText", onSurfaceVariant);
        colors.put("windowBackgroundWhiteGrayText2", onSurfaceVariant);
        colors.put("windowBackgroundWhiteGrayText3", onSurfaceVariant);
        colors.put("windowBackgroundWhiteGrayText4", onSurfaceVariant);
        colors.put("windowBackgroundWhiteGrayText5", onSurfaceVariant);
        colors.put("windowBackgroundWhiteHintText", onSurfaceVariant);
        colors.put("windowBackgroundWhiteValueText", onSurface);
        colors.put("windowBackgroundWhiteBlueText", primary);
        colors.put("windowBackgroundWhiteBlueText2", primary);
        colors.put("windowBackgroundWhiteBlueText3", primary);
        colors.put("windowBackgroundWhiteBlueText4", primary);
        colors.put("windowBackgroundWhiteBlueText5", primary);
        colors.put("windowBackgroundWhiteBlueIcon", primary);
        colors.put("windowBackgroundWhiteBlueButton", primary);
        colors.put("windowBackgroundWhiteGrayIcon", onSurfaceVariant);
        colors.put("windowBackgroundWhiteLinkText", primary);
        colors.put("windowBackgroundWhiteLinkSelection", alpha(primary, 0x33));
        colors.put("windowBackgroundWhiteInputField", outlineVariant);
        colors.put("windowBackgroundWhiteInputFieldActivated", primary);

        /* Action bar: stock Android activity style */
        colors.put("actionBarDefault", surfaceContainer);
        colors.put("actionBarDefaultTitle", onSurface);
        colors.put("actionBarDefaultIcon", onSurface);
        colors.put("actionBarDefaultSubtitle", onSurfaceVariant);
        colors.put("actionBarDefaultSelector", alpha(primary, 0x1F));
        colors.put("actionBarWhiteSelector", alpha(primary, 0x1F));
        colors.put("actionBarDefaultArchived", surfaceContainer);
        colors.put("actionBarDefaultArchivedIcon", onSurfaceVariant);
        colors.put("actionBarDefaultArchivedTitle", onSurface);
        colors.put("actionBarDefaultSearch", onSurface);
        colors.put("actionBarDefaultSearchPlaceholder", onSurfaceVariant);
        colors.put("actionBarTabActiveText", primary);
        colors.put("actionBarTabUnactiveText", onSurfaceVariant);
        colors.put("actionBarTabLine", primary);

        /* Dividers / lists */
        colors.put("divider", outlineVariant);
        colors.put("listSelectorSDK21", alpha(primary, 0x1F));
        colors.put("dialogGrayLine", outlineVariant);
        colors.put("dialogShadowLine", outlineVariant);
        colors.put("dialogCardShadow", alpha(0xFF000000, dark ? 0x55 : 0x22));

        /* Dialogs */
        colors.put("dialogBackground", surfaceContainerHigh);
        colors.put("dialogBackgroundGray", surfaceContainer);
        colors.put("dialogTextBlack", onSurface);
        colors.put("dialogTextGray", onSurfaceVariant);
        colors.put("dialogTextGray2", onSurfaceVariant);
        colors.put("dialogTextGray3", onSurfaceVariant);
        colors.put("dialogTextBlue", primary);
        colors.put("dialogTextLink", primary);
        colors.put("dialogLinkSelection", alpha(primary, 0x33));
        colors.put("dialogButton", primary);
        colors.put("dialogButtonSelector", alpha(primary, 0x1F));
        colors.put("dialogIcon", onSurfaceVariant);
        colors.put("dialogCheckboxSquareBackground", primary);
        colors.put("dialogCheckboxSquareCheck", s.onPrimary);
        colors.put("dialogCheckboxSquareUnchecked", outlineVariant);
        colors.put("dialogCheckboxSquareDisabled", outlineVariant);
        colors.put("dialogRoundCheckBox", primary);
        colors.put("dialogRoundCheckBoxCheck", s.onPrimary);
        colors.put("dialogRadioBackground", outlineVariant);
        colors.put("dialogRadioBackgroundChecked", primary);
        colors.put("dialogFloatingButton", primary);
        colors.put("dialogFloatingButtonPressed", s.primaryContainer);
        colors.put("dialogFloatingIcon", s.onPrimary);
        colors.put("dialogInputField", outlineVariant);
        colors.put("dialogInputFieldActivated", primary);
        colors.put("dialogSearchBackground", surfaceContainerHigh);
        colors.put("dialogSearchHint", onSurfaceVariant);
        colors.put("dialogSearchIcon", onSurfaceVariant);
        colors.put("dialogSearchText", onSurface);

        /* Buttons / switches */
        colors.put("featuredStickers_addButton", primary);
        colors.put("featuredStickers_addButtonPressed", s.primaryContainer);
        colors.put("featuredStickers_buttonText", s.onPrimary);
        colors.put("switchTrack", s.surfaceContainerHighest);
        colors.put("switchTrackChecked", primary);
        colors.put("switchTrackBlue", s.surfaceContainerHighest);
        colors.put("switchTrackBlueChecked", s.primaryContainer);
        colors.put("switchTrackBlueThumb", s.outline);
        colors.put("switchTrackBlueThumbChecked", s.onPrimary);
        colors.put("switch2Track", s.surfaceContainerHighest);
        colors.put("switch2TrackChecked", primary);
        colors.put("checkboxSquareBackground", primary);
        colors.put("checkboxSquareCheck", s.onPrimary);

        /* Menus */
        colors.put("chats_menuBackground", surfaceContainer);
        colors.put("chats_menuItemText", onSurface);
        colors.put("chats_menuItemIcon", onSurfaceVariant);
        colors.put("chats_menuItemCheck", primary);
        colors.put("chats_menuPhone", onSurface);
        colors.put("chats_menuPhoneCats", onSurfaceVariant);
        colors.put("chats_menuTopShadow", alpha(0xFF000000, 0x1A));
        colors.put("chats_menuTopShadowCats", alpha(0xFF000000, 0x1A));
        colors.put("chats_actionBackground", primary);
        colors.put("chats_actionPressedBackground", s.primaryContainer);
        colors.put("chats_actionIcon", s.onPrimary);
        colors.put("chats_name", onSurface);
        colors.put("chats_message", onSurfaceVariant);
        colors.put("chats_date", onSurfaceVariant);
        colors.put("chats_unreadCounter", primary);
        colors.put("chats_unreadCounterText", s.onPrimary);
        colors.put("chats_nameMessage", onSurfaceVariant);
        colors.put("chats_attachMessage", onSurfaceVariant);

        /* Profile */
        colors.put("profile_actionBackground", primary);
        colors.put("profile_actionPressedBackground", s.primaryContainer);
        colors.put("profile_actionIcon", s.onPrimary);
        colors.put("profile_title", onSurface);
        colors.put("profile_verifiedBackground", primary);
        colors.put("profile_verifiedCheck", s.onPrimary);

        /* Chat */
        colors.put("chat_messagePanelBackground", surfaceContainer);
        colors.put("chat_messagePanelText", onSurface);
        colors.put("chat_messagePanelHint", onSurfaceVariant);
        colors.put("chat_messagePanelIcons", onSurfaceVariant);
        colors.put("chat_messagePanelSend", primary);
        colors.put("chat_messagePanelCursor", primary);
        colors.put("chat_messagePanelVoiceBackground", surfaceContainerHigh);
        colors.put("chat_messagePanelVoiceDuration", onSurfaceVariant);
        colors.put("chat_messagePanelVoicePressed", primary);
        colors.put("chat_messagePanelShadow", alpha(0xFF000000, 0x1A));
        colors.put("chat_inBubble", dark ? surfaceContainerHigh : s.surfaceContainerHighest);
        colors.put("chat_inBubbleSelected", s.surfaceContainerHighest);
        colors.put("chat_inBubbleShadow", alpha(0xFF000000, 0x1A));
        colors.put("chat_outBubble", dark ? s.primaryContainer : s.primaryContainer);
        colors.put("chat_outBubbleSelected", s.secondaryContainer);
        colors.put("chat_outBubbleShadow", alpha(0xFF000000, 0x1A));
        colors.put("chat_messageTextIn", onSurface);
        colors.put("chat_messageTextOut", dark ? s.onPrimaryContainer : s.onPrimaryContainer);
        colors.put("chat_inTimeText", onSurfaceVariant);
        colors.put("chat_outTimeText", dark ? s.onPrimaryContainer : s.onPrimaryContainer);
        colors.put("chat_inTimeSelectedText", onSurfaceVariant);
        colors.put("chat_outTimeSelectedText", dark ? s.onPrimaryContainer : s.onPrimaryContainer);
        colors.put("chat_serviceText", onSurfaceVariant);
        colors.put("chat_serviceLink", primary);
        colors.put("chat_serviceIcon", onSurfaceVariant);
        colors.put("chat_serviceBackground", alpha(surface, 0xCC));
        colors.put("chat_serviceBackgroundSelected", alpha(surface, 0xE6));

        /* Avatar accent palette */
        int[] avatarColors = dark
                ? new int[]{0xFFD0BCFF, 0xFFFFB4A9, 0xFFC5C0FF, 0xFFA8D5B5, 0xFF8FE5F3, 0xFFB0C6FF, 0xFFFFB1C8}
                : new int[]{0xFF6750A4, 0xFFF57C00, 0xFF512DA8, 0xFF388E3C, 0xFF0097A7, 0xFF3F51B5, 0xFFD81B60};
        int[] avatarColors2 = dark
                ? new int[]{0xFF4F378B, 0xFF8C3D32, 0xFF4F378B, 0xFF285A33, 0xFF285A5F, 0xFF3E4F99, 0xFF8C3D55}
                : new int[]{0xFFEADDFF, 0xFFFFE0B2, 0xFFE1BEE7, 0xFFC8E6C9, 0xFFB2EBF2, 0xFFC5CAE9, 0xFFF8BBD0};
        String[] avatarNames = {"Red", "Orange", "Violet", "Green", "Cyan", "Blue", "Pink"};
        for (int i = 0; i < avatarNames.length; i++) {
            colors.put("avatar_background" + avatarNames[i], avatarColors[i]);
            colors.put("avatar_background2" + avatarNames[i], avatarColors2[i]);
        }

        /* Write */
        StringBuilder sb = new StringBuilder();
        for (Map.Entry<String, Integer> e : colors.entrySet()) {
            sb.append(e.getKey()).append('=').append(hex(e.getValue())).append('\n');
        }
        try (OutputStreamWriter writer = new OutputStreamWriter(new FileOutputStream(file), StandardCharsets.UTF_8)) {
            writer.write(sb.toString());
        }
    }

    /* ------------------------------------------------------------------ */
    /* Utilities                                                           */
    /* ------------------------------------------------------------------ */

    private static boolean hasDynamicColor(Context context) {
        return context != null && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S;
    }

    private static int sys(Context context, int resId, int fallback) {
        if (context == null || Build.VERSION.SDK_INT < Build.VERSION_CODES.S) return fallback;
        try {
            Resources res = context.getResources();
            return res.getColor(resId, context.getTheme());
        } catch (Throwable ignore) {
            return fallback;
        }
    }

    private static int alpha(int color, int alpha) {
        return (color & 0x00FFFFFF) | ((alpha & 0xFF) << 24);
    }

    private static String hex(int color) {
        return String.format("#%08X", color);
    }

    private MaterialYouTheme() {
    }
}
