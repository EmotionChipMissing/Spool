package studio.spool.device;

import android.animation.Animator;
import android.animation.AnimatorListenerAdapter;
import android.animation.ValueAnimator;
import android.app.Activity;
import android.content.res.Configuration;
import android.graphics.*;
import android.os.Handler;
import android.os.Looper;
import android.view.*;
import android.view.animation.DecelerateInterpolator;

import org.json.JSONArray;
import org.json.JSONException;
import org.moi.scheme.MoiService;

/** Keep only the outgoing frame in memory. Moi draws the new live UI
 * underneath, including its own scroll state, text input and touch targets. */
public final class ThemeWave implements MoiService {
    private final Handler ui = new Handler(Looper.getMainLooper());
    private final Runnable timeout = this::clear;
    private ViewGroup root;
    private Channel channel;
    private int phase;
    private boolean dark;
    private Wave wave;
    private ValueAnimator animation;

    @Override public void attach(Activity activity, Channel sink) {
        root = activity.findViewById(android.R.id.content);
        channel = sink;
    }

    @Override public void update(String config, boolean rtl) {
        try {
            JSONArray a = new JSONArray(config);
            int next = a.getInt(0);
            boolean night = a.getBoolean(1);
            if (next == phase) return;
            if (next < 0 && next == -phase && wave != null && dark != night) {
                phase = next;
                Wave saved = wave;
                // Give the SDL surface a presentation frame before revealing it.
                root.postOnAnimation(() -> {
                    if (wave == saved) root.postOnAnimation(() -> reveal(saved));
                });
                return;
            }
            clear();
            phase = next;
            dark = night;
            if (next > 0) capture(next, (float)a.getDouble(2), (float)a.getDouble(3));
        } catch (JSONException | RuntimeException e) {
            clear(); // Moi's short guard timer also handles a disposed service.
        }
    }

    private static SurfaceView surface(View view) {
        if (view instanceof SurfaceView) return (SurfaceView)view;
        if (view instanceof ViewGroup) {
            ViewGroup group = (ViewGroup)view;
            for (int i = 0; i < group.getChildCount(); ++i) {
                SurfaceView found = surface(group.getChildAt(i));
                if (found != null) return found;
            }
        }
        return null;
    }

    private void ready(int id) {
        if (channel != null && channel.alive()) channel.emit("ready", Integer.toString(id));
    }

    private void capture(int id, float x, float y) {
        SurfaceView source = surface(root);
        int w = root.getWidth(), h = root.getHeight();
        if (!ValueAnimator.areAnimatorsEnabled() || source == null || w <= 0 || h <= 0
                || !source.getHolder().getSurface().isValid()) {
            ready(id);
            return;
        }
        // One GPU readback, capped at 10 MiB even on large displays.
        double scale = Math.min(1, Math.sqrt(2_600_000d / w / h));
        try {
            Bitmap frame = Bitmap.createBitmap((int)(w * scale), (int)(h * scale), Bitmap.Config.ARGB_8888);
            PixelCopy.request(source, frame, result -> {
                if (phase != id || root == null) { frame.recycle(); return; }
                try {
                    if (result == PixelCopy.SUCCESS && w == root.getWidth() && h == root.getHeight()) {
                        // Saved designs use native thumbnail views above the SDL surface.
                        Canvas extras = new Canvas(frame);
                        extras.scale((float)frame.getWidth() / w, (float)frame.getHeight() / h);
                        View branch = source;
                        while (branch.getParent() instanceof View && branch.getParent() != root)
                            branch = (View)branch.getParent();
                        for (int i = root.indexOfChild(branch) + 1; i < root.getChildCount(); ++i) {
                            View child = root.getChildAt(i);
                            if (!child.isShown()) continue;
                            extras.save();
                            extras.translate(child.getX(), child.getY());
                            child.draw(extras);
                            extras.restore();
                        }
                        wave = new Wave(root, frame, w, h, x, y, dark);
                        // SDL and the view hierarchy submit to different surfaces.
                        // Release the palette change only after our opaque first
                        // frame has reached the compositor. Otherwise, SDL can
                        // briefly show the entire new theme before the wave.
                        Wave saved = wave;
                        saved.onCovered = () -> {
                            if (phase == id && wave == saved) ready(id);
                        };
                        root.addView(saved, new ViewGroup.LayoutParams(w, h));
                        ui.postDelayed(timeout, 1200);
                        return;
                    } else frame.recycle();
                } catch (RuntimeException | OutOfMemoryError e) { clear(); }
                ready(id);
            }, ui);
        } catch (RuntimeException | OutOfMemoryError e) { ready(id); }
    }

