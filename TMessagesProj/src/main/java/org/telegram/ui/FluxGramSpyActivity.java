package org.telegram.ui;

import android.app.Activity;
import android.content.Intent;
import android.content.res.ColorStateList;
import android.net.Uri;
import android.text.TextUtils;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.SeekBar;
import android.widget.TextView;
import android.widget.Toast;

import org.telegram.messenger.AndroidUtilities;
import org.telegram.messenger.ChatObject;
import org.telegram.messenger.DialogObject;
import org.telegram.messenger.FluxGramConfig;
import org.telegram.messenger.FluxGramSpyDatabase;
import org.telegram.messenger.LocaleController;
import org.telegram.messenger.MessagesController;
import org.telegram.messenger.R;
import org.telegram.messenger.UserConfig;
import org.telegram.messenger.UserObject;
import org.telegram.tgnet.TLRPC;
import org.telegram.ui.ActionBar.AlertDialog;
import org.telegram.ui.ActionBar.Theme;
import org.telegram.ui.Cells.TextInfoPrivacyCell;
import org.telegram.ui.Components.LayoutHelper;

/**
 * Spy mode settings: local storage of deleted messages, edits, read dates and
 * last online times.
 */
public class FluxGramSpyActivity extends FluxGramSettingsPage {

    private static final int REQUEST_EXPORT = 101;
    private static final int REQUEST_IMPORT = 102;

    @Override
    protected int getTitleRes() {
        return R.string.FluxGramSpy;
    }

    @Override
    protected void fillItems() {
        addHeader(R.string.FluxGramSpyMode);

        addSwitch(R.string.FluxGramSpySaveDeleted, FluxGramConfig.spySaveDeleted(), true, FluxGramConfig::setSpySaveDeleted);
        addSwitch(R.string.FluxGramSpySaveEdits, FluxGramConfig.spySaveEdits(), true, FluxGramConfig::setSpySaveEdits);
        addValue(R.string.FluxGramSpyExceptions, excludedSummary(), false, v -> showExceptionsDialog());
        addShadow();

        addSwitch(R.string.FluxGramSpySaveAttachments, FluxGramConfig.spySaveAttachments(), true, value -> {
            FluxGramConfig.setSpySaveAttachments(value);
            rebuild();
        });
        addValue(R.string.FluxGramSpyAttachmentsFolder, FluxGramConfig.spyAttachmentsFolder(), true, v -> showInputDialog(R.string.FluxGramSpyAttachmentsFolder, FluxGramConfig.spyAttachmentsFolder(), value -> {
            if (!TextUtils.isEmpty(value)) {
                FluxGramConfig.setSpyAttachmentsFolder(value);
                rebuild();
            }
        }));
        addView(new CacheSliderCell());
        addInfo(LocaleController.formatString(R.string.FluxGramSpyUsed, formatSize(FluxGramSpyDatabase.getTotalSize())));
        addShadow();

        addSwitch(R.string.FluxGramSpySaveReadDate, FluxGramConfig.spySaveReadDate(), true, FluxGramConfig::setSpySaveReadDate);
        addInfo(R.string.FluxGramSpySaveReadDateInfo);

        addSwitch(R.string.FluxGramSpySaveLastOnline, FluxGramConfig.spySaveLastOnline(), true, FluxGramConfig::setSpySaveLastOnline);
        addInfo(R.string.FluxGramSpySaveLastOnlineInfo);

        addValueWithIcon(LocaleController.getString(R.string.FluxGramSpyExport), "", R.drawable.msg_archive, true, v -> exportDatabase());
        addValueWithIcon(LocaleController.getString(R.string.FluxGramSpyImport), "", R.drawable.msg_archive_hide, false, v -> importDatabase());
        addShadow();

        addRedValue(R.string.FluxGramSpyClear, R.drawable.msg_delete, v -> {
            AlertDialog.Builder builder = new AlertDialog.Builder(getParentActivity(), getResourceProvider());
            builder.setTitle(LocaleController.getString(R.string.FluxGramSpyClear));
            builder.setMessage(LocaleController.getString(R.string.FluxGramSpyClearConfirm));
            builder.setPositiveButton(LocaleController.getString(R.string.FluxGramSpyClear), (dialog, which) -> {
                FluxGramSpyDatabase.clearAll();
                AndroidUtilities.runOnUIThread(this::rebuild, 800);
            });
            builder.setNegativeButton(LocaleController.getString(R.string.Cancel), null);
            builder.show();
        });
        addShadow();
    }

