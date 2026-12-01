package io.github.hyperdream.module;

import android.content.Context;
import android.animation.ValueAnimator;
import android.view.ViewConfiguration;
import android.view.accessibility.AccessibilityManager;
import android.view.animation.OvershootInterpolator;
import android.util.AttributeSet;
import android.graphics.*;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewOutlineProvider;
import com.google.android.material.color.MaterialColors;
import androidx.core.graphics.ColorUtils;
import com.google.android.material.bottomnavigation.BottomNavigationView;

/** Accessible Material destinations on a compact, bounded floating surface in every theme. */
public final class StudioNavigationView extends BottomNavigationView {
    public static final int HYPERSOUND = 1;
    /** Historical ordinal retained for saved navigation state; this destination is HyperSound now. */
    public static final int HOME = 0, ANIMATOR = HYPERSOUND, FINGERPRINTS = 2, DEVICE = 3, ICONS = 4, TAB_COUNT = 5;
    private static final int[] IDS = {R.id.nav_home, R.id.nav_animator, R.id.nav_fingerprints, R.id.nav_device, R.id.nav_icons};
    public interface OnTabSelectedListener { void onTabSelected(int tab); }

    private final Paint surface = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.FILTER_BITMAP_FLAG);
    private final RectF bounds = new RectF();
    private final Path clip = new Path();
    private final GlassBackdrop backdrop = new GlassBackdrop();
    private final GlassLens lens = new GlassLens();
    private Bitmap barScene;
    private Canvas sceneCanvas;
    private float lensX = Float.NaN, lensTarget = Float.NaN, lensStretch;
    private ValueAnimator lensAnimator;
    private float downX;
    private boolean dragging, trackingTouch;
    private View backdropSource;
    private boolean glass;
    private float touchX = -1;
    private int backgroundColor, surfaceColor, primaryColor;

    public StudioNavigationView(Context context, AttributeSet attrs) { super(context, attrs); }

    public void configureSurface(View source) {
        backdropSource = source;
        glass = StudioThemes.GLASS.equals(StudioThemes.read(getContext())) && !StudioThemes.opaque(getContext());
        backgroundColor = MaterialColors.getColor(this, com.google.android.material.R.attr.colorSurface);
        surfaceColor = MaterialColors.getColor(this, com.google.android.material.R.attr.colorSurfaceContainer);
        primaryColor = MaterialColors.getColor(this, com.google.android.material.R.attr.colorPrimary);
        setBackgroundColor(Color.TRANSPARENT);
        setOutlineProvider(new ViewOutlineProvider() {
            @Override public void getOutline(View view, Outline outline) {
                outline.setRoundRect(0, 0, view.getWidth(), view.getHeight(), view.getHeight() / 2f);
            }
        });
        setClipToOutline(true);
        setPadding(4, 0, 4, 0);
        refreshBackdrop();
    }

    public void refreshBackdrop() { backdrop.dirty(); invalidate(); }

    @Override protected void onMeasure(int width, int height) {
        int cap = Math.round(440 * getResources().getDisplayMetrics().density);
        if (MeasureSpec.getSize(width) > cap) width = MeasureSpec.makeMeasureSpec(cap, MeasureSpec.EXACTLY);
        super.onMeasure(width, height);
    }

    @Override protected void onDraw(Canvas canvas) {
        // Glass captures surface + the *real* accessible tab children together in dispatchDraw.
        if (!glass) drawSurface(canvas);
        super.onDraw(canvas);
    }

    private void drawSurface(Canvas canvas) {
        bounds.set(0, 0, getWidth(), getHeight());
        float radius = getHeight() / 2f;
        // Android outline clipping is not applied to software canvases: clip explicitly as well.
        clip.reset(); clip.addRoundRect(bounds, radius, radius, Path.Direction.CW);
        int save = canvas.save(); canvas.clipPath(clip);
        surface.setShader(null); surface.setStyle(Paint.Style.FILL);
        if (glass) {
            Bitmap image = backdrop.capture(backdropSource, this, backgroundColor);
            if (image != null) { surface.setAlpha(255); canvas.drawBitmap(image, null, bounds, surface); }
            surface.setColor(ColorUtils.setAlphaComponent(surfaceColor, 176));
            canvas.drawRoundRect(bounds, radius, radius, surface);
            surface.setShader(new LinearGradient(0, 0, getWidth() * .7f, getHeight(),
                    new int[]{0x42ffffff, 0x05ffffff, ColorUtils.setAlphaComponent(primaryColor, 14)},
                    new float[]{0, .5f, 1}, Shader.TileMode.CLAMP));
            canvas.drawRoundRect(bounds, radius, radius, surface);
            if (touchX >= 0 && StudioAppearance.motion(getContext())) {
                surface.setShader(new RadialGradient(touchX, radius, getHeight(),
                        0x44ffffff, 0x00ffffff, Shader.TileMode.CLAMP));
                canvas.drawRoundRect(bounds, radius, radius, surface);
            }
            surface.setShader(null); surface.setStyle(Paint.Style.STROKE);
            surface.setStrokeWidth(getResources().getDisplayMetrics().density);
            surface.setColor(ColorUtils.setAlphaComponent(
                    MaterialColors.getColor(this, com.google.android.material.R.attr.colorOnSurface), 42));
            bounds.inset(.75f, .75f); canvas.drawRoundRect(bounds, radius, radius, surface);
        } else {
            surface.setColor(surfaceColor); canvas.drawRoundRect(bounds, radius, radius, surface);
        }
        surface.setShader(null); surface.setStyle(Paint.Style.FILL); surface.setAlpha(255);
        canvas.restoreToCount(save);
    }

    @Override protected void dispatchDraw(Canvas canvas) {
        if (!glass || getWidth() <= 0 || getHeight() <= 0) { super.dispatchDraw(canvas); return; }
        ensureScene();
        // Always erase. Never capture this view, the lens, or the last displayed frame.
        barScene.eraseColor(Color.TRANSPARENT);
        drawSurface(sceneCanvas);
        super.dispatchDraw(sceneCanvas);
        canvas.drawBitmap(barScene, 0, 0, surface);
        if (!trackingTouch) moveLens(tabCenter(getSelectedTab()), StudioAppearance.motion(getContext()));
        if (!Float.isFinite(lensX)) lensX = tabCenter(getSelectedTab());
        lens.draw(canvas, barScene, lensX, lensStretch, trackingTouch ? 1 : 0,
                getResources().getDisplayMetrics().density, surfaceColor, primaryColor);
    }

    private void ensureScene() {
        if (barScene == null || barScene.getWidth() != getWidth() || barScene.getHeight() != getHeight()) {
            barScene = Bitmap.createBitmap(getWidth(), getHeight(), Bitmap.Config.ARGB_8888);
            sceneCanvas = new Canvas(barScene);
        }
    }

    private float tabCenter(int tab) {
        View item = findViewById(IDS[Math.max(0, Math.min(TAB_COUNT - 1, tab))]);
        if (item != null && item.getWidth() > 0) {
            float x = item.getX() + item.getWidth() / 2f;
            android.view.ViewParent parent = item.getParent();
            while (parent instanceof View && parent != this) { x += ((View) parent).getX(); parent = parent.getParent(); }
            return x;
        }
        return getWidth() * (tab + .5f) / TAB_COUNT;
    }

    private int nearestTab(float x) {
        int closest = 0;
        for (int i = 1; i < TAB_COUNT; i++) if (Math.abs(tabCenter(i) - x) < Math.abs(tabCenter(closest) - x)) closest = i;
        return closest;
    }

    private void stopLens() {
        if (lensAnimator != null) { lensAnimator.cancel(); lensAnimator = null; }
        lensStretch = 0;
    }

    private void moveLens(float target, boolean animate) {
        if (!Float.isFinite(target) || getWidth() == 0) return;
        if (!Float.isFinite(lensX)) { lensX = lensTarget = target; return; }
        if (!animate) { stopLens(); lensX = lensTarget = target; return; }
        if (Float.compare(target, lensTarget) == 0) return;
        stopLens(); lensTarget = target;
        final float distance = Math.abs(target - lensX);
        lensAnimator = ValueAnimator.ofFloat(lensX, target);
        lensAnimator.setDuration(380);
        lensAnimator.setInterpolator(new OvershootInterpolator(.45f));
        lensAnimator.addUpdateListener(animation -> {
            lensX = (float) animation.getAnimatedValue();
            float f = animation.getAnimatedFraction();
            lensStretch = Math.min(.24f, distance / Math.max(1, getWidth()) * .65f) * Math.max(0, (float) Math.sin(Math.PI * f));
            invalidate();
        });
        lensAnimator.start();
    }

    @Override public boolean dispatchTouchEvent(MotionEvent event) {
        AccessibilityManager accessibility = getContext().getSystemService(AccessibilityManager.class);
        if (!glass || (accessibility != null && accessibility.isTouchExplorationEnabled())) return super.dispatchTouchEvent(event);
        final int action = event.getActionMasked();
        if (action == MotionEvent.ACTION_DOWN) {
            stopLens(); downX = event.getX(); dragging = false; trackingTouch = true;
            lensX = lensTarget = GlassLensMesh.clampCenter(downX, getWidth(), getHeight() * .47f);
            touchX = downX; invalidate();
            super.dispatchTouchEvent(event);
            return true; // Keep receiving up/cancel even when down falls in the menu's padding.
        }
        if (action == MotionEvent.ACTION_MOVE && trackingTouch) {
            if (!dragging && Math.abs(event.getX() - downX) > ViewConfiguration.get(getContext()).getScaledTouchSlop()) {
                dragging = true;
                MotionEvent cancel = MotionEvent.obtain(event); cancel.setAction(MotionEvent.ACTION_CANCEL);
                super.dispatchTouchEvent(cancel); cancel.recycle();
                if (getParent() != null) getParent().requestDisallowInterceptTouchEvent(true);
            }
            touchX = event.getX();
            lensX = lensTarget = GlassLensMesh.clampCenter(event.getX(), getWidth(), getHeight() * .47f);
            invalidate();
            if (dragging) return true;
        }
        if (action == MotionEvent.ACTION_UP || action == MotionEvent.ACTION_CANCEL) {
            boolean wasDragging = dragging; trackingTouch = false; dragging = false; touchX = -1;
            if (getParent() != null) getParent().requestDisallowInterceptTouchEvent(false);
            if (action == MotionEvent.ACTION_UP && wasDragging) setSelectedItemId(IDS[nearestTab(event.getX())]);
            boolean result = wasDragging || super.dispatchTouchEvent(event);
            // Force the drop to settle on the selected tab, including a canceled gesture.
            lensTarget = Float.NaN;
            moveLens(tabCenter(getSelectedTab()), StudioAppearance.motion(getContext()));
            invalidate(); return result;
        }
        return super.dispatchTouchEvent(event);
    }

    @Override protected void onVisibilityChanged(View view, int visibility) {
        super.onVisibilityChanged(view, visibility);
        if (visibility != VISIBLE) { stopLens(); trackingTouch = false; dragging = false; touchX = -1; lensX = lensTarget = Float.NaN; }
    }


    @Override protected void onSizeChanged(int w, int h, int oldw, int oldh) {
        super.onSizeChanged(w, h, oldw, oldh);
        if (backdrop != null) backdrop.dirty();
        stopLens(); lensX = lensTarget = Float.NaN;
        barScene = null; sceneCanvas = null;
    }
    @Override protected void onDetachedFromWindow() {
        backdrop.clear(); stopLens(); barScene = null; sceneCanvas = null;
        trackingTouch = false; dragging = false; lensX = lensTarget = Float.NaN;
        super.onDetachedFromWindow();
    }

    public void setOnTabSelectedListener(OnTabSelectedListener listener) {
        setOnItemSelectedListener(item -> {
            for (int i = 0; i < IDS.length; i++) {
                if (IDS[i] == item.getItemId()) { listener.onTabSelected(i); return true; }
            }
            return false;
        });
    }

    public int getSelectedTab() {
        for (int i = 0; i < IDS.length; i++) { if (getSelectedItemId() == IDS[i]) { return i; } }
        return HOME;
    }

    public void selectTab(int tab, boolean animate) {
        setSelectedItemId(IDS[Math.max(HOME, Math.min(TAB_COUNT-1, tab))]);
    }
}