    private void reveal(Wave saved) {
        if (saved != wave) return;
        if (!ValueAnimator.areAnimatorsEnabled()) { clear(); return; }
        animation = ValueAnimator.ofFloat(0, 1);
        animation.setDuration(540);
        animation.setInterpolator(new DecelerateInterpolator(1.05f));
        animation.addUpdateListener(a -> {
            saved.progress = (float)a.getAnimatedValue();
            saved.invalidate();
        });
        animation.addListener(new AnimatorListenerAdapter() {
            @Override public void onAnimationEnd(Animator a) {
                if (saved == wave) clear();
            }
        });
        ui.removeCallbacks(timeout);
        animation.start();
    }

    private void clear() {
        ui.removeCallbacks(timeout);
        phase = 0;
        if (animation != null) {
            animation.removeAllListeners();
            animation.cancel();
            animation = null;
        }
        if (wave != null) {
            root.removeView(wave);
            wave = null; // Drop the shader with the view after the render thread is done.
        }
    }

    @Override public void pause() { clear(); }
    @Override public void configurationChanged(Configuration c) { clear(); }
    @Override public void close() { clear(); root = null; channel = null; }

    private static final class Wave extends View {
        private final Paint image = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.FILTER_BITMAP_FLAG);
        private final Paint glow = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Path mask = new Path();
        private final float cx, cy, far, dp;
        private final int tint;
        private float progress;
        private Runnable onCovered;

        Wave(ViewGroup parent, Bitmap frame, int w, int h, float x, float y, boolean wasDark) {
            super(parent.getContext());
            setImportantForAccessibility(IMPORTANT_FOR_ACCESSIBILITY_NO);
            layout(0, 0, w, h);
            cx = x * w;
            cy = y * h;
            far = (float)Math.hypot(Math.max(cx, w - cx), Math.max(cy, h - cy));
            dp = getResources().getDisplayMetrics().density;
            tint = wasDark ? 0xffffb446 : 0xffb697ff;
            BitmapShader shader = new BitmapShader(frame, Shader.TileMode.CLAMP, Shader.TileMode.CLAMP);
            Matrix scale = new Matrix();
            scale.setScale((float)w / frame.getWidth(), (float)h / frame.getHeight());
            shader.setLocalMatrix(scale);
            image.setShader(shader);
            glow.setStrokeCap(Paint.Cap.ROUND);
        }

        @Override protected void onDraw(Canvas c) {
            float radius = far * progress;
            mask.rewind();
            mask.addCircle(cx, cy, radius, Path.Direction.CW);
            c.save();
            c.clipOutPath(mask);
            c.drawRect(0, 0, getWidth(), getHeight(), image);
            c.restore();
            if (onCovered != null) {
                Runnable covered = onCovered;
                onCovered = null;
                // Wait a full vsync after the initial draw, including on
                // Android 8 and 9 which lack frame-commit callbacks.
                postOnAnimation(() -> postOnAnimation(covered));
            }
            if (progress <= 0) return;
            glow.setStyle(Paint.Style.STROKE);
            glow.setColor(tint);
            glow.setAlpha((int)(42 * (1 - progress)));
            glow.setStrokeWidth(16 * dp);
            c.drawCircle(cx, cy, radius, glow);
            glow.setAlpha((int)(200 * (1 - progress)));
            glow.setStrokeWidth(2 * dp);
            c.drawCircle(cx, cy, radius, glow);
            // Alternating dots and rays expand briefly around the sun or moon.
            float p = Math.min(1, progress * 1.24f);
            if (p >= 1) return;
            glow.setAlpha((int)(255 * (1 - p * p)));
            glow.setStrokeWidth(2.5f * dp);
            c.save();
            c.translate(cx, cy);
            c.rotate(14 * p);
            for (int i = 0; i < 12; ++i) {
                float distance = (16 + p * (i % 3 == 0 ? 56 : 42)) * dp;
                if (i % 2 == 0) c.drawLine(distance, 0, distance + 10 * (1 - p) * dp, 0, glow);
                else c.drawPoint(distance, 0, glow);
                c.rotate(30);
            }
            c.restore();
        }
    }
}
