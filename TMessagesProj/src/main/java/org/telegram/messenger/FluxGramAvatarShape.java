package org.telegram.messenger;

import android.graphics.Path;
import android.graphics.RectF;
import android.os.Handler;
import android.os.Looper;
import android.os.SystemClock;
import android.view.View;

import org.telegram.ui.LaunchActivity;

/**
 * Material You Expressive 3 avatar shapes for FluxGram.
 *
 * <p>Renders avatar clips / placeholders with expressive shapes (flower, clover,
 * scalloped cookie, burst, squircle, square, ...) and a continuously morphing
 * shape. Shapes are pure {@link Path} geometry, no external libraries.</p>
 */
public final class FluxGramAvatarShape {

    /* Shape ids, stored in preferences. */
    public static final int SHAPE_CIRCLE = 0;
    public static final int SHAPE_SQUARE = 1;
    public static final int SHAPE_SQUIRCLE = 2;
    public static final int SHAPE_ROUNDED_SQUARE = 3;
    public static final int SHAPE_FLOWER = 4;
    public static final int SHAPE_CLOVER = 5;
    public static final int SHAPE_BURST = 6;
    public static final int SHAPE_COOKIE = 7;
    public static final int SHAPE_MORPH = 8;

    public static final int SHAPE_COUNT = 9;

    /** String resource ids for picker. */
    public static int nameRes(int shape) {
        switch (normalize(shape)) {
            case SHAPE_SQUARE: return R.string.FluxGramShapeSquare;
            case SHAPE_SQUIRCLE: return R.string.FluxGramShapeSquircle;
            case SHAPE_ROUNDED_SQUARE: return R.string.FluxGramShapeRoundedSquare;
            case SHAPE_FLOWER: return R.string.FluxGramShapeFlower;
            case SHAPE_CLOVER: return R.string.FluxGramShapeClover;
            case SHAPE_BURST: return R.string.FluxGramShapeBurst;
            case SHAPE_COOKIE: return R.string.FluxGramShapeCookie;
            case SHAPE_MORPH: return R.string.FluxGramShapeMorph;
            default: return R.string.FluxGramShapeCircle;
        }
    }

    /** Name for previews. */
    public static int currentShape() {
        return FluxGramConfig.avatarShape();
    }

    public static int normalize(int shape) {
        if (shape < 0 || shape >= SHAPE_COUNT) return SHAPE_CIRCLE;
        return shape;
    }

    /** Whether any non-circle avatar shape is active. */
    public static boolean isActive() {
        updateMorphScheduling();
        return FluxGramConfig.avatarShape() != SHAPE_CIRCLE;
    }

    /**
     * Replaces a circular avatar clip when the image receiver draws a fully
     * rounded square (all four corner radii equal to half the size), which is
     * how Telegram draws avatars. Other rounded images are untouched.
     */
    public static boolean shouldReplaceCircle(RectF rect, int[] roundRadius) {
        if (!isActive()) return false;
        if (rect == null || rect.width() <= 0 || rect.height() <= 0) return false;
        if (roundRadius == null || roundRadius.length < 4) return false;
        int r = roundRadius[0];
        if (r <= 0) return false;
        for (int i = 1; i < 4; i++) {
            if (roundRadius[i] != r) return false;
        }
        float min = Math.min(rect.width(), rect.height());
        // avatar: radius == half of the (square) bounds
        if (r * 2f < min - 1.5f) return false;
        return true;
    }

    /** Same check for AvatarDrawable placeholders, which draw a plain circle. */
    public static boolean shouldReplaceCircle(float size) {
        return isActive() && size > 0;
    }

    /** Builds the current shape path inside {@code rect}. */
    public static Path buildPath(RectF rect) {
        Path path = new Path();
        addToPath(path, rect);
        return path;
    }

    public static void addToPath(Path path, RectF rect) {
        addToPath(path, rect, FluxGramConfig.avatarShape());
    }

