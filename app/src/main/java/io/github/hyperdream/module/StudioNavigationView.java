package io.github.hyperdream.module;

import android.content.Context;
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
    public static final int HOME = 0, ANIMATOR = 1, FINGERPRINTS = 2, DEVICE = 3, TAB_COUNT = 4;
    private static final int[] IDS = {R.id.nav_home, R.id.nav_animator, R.id.nav_fingerprints, R.id.nav_device};
    public interface OnTabSelectedListener { void onTabSelected(int tab); }

    private final Paint surface = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.FILTER_BITMAP_FLAG);
    private final RectF bounds = new RectF();
    private final Path clip = new Path();
    private final GlassBackdrop backdrop = new GlassBackdrop();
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
        bounds.set(0, 0, getWidth(), getHeight());
        float radius = getHeight() / 2f;
        // Android outline clipping is not applied to software canvases: clip explicitly as well.
        clip.reset(); clip.addRoundRect(bounds, radius, radius, Path.Direction.CW);
        int save = canvas.save(); canvas.clipPath(clip);
        surface.setShader(null); surface.setStyle(Paint.Style.FILL);
        if (glass) {
            Bitmap image = backdrop.capture(backdropSource, this, backgroundColor);
            if (image != null) { surface.setAlpha(255); canvas.drawBitmap(image, null, bounds, surface); }
            surface.setColor(ColorUtils.setAlphaComponent(surfaceColor, 220));
            canvas.drawRoundRect(bounds, radius, radius, surface);
            surface.setShader(new LinearGradient(0, 0, getWidth() * .7f, getHeight(),
                    new int[]{0x42ffffff, 0x05ffffff, ColorUtils.setAlphaComponent(primaryColor, 14)},
                    new float[]{0, .5f, 1}, Shader.TileMode.CLAMP));
            canvas.drawRoundRect(bounds, radius, radius, surface);
            if (touchX >= 0 && android.animation.ValueAnimator.areAnimatorsEnabled()) {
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
        super.onDraw(canvas);
    }

    @Override public boolean dispatchTouchEvent(MotionEvent event) {
        touchX = event.getActionMasked() == MotionEvent.ACTION_UP
                || event.getActionMasked() == MotionEvent.ACTION_CANCEL ? -1 : event.getX();
        if (glass) invalidate();
        return super.dispatchTouchEvent(event);
    }

    @Override protected void onSizeChanged(int w, int h, int oldw, int oldh) {
        super.onSizeChanged(w, h, oldw, oldh);
        if (backdrop != null) backdrop.dirty();
    }
    @Override protected void onDetachedFromWindow() {
        backdrop.clear();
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
        setSelectedItemId(IDS[Math.max(HOME, Math.min(DEVICE, tab))]);
    }
}
