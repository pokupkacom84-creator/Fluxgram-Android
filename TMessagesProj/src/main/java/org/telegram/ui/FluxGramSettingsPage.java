package org.telegram.ui;

import android.content.Context;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;
import android.text.InputType;
import android.text.TextUtils;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.SeekBar;
import android.widget.TextView;

import org.telegram.messenger.AndroidUtilities;
import org.telegram.messenger.FluxGramAvatarShape;
import org.telegram.messenger.FluxGramConfig;
import org.telegram.messenger.LocaleController;
import org.telegram.messenger.R;
import org.telegram.messenger.Utilities;
import org.telegram.ui.ActionBar.ActionBar;
import org.telegram.ui.ActionBar.AlertDialog;
import org.telegram.ui.ActionBar.BaseFragment;
import org.telegram.ui.ActionBar.Theme;
import org.telegram.ui.Cells.HeaderCell;
import org.telegram.ui.Cells.ShadowSectionCell;
import org.telegram.ui.Cells.TextCell;
import org.telegram.ui.Cells.TextCheckCell;
import org.telegram.ui.Cells.TextInfoPrivacyCell;
import org.telegram.ui.Components.LayoutHelper;

/**
 * Common scaffolding for the FluxGram settings screens: a scrollable list of
 * standard Telegram settings cells, so the screens follow the app's design.
 */
public abstract class FluxGramSettingsPage extends BaseFragment {

    protected LinearLayout container;
    protected ScrollView scrollView;

    protected abstract int getTitleRes();

    protected abstract void fillItems();

    @Override
    protected boolean useSimpleActionBar() {
        return true;
    }

    @Override
    public View createView(Context context) {
        setHasOwnBackground(true);

        /* Stock Android activity header: back button + activity title, not glass. */
        simpleActionBar.setBackButtonImage(R.drawable.ic_ab_back);
        simpleActionBar.setTitle(LocaleController.getString(getTitleRes()));
        simpleActionBar.setBackButtonContentDescription(LocaleController.getString(R.string.AccDescrGoBack));
        simpleActionBar.setOccupyStatusBar(!inPreviewMode && !inBubbleMode);
        simpleActionBar.setBackgroundColor(Theme.getColor(Theme.key_actionBarDefault));
        simpleActionBar.setTitleColor(Theme.getColor(Theme.key_actionBarDefaultTitle));
        simpleActionBar.setSubtitleColor(Theme.getColor(Theme.key_actionBarDefaultSubtitle));
        simpleActionBar.setItemsColor(Theme.getColor(Theme.key_actionBarDefaultIcon), false);
        simpleActionBar.setItemsBackgroundColor(Theme.getColor(Theme.key_actionBarDefaultSelector), false);
        simpleActionBar.setActionBarMenuOnItemClick(new ActionBar.ActionBarMenuOnItemClick() {
            @Override
            public void onItemClick(int id) {
                if (id == -1) {
                    finishFragment();
                }
            }
        });
        if (parentLayout != null && parentLayout.isRightLayout()) {
            simpleActionBar.setBackButtonImage(R.drawable.ic_ab_close);
        }
        onCreateActionBar(simpleActionBar);

        FrameLayout contentView = new FrameLayout(context);
        contentView.setBackgroundColor(Theme.getColor(Theme.key_windowBackgroundGray));

        scrollView = new ScrollView(context);
        scrollView.setVerticalScrollBarEnabled(false);
        scrollView.setClipToPadding(false);
        scrollView.setFillViewport(true);

        container = new LinearLayout(context);
        container.setOrientation(LinearLayout.VERTICAL);
        container.setBackgroundColor(Theme.getColor(Theme.key_windowBackgroundWhite));
        scrollView.addView(container, new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        contentView.addView(scrollView, LayoutHelper.createFrame(LayoutHelper.MATCH_PARENT, LayoutHelper.MATCH_PARENT, Gravity.TOP));
        fragmentView = contentView;
        fillItems();
        return fragmentView;
    }

    protected void onCreateActionBar(ActionBar actionBar) {
    }

    protected Context context() {
        return getParentActivity() != null ? getParentActivity() : fragmentView.getContext();
    }

    public void rebuild() {
        if (container == null) {
            return;
        }
        container.removeAllViews();
        fillItems();
    }

    protected void addView(View view) {
        container.addView(view, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT));
    }

