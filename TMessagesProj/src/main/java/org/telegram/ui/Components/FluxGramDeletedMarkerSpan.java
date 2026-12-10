package org.telegram.ui.Components;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.drawable.Drawable;
import android.text.style.ReplacementSpan;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import org.telegram.messenger.AndroidUtilities;
import org.telegram.messenger.FluxGramConfig;
import org.telegram.messenger.R;

/**
 * Small icon drawn in the time area of a message that was kept after being deleted.
 */
public class FluxGramDeletedMarkerSpan extends ReplacementSpan {

    private final Drawable drawable;
    private final int size;

    public FluxGramDeletedMarkerSpan(Context context) {
        final int marker = FluxGramConfig.deletedMarker();
        final int res;
        if (marker == FluxGramConfig.MARKER_CROSS) {
            res = R.drawable.msg_cancel;
        } else if (marker == FluxGramConfig.MARKER_EYE) {
            res = R.drawable.msg_views;
        } else {
            res = R.drawable.msg_delete;
        }
        size = AndroidUtilities.dp(12);
        drawable = context.getResources().getDrawable(res).mutate();
        drawable.setTint(FluxGramConfig.deletedMarkerColor());
    }

    @Override
    public int getSize(@NonNull Paint paint, CharSequence text, int start, int end, @Nullable Paint.FontMetricsInt fm) {
        return size + AndroidUtilities.dp(4);
    }

    @Override
    public void draw(@NonNull Canvas canvas, CharSequence text, int start, int end, float x, int top, int y, int bottom, @NonNull Paint paint) {
        final int centerY = (top + bottom) / 2;
        drawable.setBounds((int) x, centerY - size / 2, (int) x + size, centerY + size / 2);
        drawable.draw(canvas);
    }
}