    private CharSequence excludedSummary() {
        int count = FluxGramConfig.spyExcludedDialogs().length;
        if (count == 0) {
            return LocaleController.getString(R.string.FluxGramSpyExceptionsNone);
        }
        return LocaleController.formatString(R.string.FluxGramSpyExceptionsCount, count);
    }

    private String dialogName(long dialogId) {
        MessagesController controller = MessagesController.getInstance(UserConfig.selectedAccount);
        if (dialogId > 0) {
            TLRPC.User user = controller.getUser(dialogId);
            if (user != null) {
                return UserObject.getUserName(user);
            }
        } else if (dialogId < 0) {
            TLRPC.Chat chat = controller.getChat(-dialogId);
            if (chat != null) {
                return chat.title;
            }
        }
        return String.valueOf(dialogId);
    }

    private void showExceptionsDialog() {
        final String[] raw = FluxGramConfig.spyExcludedDialogs();
        final CharSequence[] entries = new CharSequence[raw.length + 1];
        for (int i = 0; i < raw.length; i++) {
            try {
                entries[i] = dialogName(Long.parseLong(raw[i].trim()));
            } catch (Exception e) {
                entries[i] = raw[i];
            }
        }
        entries[raw.length] = LocaleController.getString(R.string.FluxGramSpyExceptionsAdd);

        AlertDialog.Builder builder = new AlertDialog.Builder(getParentActivity(), getResourceProvider());
        builder.setTitle(LocaleController.getString(R.string.FluxGramSpyExceptions));
        builder.setItems(entries, (dialog, which) -> {
            if (which == raw.length) {
                showInputDialog(R.string.FluxGramSpyExceptionsAdd, "", value -> {
                    try {
                        long id = Long.parseLong(value.trim());
                        FluxGramConfig.setDialogExcluded(id, true);
                        rebuild();
                    } catch (Exception ignore) {
                    }
                });
            } else {
                try {
                    FluxGramConfig.setDialogExcluded(Long.parseLong(raw[which].trim()), false);
                } catch (Exception ignore) {
                }
                rebuild();
                showExceptionsDialog();
            }
        });
        builder.setNegativeButton(LocaleController.getString(R.string.Close), null);
        builder.show();
    }

    private void exportDatabase() {
        Intent intent = new Intent(Intent.ACTION_CREATE_DOCUMENT);
        intent.addCategory(Intent.CATEGORY_OPENABLE);
        intent.setType("application/octet-stream");
        intent.putExtra(Intent.EXTRA_TITLE, "FluxGram-Spy-" + android.text.format.DateFormat.format("yyyy-MM-dd-HH-mm", System.currentTimeMillis()) + ".db");
        startActivityForResult(intent, REQUEST_EXPORT);
    }

    private void importDatabase() {
        Intent intent = new Intent(Intent.ACTION_OPEN_DOCUMENT);
        intent.addCategory(Intent.CATEGORY_OPENABLE);
        intent.setType("*/*");
        startActivityForResult(intent, REQUEST_IMPORT);
    }

    @Override
    public void onActivityResultFragment(int requestCode, int resultCode, Intent data) {
        if (resultCode != Activity.RESULT_OK || data == null || data.getData() == null) {
            return;
        }
        final Uri uri = data.getData();
        final android.content.Context context = getParentActivity();
        if (context == null) {
            return;
        }
        if (requestCode == REQUEST_EXPORT) {
            new Thread(() -> {
                boolean ok = FluxGramSpyDatabase.exportTo(uri, context);
                AndroidUtilities.runOnUIThread(() -> Toast.makeText(context, ok ? R.string.FluxGramSpyExported : R.string.FluxGramSpyExportFailed, Toast.LENGTH_SHORT).show());
            }).start();
        } else if (requestCode == REQUEST_IMPORT) {
            new Thread(() -> {
                boolean ok = FluxGramSpyDatabase.importFrom(uri, context);
                AndroidUtilities.runOnUIThread(() -> {
                    Toast.makeText(context, ok ? R.string.FluxGramSpyImported : R.string.FluxGramSpyImportFailed, Toast.LENGTH_SHORT).show();
                    if (getParentActivity() != null) {
                        rebuild();
                    }
                });
            }).start();
        }
    }