    protected void addHeader(int resId) {
        addHeader(LocaleController.getString(resId));
    }

    protected void addHeader(CharSequence text) {
        HeaderCell cell = new HeaderCell(context());
        cell.setText(text);
        cell.setTextColor(Theme.getColor(Theme.key_windowBackgroundWhiteBlueText));
        addView(cell);
    }

    protected TextCheckCell addSwitch(int resId, boolean checked, Utilities.Callback<Boolean> listener) {
        return addSwitch(LocaleController.getString(resId), checked, true, listener);
    }

    protected TextCheckCell addSwitch(int resId, boolean checked, boolean divider, Utilities.Callback<Boolean> listener) {
        return addSwitch(LocaleController.getString(resId), checked, divider, listener);
    }

    protected TextCheckCell addSwitch(CharSequence text, boolean checked, boolean divider, Utilities.Callback<Boolean> listener) {
        TextCheckCell cell = new TextCheckCell(context());
        cell.setTextAndCheck(text, checked, divider);
        cell.setOnClickListener(v -> {
            boolean newValue = !cell.isChecked();
            cell.setChecked(newValue);
            listener.run(newValue);
        });
        addView(cell);
        return cell;
    }

    protected TextCell addValue(int resId, CharSequence value, View.OnClickListener listener) {
        return addValue(LocaleController.getString(resId), value, true, listener);
    }

    protected TextCell addValue(int resId, CharSequence value, boolean divider, View.OnClickListener listener) {
        return addValue(LocaleController.getString(resId), value, divider, listener);
    }

    protected TextCell addValue(CharSequence text, CharSequence value, boolean divider, View.OnClickListener listener) {
        TextCell cell = new TextCell(context());
        cell.setTextAndValue(text, value, divider);
        if (listener != null) {
            cell.setOnClickListener(listener);
        }
        addView(cell);
        return cell;
    }

    protected TextCell addValueWithIcon(CharSequence text, CharSequence value, int iconRes, boolean divider, View.OnClickListener listener) {
        TextCell cell = new TextCell(context());
        cell.setTextAndValueAndIcon(text, value, iconRes, divider);
        if (listener != null) {
            cell.setOnClickListener(listener);
        }
        addView(cell);
        return cell;
    }

    protected TextCell addRedValue(int textRes, int iconRes, View.OnClickListener listener) {
        TextCell cell = new TextCell(context());
        cell.setTextAndValueAndIcon(LocaleController.getString(textRes), "", iconRes, false);
        cell.setTextColor(Theme.getColor(Theme.key_text_RedRegular));
        cell.setColors(Theme.key_text_RedRegular, Theme.key_text_RedRegular);
        cell.setOnClickListener(listener);
        addView(cell);
        return cell;
    }

    protected TextInfoPrivacyCell addInfo(int resId) {
        TextInfoPrivacyCell cell = new TextInfoPrivacyCell(context());
        cell.setText(LocaleController.getString(resId));
        addView(cell);
        return cell;
    }

    protected TextInfoPrivacyCell addInfo(CharSequence text) {
        TextInfoPrivacyCell cell = new TextInfoPrivacyCell(context());
        cell.setText(text);
        addView(cell);
        return cell;
    }

    protected void addShadow() {
        ShadowSectionCell cell = new ShadowSectionCell(context());
        addView(cell);
    }