    public static void addToPath(Path path, RectF rect, int shape) {
        shape = normalize(shape);
        float left = rect.left;
        float top = rect.top;
        float w = rect.width();
        float h = rect.height();
        float side = Math.min(w, h);
        if (side <= 0) return;
        float cx = left + w / 2f;
        float cy = top + h / 2f;
        float radius = side / 2f;

        // inscribe square shapes in the bounding box
        float halfSide = side / 2f;
        switch (shape) {
            case SHAPE_SQUARE:
                path.addRect(cx - halfSide, cy - halfSide, cx + halfSide, cy + halfSide, Path.Direction.CW);
                return;
            case SHAPE_ROUNDED_SQUARE: {
                float r = side * 0.22f;
                path.addRoundRect(cx - halfSide, cy - halfSide, cx + halfSide, cy + halfSide, r, r, Path.Direction.CW);
                return;
            }
            case SHAPE_SQUIRCLE:
                addSuperellipse(path, cx, cy, radius, 4f);
                return;
            case SHAPE_MORPH:
                addMorph(path, cx, cy, radius);
                return;
            default:
                addRadial(path, cx, cy, radius, shape, 0f);
        }
    }

    /** Convenience overload with float bounds. */
    public static void addToPath(Path path, float left, float top, float right, float bottom, int shape) {
        RectF rect = new RectF(left, top, right, bottom);
        addToPath(path, rect, shape);
    }

    /* ------------------------------------------------------------------ */
    /* Geometry                                                            */
    /* ------------------------------------------------------------------ */

    private static final int SAMPLES = 96;

    /** Shapes that share a common radial scan so they can morph into each other. */
    private static final int[] MORPH_SHAPES = {
            SHAPE_CIRCLE, SHAPE_FLOWER, SHAPE_BURST, SHAPE_COOKIE, SHAPE_CLOVER, SHAPE_CIRCLE
    };

    /** Milliseconds per segment of the morph cycle. */
    private static final long MORPH_SEGMENT_MS = 1100L;
    private static final long MORPH_CYCLE_MS = MORPH_SEGMENT_MS * (MORPH_SHAPES.length - 1);

    /** Superellipse |x|^n + |y|^n = 1, sampled; n=4 gives a squircle. */
    private static void addSuperellipse(Path path, float cx, float cy, float radius, float n) {
        float exponent = 2f / n;
        boolean first = true;
        for (int i = 0; i <= SAMPLES; i++) {
            double t = (Math.PI * 2.0 * i) / SAMPLES;
            double c = Math.cos(t);
            double s = Math.sin(t);
            float x = sign(c) * (float) Math.pow(Math.abs(c), exponent);
            float y = sign(s) * (float) Math.pow(Math.abs(s), exponent);
            float px = cx + x * radius;
            float py = cy + y * radius;
            if (first) { path.moveTo(px, py); first = false; } else { path.lineTo(px, py); }
        }
        path.close();
    }

    private static int sign(double v) { return v > 0 ? 1 : v < 0 ? -1 : 0; }

    /** Radial shape sampled as a smooth polygon, normalized to touch {@code radius}. */
    private static void addRadial(Path path, float cx, float cy, float radius, int shape, float phase) {
        float[] samples = new float[SAMPLES];
        float maxR = 0f;
        for (int i = 0; i < SAMPLES; i++) {
            double theta = (Math.PI * 2.0 * i) / SAMPLES;
            float r = radial(shape, theta, phase);
            samples[i] = r;
            if (r > maxR) maxR = r;
        }
        float norm = maxR > 0f ? 1f / maxR : 1f;
        boolean first = true;
        for (int i = 0; i <= SAMPLES; i++) {
            int idx = i % SAMPLES;
            double theta = (Math.PI * 2.0 * idx) / SAMPLES;
            float r = samples[idx] * norm * radius;
            float px = cx + (float) (r * Math.cos(theta));
            float py = cy + (float) (r * Math.sin(theta));
            if (first) { path.moveTo(px, py); first = false; } else { path.lineTo(px, py); }
        }
        path.close();
    }

    /** Raw radius (unnormalized) of a radial shape at angle {@code theta}. */
    private static float radial(int shape, double theta, float phase) {
        double a = theta + phase;
        switch (shape) {
            case SHAPE_FLOWER:
                // 4-petal flower, Material You Expressive "Flower"
                return 0.80f + 0.20f * (float) Math.cos(4 * a);
            case SHAPE_CLOVER:
                // 4-leaf clover
                return 0.70f + 0.30f * (float) Math.cos(4 * a);
            case SHAPE_BURST:
                // soft 12-point burst / sunny scallop
                return 1.0f - 0.16f + 0.16f * (float) Math.cos(12 * a);
            case SHAPE_COOKIE:
                // scalloped cookie, 8 soft scallops
                return 1.0f - 0.12f + 0.12f * (float) Math.cos(8 * a);
            case SHAPE_CIRCLE:
            default:
                return 1f;
        }
    }