    private class CacheSliderCell extends LinearLayout {

        private final TextView valueView;
        private final SeekBar seekBar;

        CacheSliderCell() {
            super(context());
            setOrientation(VERTICAL);
            setBackgroundColor(Theme.getColor(Theme.key_windowBackgroundWhite));
            setPadding(AndroidUtilities.dp(21), AndroidUtilities.dp(10), AndroidUtilities.dp(21), AndroidUtilities.dp(10));

            LinearLayout titleRow = new LinearLayout(getContext());
            titleRow.setOrientation(HORIZONTAL);

            TextView title = new TextView(getContext());
            title.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 16);
            title.setTextColor(Theme.getColor(Theme.key_windowBackgroundWhiteBlackText));
            title.setText(LocaleController.getString(R.string.FluxGramSpyCacheLimit));
            titleRow.addView(title, LayoutHelper.createLinear(0, LayoutHelper.WRAP_CONTENT, 1f, Gravity.CENTER_VERTICAL));

            valueView = new TextView(getContext());
            valueView.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 16);
            valueView.setTextColor(Theme.getColor(Theme.key_windowBackgroundWhiteValueText));
            valueView.setText(cacheLabel(cacheIndex()));
            titleRow.addView(valueView, LayoutHelper.createLinear(LayoutHelper.WRAP_CONTENT, LayoutHelper.WRAP_CONTENT, Gravity.CENTER_VERTICAL));
            addView(titleRow);

            seekBar = new SeekBar(getContext());
            seekBar.setMax(FluxGramConfig.SPY_CACHE_LIMITS.length - 1);
            seekBar.setProgress(cacheIndex());
            seekBar.setProgressTintList(ColorStateList.valueOf(Theme.getColor(Theme.key_switchTrackChecked)));
            seekBar.setThumbTintList(ColorStateList.valueOf(Theme.getColor(Theme.key_switchTrackChecked)));
            seekBar.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
                @Override
                public void onProgressChanged(SeekBar seekBar, int progress, boolean fromUser) {
                    valueView.setText(cacheLabel(progress));
                }

                @Override
                public void onStartTrackingTouch(SeekBar seekBar) {
                }

                @Override
                public void onStopTrackingTouch(SeekBar seekBar) {
                    FluxGramConfig.setSpyCacheLimit(FluxGramConfig.SPY_CACHE_LIMITS[seekBar.getProgress()]);
                }
            });
            addView(seekBar, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT, 0, 6, 0, 0));

            LinearLayout labelsRow = new LinearLayout(getContext());
            labelsRow.setOrientation(HORIZONTAL);
            String[] labels = {"300 MB", "1 GB", "2 GB", "5 GB", "16 GB", "∞"};
            for (int i = 0; i < labels.length; i++) {
                TextView label = new TextView(getContext());
                label.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 12);
                label.setTextColor(Theme.getColor(Theme.key_windowBackgroundWhiteGrayText2));
                label.setText(labels[i]);
                label.setGravity(i == 0 ? Gravity.LEFT : i == labels.length - 1 ? Gravity.RIGHT : Gravity.CENTER);
                labelsRow.addView(label, LayoutHelper.createLinear(0, LayoutHelper.WRAP_CONTENT, 1f));
            }
            addView(labelsRow);
        }

        private int cacheIndex() {
            long limit = FluxGramConfig.spyCacheLimit();
            for (int i = 0; i < FluxGramConfig.SPY_CACHE_LIMITS.length; i++) {
                if (FluxGramConfig.SPY_CACHE_LIMITS[i] == limit) {
                    return i;
                }
            }
            return FluxGramConfig.SPY_CACHE_LIMITS.length - 1;
        }

        private String cacheLabel(int index) {
            long limit = FluxGramConfig.SPY_CACHE_LIMITS[index];
            return limit < 0 ? "∞" : formatSize(limit);
        }
    }
}