    protected void addGap() {
        View view = new View(context());
        view.setBackgroundColor(Theme.getColor(Theme.key_windowBackgroundGray));
        container.addView(view, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, 10));
    }

    /* ------------------------------------------------------------------ */
    /* Material You Expressive 3 avatar shapes                             */
    /* ------------------------------------------------------------------ */

    protected void showAvatarShapeDialog() {
        final Context context = context();

        ScrollView scroll = new ScrollView(context);
        LinearLayout grid = new LinearLayout(context);
        grid.setOrientation(LinearLayout.VERTICAL);
        grid.setPadding(AndroidUtilities.dp(12), AndroidUtilities.dp(8), AndroidUtilities.dp(12), AndroidUtilities.dp(8));

        final AlertDialog[] dialogRef = new AlertDialog[1];

        int columns = 3;
        int current = FluxGramConfig.avatarShape();
        int shapeCount = FluxGramAvatarShape.SHAPE_COUNT;

        for (int rowStart = 0; rowStart < shapeCount; rowStart += columns) {
            LinearLayout row = new LinearLayout(context);
            row.setOrientation(LinearLayout.HORIZONTAL);
            for (int col = 0; col < columns; col++) {
                final int shape = rowStart + col;
                if (shape >= shapeCount) break;

                LinearLayout chip = new LinearLayout(context);
                chip.setOrientation(LinearLayout.VERTICAL);
                chip.setGravity(Gravity.CENTER_HORIZONTAL);
                chip.setPadding(AndroidUtilities.dp(4), AndroidUtilities.dp(8), AndroidUtilities.dp(4), AndroidUtilities.dp(8));
                chip.setClickable(true);
                applyRipple(chip);

                FrameLayout previewFrame = new FrameLayout(context);
                int previewSize = AndroidUtilities.dp(52);
                ShapePreviewView preview = new ShapePreviewView(context, shape, shape == current);
                previewFrame.addView(preview, new FrameLayout.LayoutParams(previewSize, previewSize, Gravity.CENTER));
                chip.addView(previewFrame, new LinearLayout.LayoutParams(LayoutHelper.MATCH_PARENT, AndroidUtilities.dp(58)));

                TextView label = new TextView(context);
                label.setText(LocaleController.getString(FluxGramAvatarShape.nameRes(shape)));
                label.setTextSize(android.util.TypedValue.COMPLEX_UNIT_DIP, 12);
                label.setTextColor(Theme.getColor(Theme.key_windowBackgroundWhiteBlackText));
                label.setGravity(Gravity.CENTER);
                label.setMaxLines(2);
                label.setEllipsize(TextUtils.TruncateAt.END);
                chip.addView(label, new LinearLayout.LayoutParams(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT));

                chip.setOnClickListener(v -> {
                    FluxGramConfig.setAvatarShape(shape);
                    if (dialogRef[0] != null) dialogRef[0].dismiss();
                    rebuild();
                });

                LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, LayoutHelper.WRAP_CONTENT, 1f);
                row.addView(chip, lp);
            }
            grid.addView(row, new LinearLayout.LayoutParams(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT));
        }

        scroll.addView(grid, new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        AlertDialog.Builder builder = new AlertDialog.Builder(context, getResourceProvider());
        builder.setTitle(LocaleController.getString(R.string.FluxGramAvatarShape));
        builder.setView(scroll);
        builder.setNegativeButton(LocaleController.getString(R.string.Cancel), null);
        dialogRef[0] = builder.create();
        dialogRef[0].show();
    }

    /** A single Material shape preview. */
    private static final class ShapePreviewView extends View {
        private final int shape;
        private final boolean selected;
        private final Paint fillPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint strokePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Path path = new Path();
        private final RectF bounds = new RectF();

        ShapePreviewView(Context context, int shape, boolean selected) {
            super(context);
            this.shape = shape;
            this.selected = selected;
            fillPaint.setStyle(Paint.Style.FILL);
            fillPaint.setColor(Theme.getColor(Theme.key_featuredStickers_addButton));
            strokePaint.setStyle(Paint.Style.STROKE);
            strokePaint.setStrokeWidth(AndroidUtilities.dp(2));
            strokePaint.setColor(Theme.getColor(Theme.key_windowBackgroundWhiteBlueText));
        }

        @Override
        protected void onDraw(android.graphics.Canvas canvas) {
            super.onDraw(canvas);
            float inset = AndroidUtilities.dp(selected ? 7 : 3);
            bounds.set(inset, inset, getWidth() - inset, getHeight() - inset);
            if (bounds.width() <= 0 || bounds.height() <= 0) return;
            path.reset();
            FluxGramAvatarShape.addToPath(path, bounds, shape);
            canvas.drawPath(path, fillPaint);
            if (selected) {
                strokePaint.setColor(Theme.getColor(Theme.key_windowBackgroundWhiteBlueText));
                // ring around the chosen shape
                canvas.drawCircle(getWidth() / 2f, getHeight() / 2f, Math.min(getWidth(), getHeight()) / 2f - AndroidUtilities.dp(1.5f), strokePaint);
            }
        }
    }

    private static void applyRipple(View view) {
        android.util.TypedValue tv = new android.util.TypedValue();
        if (view.getContext().getTheme().resolveAttribute(android.R.attr.selectableItemBackground, tv, true)) {
            view.setBackgroundResource(tv.resourceId);
        }
    }

    protected void showSliderDialog(int titleRes, int value, int min, int max, String suffix, Utilities.Callback<Integer> callback) {
        showSliderDialog(LocaleController.getString(titleRes), value, min, max, suffix, callback);
    }

    protected void showSliderDialog(CharSequence title, int value, int min, int max, String suffix, Utilities.Callback<Integer> callback) {
        final Context context = context();
        final LinearLayout layout = new LinearLayout(context);
        layout.setOrientation(LinearLayout.VERTICAL);
        layout.setPadding(AndroidUtilities.dp(21), 0, AndroidUtilities.dp(21), AndroidUtilities.dp(8));

        final TextView valueView = new TextView(context);
        valueView.setTextSize(android.util.TypedValue.COMPLEX_UNIT_DIP, 16);
        valueView.setTextColor(Theme.getColor(Theme.key_windowBackgroundWhiteValueText));
        valueView.setGravity(Gravity.END);
        valueView.setText(value + suffix);
        layout.addView(valueView, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT, 0, 8, 0, 0));

        final SeekBar seekBar = new SeekBar(context);
        seekBar.setMax(max - min);
        seekBar.setProgress(Math.max(0, Math.min(max - min, value - min)));
        seekBar.setProgressTintList(android.content.res.ColorStateList.valueOf(Theme.getColor(Theme.key_switchTrackChecked)));
        seekBar.setThumbTintList(android.content.res.ColorStateList.valueOf(Theme.getColor(Theme.key_switchTrackChecked)));
        seekBar.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            @Override
            public void onProgressChanged(SeekBar seekBar, int progress, boolean fromUser) {
                valueView.setText((progress + min) + suffix);
            }

            @Override
            public void onStartTrackingTouch(SeekBar seekBar) {
            }

            @Override
            public void onStopTrackingTouch(SeekBar seekBar) {
            }
        });
        layout.addView(seekBar, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT, 0, 16, 0, 0));

        AlertDialog.Builder builder = new AlertDialog.Builder(context, getResourceProvider());
        builder.setTitle(title);
        builder.setView(layout);
        builder.setPositiveButton(LocaleController.getString(org.telegram.messenger.R.string.Done), (dialog, which) -> callback.run(seekBar.getProgress() + min));
        builder.setNegativeButton(LocaleController.getString(org.telegram.messenger.R.string.Cancel), null);
        builder.show();
    }

    protected void showInputDialog(int titleRes, CharSequence current, Utilities.Callback<String> callback) {
        final Context context = context();
        AlertDialog.Builder builder = new AlertDialog.Builder(context, getResourceProvider());
        builder.setTitle(LocaleController.getString(titleRes));
        final EditText editText = new EditText(context);
        editText.setInputType(InputType.TYPE_CLASS_TEXT);
        editText.setText(current == null ? "" : current);
        editText.setTextSize(android.util.TypedValue.COMPLEX_UNIT_DIP, 16);
        editText.setTextColor(Theme.getColor(Theme.key_windowBackgroundWhiteBlackText));
        editText.setHintTextColor(Theme.getColor(Theme.key_windowBackgroundWhiteHintText));
        editText.setBackground(null);
        editText.setPadding(AndroidUtilities.dp(21), AndroidUtilities.dp(8), AndroidUtilities.dp(21), AndroidUtilities.dp(8));
        builder.setView(editText);
        builder.setPositiveButton(LocaleController.getString(org.telegram.messenger.R.string.Done), (dialog, which) -> callback.run(editText.getText().toString().trim()));
        builder.setNegativeButton(LocaleController.getString(org.telegram.messenger.R.string.Cancel), null);
        builder.show();
    }

    protected static String formatSize(long bytes) {
        if (bytes < 1024) {
            return bytes + " B";
        } else if (bytes < 1024 * 1024) {
            return String.format(java.util.Locale.US, "%.1f KB", bytes / 1024.0);
        } else if (bytes < 1024L * 1024 * 1024) {
            return String.format(java.util.Locale.US, "%.1f MB", bytes / (1024.0 * 1024));
        }
        return String.format(java.util.Locale.US, "%.2f GB", bytes / (1024.0 * 1024 * 1024));
    }

    protected static CharSequence ellipsize(CharSequence text, int max) {
        if (text == null) {
            return "";
        }
        if (text.length() <= max) {
            return text;
        }
        return TextUtils.concat(text.subSequence(0, max), "…");
    }
}
