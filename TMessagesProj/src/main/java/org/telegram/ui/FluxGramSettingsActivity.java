package org.telegram.ui;

import android.content.SharedPreferences;
import android.content.Context;

import org.telegram.messenger.ApplicationLoader;
import org.telegram.messenger.FluxGramAvatarShape;
import org.telegram.messenger.FluxGramConfig;
import org.telegram.messenger.LocaleController;
import org.telegram.messenger.MessagesController;
import org.telegram.messenger.R;
import org.telegram.messenger.SharedConfig;
import org.telegram.ui.ActionBar.Theme;

/**
 * Main FluxGram settings screen.
 */
public class FluxGramSettingsActivity extends FluxGramSettingsPage {

    @Override
    protected int getTitleRes() {
        return R.string.FluxGramSettings;
    }

    @Override
    protected void fillItems() {
        addHeader(R.string.FluxGramAppearance);
        addValue(R.string.FluxGramThemes, LocaleController.getString(R.string.FluxGramMaterialYou3), true, v ->
                presentFragment(new ThemeActivity(ThemeActivity.THEME_TYPE_BASIC)));
        addValue(R.string.FluxGramAvatarShape, avatarShapeName(), true, v -> showAvatarShapeDialog());
        addInfo(R.string.FluxGramAvatarShapeInfo);
        addValue(R.string.FluxGramBubbleRadius, SharedConfig.bubbleRadius + " dp", true, v ->
                showSliderDialog(R.string.FluxGramBubbleRadius, SharedConfig.bubbleRadius, 0, 20, " dp", value -> {
                    SharedConfig.bubbleRadius = value;
                    MessagesController.getGlobalMainSettings().edit().putInt("bubbleRadius", value).apply();
                    Theme.createCommonMessageResources();
                    rebuild();
                }));
        addValue(R.string.FluxGramFontSize, String.valueOf(SharedConfig.fontSize), false, v ->
                showSliderDialog(R.string.FluxGramFontSize, SharedConfig.fontSize, 12, 30, "", value -> {
                    SharedConfig.fontSize = value;
                    SharedConfig.fontSizeIsDefault = false;
                    SharedPreferences preferences = ApplicationLoader.applicationContext.getSharedPreferences("mainconfig", Context.MODE_PRIVATE);
                    preferences.edit().putInt("fons_size", value).apply();
                    Theme.createCommonMessageResources();
                    rebuild();
                }));
        addShadow();

        addHeader(R.string.FluxGramPrivacy);
        addSwitch(R.string.FluxGramHideTyping, FluxGramConfig.legacyHideTyping(), true, FluxGramConfig::setHideTyping);
        addSwitch(R.string.FluxGramKeepOffline, FluxGramConfig.legacyKeepOffline(), true, FluxGramConfig::setKeepOffline);
        addValue(R.string.FluxGramGhostMode, ghostSummary(), false, v -> presentFragment(new FluxGramGhostModeActivity()));
        addShadow();

        addHeader(R.string.FluxGramChats);
        addSwitch(R.string.FluxGramShowIds, FluxGramConfig.showIds(), false, FluxGramConfig::setShowIds);
        addShadow();

        addHeader(R.string.FluxGramMessageMenu);
        addHiddenOption(ChatActivity.OPTION_REPLY, R.string.FluxGramHideReply, true);
        addHiddenOption(ChatActivity.OPTION_COPY, R.string.FluxGramHideCopy, true);
        addHiddenOption(ChatActivity.OPTION_FORWARD, R.string.FluxGramHideForward, true);
        addHiddenOption(ChatActivity.OPTION_PIN, R.string.FluxGramHidePin, true);
        addHiddenOption(ChatActivity.OPTION_DELETE, R.string.FluxGramHideDelete, false);
        addShadow();

        addHeader(R.string.FluxGramSpy);
        addValue(R.string.FluxGramSpy, LocaleController.getString(FluxGramConfig.spySaveDeleted() ? R.string.FluxGramOn : R.string.FluxGramOff), true, v -> presentFragment(new FluxGramSpyActivity()));
        addValue(R.string.FluxGramDeletedTitle, FluxGramConfig.deletedMarker() == FluxGramConfig.MARKER_NONE
                ? LocaleController.getString(R.string.FluxGramDeletedMarkerNone)
                : LocaleController.getString(R.string.FluxGramDeletedMarker), false, v -> presentFragment(new FluxGramDeletedActivity()));
        addShadow();

        addHeader(R.string.FluxGramUseful);
        addSwitch(R.string.FluxGramBackgroundWork, FluxGramConfig.backgroundWork(), true, FluxGramConfig::setBackgroundWork);
        addSwitch(R.string.FluxGramLocalPremium, FluxGramConfig.localPremium(), true, FluxGramConfig::setLocalPremium);
        addSwitch(R.string.FluxGramDisableAds, FluxGramConfig.disableAds(), true, FluxGramConfig::setDisableAds);
        addSwitch(R.string.FluxGramGhostStatus, FluxGramConfig.ghostStatusInDialogs(), false, FluxGramConfig::setGhostStatusInDialogs);
        addInfo(R.string.FluxGramGhostStatusInfo);
        addShadow();
    }

    private CharSequence avatarShapeName() {
        return LocaleController.getString(FluxGramAvatarShape.nameRes(FluxGramConfig.avatarShape()));
    }

    private CharSequence ghostSummary() {
        final int account = org.telegram.messenger.UserConfig.selectedAccount;
        int active = FluxGramConfig.ghostActiveOptions(account);
        boolean enabled = FluxGramConfig.ghostEnabled(account);
        return enabled ? active + "/" + FluxGramConfig.GHOST_MAIN_OPTIONS.length : LocaleController.getString(R.string.FluxGramOff);
    }

    private void addHiddenOption(int option, int titleRes, boolean divider) {
        addSwitch(titleRes, FluxGramConfig.isMenuOptionHidden(option), divider, hidden -> FluxGramConfig.setMenuOptionHidden(option, hidden));
    }
}
