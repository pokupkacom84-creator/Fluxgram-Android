package org.telegram.ui;

import android.widget.Toast;

import org.telegram.messenger.FluxGramConfig;
import org.telegram.messenger.LocaleController;
import org.telegram.messenger.R;
import org.telegram.messenger.UserConfig;
import org.telegram.messenger.UserObject;
import org.telegram.tgnet.TLRPC;
import org.telegram.ui.ActionBar.ActionBar;
import org.telegram.ui.ActionBar.ActionBarMenu;
import org.telegram.ui.ActionBar.AlertDialog;
import org.telegram.ui.Cells.TextCheckCell;

import java.util.ArrayList;

/**
 * Ghost mode: hides read receipts, story views, online and typing status.
 * Every option can be pinned with a long press.
 */
public class FluxGramGhostModeActivity extends FluxGramSettingsPage {

    private int profile = UserConfig.selectedAccount;

    @Override
    protected int getTitleRes() {
        return R.string.FluxGramGhostMode;
    }

    @Override
    protected void onCreateActionBar(ActionBar actionBar) {
        ActionBarMenu menu = actionBar.createMenu();
        menu.addItem(1, R.drawable.ghost);
        actionBar.setSubtitle(profileName(profile));
        actionBar.setActionBarMenuOnItemClick(new ActionBar.ActionBarMenuOnItemClick() {
            @Override
            public void onItemClick(int id) {
                if (id == -1) {
                    finishFragment();
                } else if (id == 1) {
                    showProfileDialog();
                }
            }
        });
    }

    private String profileName(int profile) {
        if (profile == FluxGramConfig.PROFILE_COMMON) {
            return LocaleController.getString(R.string.FluxGramGhostCommon);
        }
        TLRPC.User user = UserConfig.getInstance(profile).getCurrentUser();
        if (user != null) {
            return UserObject.getUserName(user);
        }
        return "Account " + (profile + 1);
    }

    private void showProfileDialog() {
        final ArrayList<Integer> profiles = new ArrayList<>();
        final ArrayList<CharSequence> names = new ArrayList<>();
        profiles.add(FluxGramConfig.PROFILE_COMMON);
        names.add(LocaleController.getString(R.string.FluxGramGhostCommon));
        for (int a = 0; a < UserConfig.MAX_ACCOUNT_COUNT; a++) {
            if (UserConfig.getInstance(a).isClientActivated()) {
                profiles.add(a);
                names.add(profileName(a));
            }
        }
        AlertDialog.Builder builder = new AlertDialog.Builder(getParentActivity(), getResourceProvider());
        builder.setTitle(LocaleController.getString(R.string.FluxGramGhostProfile));
        builder.setItems(names.toArray(new CharSequence[0]), (dialog, which) -> {
            profile = profiles.get(which);
            simpleActionBar.setSubtitle(profileName(profile));
            rebuild();
        });
        builder.setNegativeButton(LocaleController.getString(R.string.Cancel), null);
        builder.show();
    }

    private void setOption(String key, boolean value) {
        FluxGramConfig.setGhostOption(key, profile, value);
    }

    @Override
    protected void fillItems() {
        addHeader(R.string.FluxGramGhostMode);

        final int active = FluxGramConfig.ghostActiveOptions(profile);
        addSwitch(
                LocaleController.formatString(R.string.FluxGramGhostMaster, active, FluxGramConfig.GHOST_MAIN_OPTIONS.length),
                FluxGramConfig.ghostOptionValue(FluxGramConfig.GHOST_ENABLED, profile),
                true,
                value -> {
                    setOption(FluxGramConfig.GHOST_ENABLED, value);
                    rebuild();
                }
        );

        final int[] optionTitles = {
                R.string.FluxGramGhostNoRead,
                R.string.FluxGramGhostNoStories,
                R.string.FluxGramGhostNoOnline,
                R.string.FluxGramGhostNoTyping,
                R.string.FluxGramGhostAutoOffline
        };
        for (int i = 0; i < FluxGramConfig.GHOST_MAIN_OPTIONS.length; i++) {
            final String key = FluxGramConfig.GHOST_MAIN_OPTIONS[i];
            final boolean locked = FluxGramConfig.isGhostOptionLocked(key, profile);
            CharSequence title = LocaleController.getString(optionTitles[i]);
            if (locked) {
                title = title + " 🔒";
            }
            final TextCheckCell cell = addSwitch(title, FluxGramConfig.ghostOptionValue(key, profile), true, value -> setOption(key, value));
            cell.setOnLongClickListener(v -> {
                boolean newLocked = !FluxGramConfig.isGhostOptionLocked(key, profile);
                FluxGramConfig.setGhostOptionLocked(key, profile, newLocked);
                Toast.makeText(context(), newLocked ? R.string.FluxGramGhostLocked : R.string.FluxGramGhostUnlocked, Toast.LENGTH_SHORT).show();
                rebuild();
                return true;
            });
        }

        addInfo(R.string.FluxGramGhostLockHint);
        addShadow();

        addSwitch(R.string.FluxGramGhostReadOnAction, FluxGramConfig.ghostOptionValue(FluxGramConfig.GHOST_READ_ON_ACTION, profile), true, value -> setOption(FluxGramConfig.GHOST_READ_ON_ACTION, value));
        addInfo(R.string.FluxGramGhostReadOnActionInfo);

        addSwitch(R.string.FluxGramGhostDelayedSend, FluxGramConfig.ghostOptionValue(FluxGramConfig.GHOST_DELAYED_SEND, profile), true, value -> setOption(FluxGramConfig.GHOST_DELAYED_SEND, value));
        addInfo(R.string.FluxGramGhostDelayedSendInfo);

        addValue(R.string.FluxGramGhostSilent, silentValue(), true, v -> {
            AlertDialog.Builder builder = new AlertDialog.Builder(getParentActivity(), getResourceProvider());
            builder.setTitle(LocaleController.getString(R.string.FluxGramGhostSilent));
            builder.setItems(new CharSequence[]{
                    LocaleController.getString(R.string.FluxGramGhostSilentNever),
                    LocaleController.getString(R.string.FluxGramGhostSilentAlways)
            }, (dialog, which) -> {
                setOption(FluxGramConfig.GHOST_SILENT, which == 1);
                rebuild();
            });
            builder.setNegativeButton(LocaleController.getString(R.string.Cancel), null);
            builder.show();
        });
        addInfo(R.string.FluxGramGhostSilentInfo);
        addShadow();
    }

    private CharSequence silentValue() {
        return LocaleController.getString(FluxGramConfig.ghostOptionValue(FluxGramConfig.GHOST_SILENT, profile)
                ? R.string.FluxGramGhostSilentAlways
                : R.string.FluxGramGhostSilentNever);
    }
}