    /** Interpolated morph between expressive shapes over time. */
    private static void addMorph(Path path, float cx, float cy, float radius) {
        long now = SystemClock.uptimeMillis() % MORPH_CYCLE_MS;
        int segment = (int) (now / MORPH_SEGMENT_MS);
        float t = (now % MORPH_SEGMENT_MS) / (float) MORPH_SEGMENT_MS;
        // smoothstep + emphasized easing, Material motion style
        float ease = t * t * (3f - 2f * t);
        int shapeA = MORPH_SHAPES[segment];
        int shapeB = MORPH_SHAPES[segment + 1];

        float[] samples = new float[SAMPLES];
        float maxR = 0f;
        // sample both shapes on the shared scan; per-shape normalization happens after blending
        float normA = norm(shapeA);
        float normB = norm(shapeB);
        for (int i = 0; i < SAMPLES; i++) {
            double theta = (Math.PI * 2.0 * i) / SAMPLES;
            float ra = radial(shapeA, theta, 0f) * normA;
            float rb = radial(shapeB, theta, 0f) * normB;
            float r = ra + (rb - ra) * ease;
            samples[i] = r;
            if (r > maxR) maxR = r;
        }
        // keep it inscribed: don't let blending push points outside the bounding circle
        float scale = maxR > 1.02f ? 1.02f / maxR : 1f;
        boolean first = true;
        for (int i = 0; i <= SAMPLES; i++) {
            int idx = i % SAMPLES;
            double theta = (Math.PI * 2.0 * idx) / SAMPLES;
            float r = samples[idx] * scale * radius;
            float px = cx + (float) (r * Math.cos(theta));
            float py = cy + (float) (r * Math.sin(theta));
            if (first) { path.moveTo(px, py); first = false; } else { path.lineTo(px, py); }
        }
        path.close();
    }

    /** Precomputed per-shape normalization so radial()*norm touches 1. */
    private static float norm(int shape) {
        Float cached = NORM_CACHE.get(shape);
        if (cached != null) return cached;
        float maxR = 0f;
        for (int i = 0; i < SAMPLES; i++) {
            double theta = (Math.PI * 2.0 * i) / SAMPLES;
            maxR = Math.max(maxR, radial(shape, theta, 0f));
        }
        float norm = maxR > 0f ? 1f / maxR : 1f;
        NORM_CACHE.put(shape, norm);
        return norm;
    }

    private static final java.util.concurrent.ConcurrentHashMap<Integer, Float> NORM_CACHE = new java.util.concurrent.ConcurrentHashMap<>();

    /* ------------------------------------------------------------------ */
    /* Morph animation scheduling                                          */
    /* ------------------------------------------------------------------ */

    private static final Handler MAIN_HANDLER = new Handler(Looper.getMainLooper());
    private static boolean morphRunning;

    private static final Runnable MORPH_TICK = new Runnable() {
        @Override
        public void run() {
            if (!morphRunning) return;
            invalidateRoot();
            MAIN_HANDLER.postDelayed(this, 32);
        }
    };

    /** Start or stop the periodic repaints required by {@link #SHAPE_MORPH}. */
    public static void updateMorphScheduling() {
        boolean want = FluxGramConfig.avatarShape() == SHAPE_MORPH;
        if (want == morphRunning) return;
        morphRunning = want;
        if (want) {
            MAIN_HANDLER.post(MORPH_TICK);
        } else {
            MAIN_HANDLER.removeCallbacks(MORPH_TICK);
        }
    }

    private static void invalidateRoot() {
        try {
            if (LaunchActivity.instance == null) return;
            View decor = LaunchActivity.instance.getWindow() == null ? null : LaunchActivity.instance.getWindow().getDecorView();
            if (decor != null) decor.postInvalidateOnAnimation();
        } catch (Throwable ignore) {
        }
    }

    private FluxGramAvatarShape() {
    }
}
