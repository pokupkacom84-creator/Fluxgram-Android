package org.telegram.ui;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.RectF;
import android.graphics.drawable.Drawable;
import android.text.Layout;
import android.text.StaticLayout;
import android.text.TextPaint;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.widget.LinearLayout;

import org.telegram.messenger.AndroidUtilities;
import org.telegram.messenger.FluxGramConfig;
import org.telegram.messenger.LocaleController;
import org.telegram.messenger.R;
import org.telegram.ui.ActionBar.AlertDialog;
import org.telegram.ui.ActionBar.Theme;
import org.telegram.ui.Cells.TextCell;
import org.telegram.ui.Components.LayoutHelper;

/**
 * Appearance of messages that were kept in the chat after being deleted.
 */
public class FluxGramDeletedActivity extends FluxGramSettingsPage {

    private DeletedPreviewView preview;

    private static final int[] COLORS = {
            0xFF9E9E9E, 0xFFFF2020, 0xFFE53935, 0xFFEC407A,
            0xFFD500F9, 0xFF8E24AA, 0xFF5C6BC0, 0xFF2962FF
    };

    @Override
    protected int getTitleRes() {
        return R.string.FluxGramDeletedTitle;
    }

    @Override
    protected void fillItems() {
        addHeader(R.string.FluxGramDeletedTitle);

        preview = new DeletedPreviewView(context());
        container.addView(preview, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, 150));

        addSwitch(R.string.FluxGramDeletedSemi, FluxGramConfig.deletedSemiTransparent(), true, value -> {
            FluxGramConfig.setDeletedSemiTransparent(value);
            preview.invalidate();
        });

        addValue(R.string.FluxGramDeletedMarker, markerName(FluxGramConfig.deletedMarker()), false, v -> showMarkerDialog());

        addView(new ColorPickerView(context()));
        addInfo(R.string.FluxGramDeletedInfo);
        addShadow();
    }

    private static int markerIcon(int marker) {
        switch (marker) {
            case FluxGramConfig.MARKER_TRASH:
                return R.drawable.msg_delete;
            case FluxGramConfig.MARKER_CROSS:
                return R.drawable.msg_close;
            case FluxGramConfig.MARKER_EYE:
                return R.drawable.msg_views;
            default:
                return R.drawable.msg_block;
        }
    }

    private static CharSequence markerName(int marker) {
        switch (marker) {
            case FluxGramConfig.MARKER_TRASH:
                return LocaleController.getString(R.string.FluxGramDeletedMarkerTrash);
            case FluxGramConfig.MARKER_CROSS:
                return LocaleController.getString(R.string.FluxGramDeletedMarkerCross);
            case FluxGramConfig.MARKER_EYE:
                return LocaleController.getString(R.string.FluxGramDeletedMarkerEye);
            default:
                return LocaleController.getString(R.string.FluxGramDeletedMarkerNone);
        }
    }

    private void showMarkerDialog() {
        final LinearLayout layout = new LinearLayout(getParentActivity());
        layout.setOrientation(LinearLayout.VERTICAL);
        final int[] markers = {
                FluxGramConfig.MARKER_NONE, FluxGramConfig.MARKER_TRASH,
                FluxGramConfig.MARKER_CROSS, FluxGramConfig.MARKER_EYE
        };
        final AlertDialog[] dialog = new AlertDialog[1];
        for (int i = 0; i < markers.length; i++) {
            TextCell cell = new TextCell(getParentActivity(), getResourceProvider());
            cell.setTextAndIcon(markerName(markers[i]), markerIcon(markers[i]), i != markers.length - 1);
            final int marker = markers[i];
            cell.setOnClickListener(v -> {
                FluxGramConfig.setDeletedMarker(marker);
                dialog[0].dismiss();
                rebuild();
            });
            layout.addView(cell, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, 50));
        }
        AlertDialog.Builder builder = new AlertDialog.Builder(getParentActivity(), getResourceProvider());
        builder.setTitle(LocaleController.getString(R.string.FluxGramDeletedMarker));
        builder.setView(layout);
        builder.setNegativeButton(LocaleController.getString(R.string.Cancel), null);
        dialog[0] = builder.show();
    }

    private class ColorPickerView extends View {

        private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint ringPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final int radius = AndroidUtilities.dp(10);
        private final int padding = AndroidUtilities.dp(16);
        private final int gap = AndroidUtilities.dp(12);

        ColorPickerView(Context context) {
            super(context);
            setBackgroundColor(Theme.getColor(Theme.key_windowBackgroundWhite));
            ringPaint.setStyle(Paint.Style.STROKE);
            ringPaint.setStrokeWidth(AndroidUtilities.dp(2));
        }

        @Override
        protected void onDraw(Canvas canvas) {
            super.onDraw(canvas);
            final int selected = FluxGramConfig.deletedMarkerColor();
            final int available = getWidth() - padding * 2;
            final int step = COLORS.length > 1 ? available / (COLORS.length - 1) : 0;
            final int cy = getHeight() / 2;
            for (int i = 0; i < COLORS.length; i++) {
                int cx = padding + step * i;
                paint.setColor(COLORS[i]);
                canvas.drawCircle(cx, cy, radius, paint);
                if (COLORS[i] == selected) {
                    ringPaint.setColor(COLORS[i]);
                    canvas.drawCircle(cx, cy, radius + AndroidUtilities.dp(5), ringPaint);
                }
            }
        }

        @Override
        public boolean onTouchEvent(android.view.MotionEvent event) {
            if (event.getAction() == android.view.MotionEvent.ACTION_UP) {
                final int available = getWidth() - padding * 2;
                final int step = COLORS.length > 1 ? available / (COLORS.length - 1) : 0;
                if (step > 0) {
                    int index = Math.round((event.getX() - padding) / step);
                    index = Math.max(0, Math.min(COLORS.length - 1, index));
                    FluxGramConfig.setDeletedMarkerColor(COLORS[index]);
                    invalidate();
                    if (preview != null) {
                        preview.invalidate();
                    }
                }
                return true;
            }
            return event.getAction() == android.view.MotionEvent.ACTION_DOWN || super.onTouchEvent(event);
        }
    }

    private class DeletedPreviewView extends View {

        private final Paint bubblePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint avatarPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint namePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final TextPaint textPaint = new TextPaint(Paint.ANTI_ALIAS_FLAG);
        private final TextPaint timePaint = new TextPaint(Paint.ANTI_ALIAS_FLAG);
        private final TextPaint avatarTextPaint = new TextPaint(Paint.ANTI_ALIAS_FLAG);
        private final RectF rect = new RectF();
        private StaticLayout textLayout;

        DeletedPreviewView(Context context) {
            super(context);
            namePaint.setColor(0xFFE0A65C);
            namePaint.setTextSize(AndroidUtilities.dp(13));
            textPaint.setColor(Theme.getColor(Theme.key_windowBackgroundWhiteBlackText));
            textPaint.setTextSize(AndroidUtilities.dp(14));
            timePaint.setColor(Theme.getColor(Theme.key_windowBackgroundWhiteGrayText2));
            timePaint.setTextSize(AndroidUtilities.dp(11));
            avatarTextPaint.setColor(0xFFFFFFFF);
            avatarTextPaint.setTextSize(AndroidUtilities.dp(16));
            avatarTextPaint.setTextAlign(Paint.Align.CENTER);
        }

        @Override
        protected void onDraw(Canvas canvas) {
            super.onDraw(canvas);
            final int avatarSize = AndroidUtilities.dp(32);
            final int left = AndroidUtilities.dp(16) + avatarSize + AndroidUtilities.dp(8);
            final int right = getWidth() - AndroidUtilities.dp(16);
            final int top = AndroidUtilities.dp(24);
            final int bubbleHeight = AndroidUtilities.dp(74);
            final int alpha = FluxGramConfig.deletedSemiTransparent() ? (int) (255 * 0.55f) : 255;

            avatarPaint.setColor(0xFFE2A15A);
            canvas.drawCircle(AndroidUtilities.dp(16) + avatarSize / 2f, top + bubbleHeight / 2f, avatarSize / 2f, avatarPaint);
            canvas.drawText("J", AndroidUtilities.dp(16) + avatarSize / 2f, top + bubbleHeight / 2f + AndroidUtilities.dp(6), avatarTextPaint);

            bubblePaint.setColor(Theme.getColor(Theme.key_chat_inBubble));
            bubblePaint.setAlpha(alpha);
            rect.set(left, top, right, top + bubbleHeight);
            canvas.drawRoundRect(rect, AndroidUtilities.dp(14), AndroidUtilities.dp(14), bubblePaint);

            namePaint.setAlpha(alpha);
            canvas.drawText("Jennifer", left + AndroidUtilities.dp(10), top + AndroidUtilities.dp(20), namePaint);

            if (textLayout == null) {
                final String text = "do they really have to keep changing the UI every update..?";
                textLayout = StaticLayout.Builder.obtain(text, 0, text.length(), textPaint, right - left - AndroidUtilities.dp(20))
                        .setAlignment(Layout.Alignment.ALIGN_NORMAL)
                        .setMaxLines(2)
                        .setLineSpacing(0, 1.05f)
                        .build();
            }
            textPaint.setAlpha(alpha);
            canvas.save();
            canvas.translate(left + AndroidUtilities.dp(10), top + AndroidUtilities.dp(26));
            textLayout.draw(canvas);
            canvas.restore();

            final String time = "15:15";
            final int timeX = right - AndroidUtilities.dp(10) - (int) timePaint.measureText(time);
            final int timeY = top + bubbleHeight - AndroidUtilities.dp(9);
            timePaint.setAlpha(alpha);
            canvas.drawText(time, timeX, timeY, timePaint);

            if (FluxGramConfig.deletedMarker() != FluxGramConfig.MARKER_NONE) {
                Drawable marker = getResources().getDrawable(markerIcon(FluxGramConfig.deletedMarker())).mutate();
                marker.setTint(FluxGramConfig.deletedMarkerColor());
                marker.setAlpha(alpha);
                final int size = AndroidUtilities.dp(12);
                final int markerX = timeX - size - AndroidUtilities.dp(5);
                marker.setBounds(markerX, timeY - size, markerX + size, timeY);
                marker.draw(canvas);
            }
        }
    }
}
