package io.github.hyperdream.module;

import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.view.View;

/** Small, fresh snapshot of the scroll sibling only: never reads back the bar or previous frames. */
final class GlassBackdrop {
    private Bitmap bitmap;
    private final int[] sourcePosition = new int[2], targetPosition = new int[2];
    private int[] pixels, scratch;
    private boolean dirty = true;
    void dirty() { dirty = true; }
    void clear() { bitmap = null; pixels = null; scratch = null; dirty = true; }
    Bitmap capture(View source, View target, int background) {
        int w = Math.max(1, target.getWidth() / 6), h = Math.max(1, target.getHeight() / 6);
        if (target.getWidth() <= 0 || target.getHeight() <= 0 || source == null) return null;
        if (bitmap == null || bitmap.getWidth() != w || bitmap.getHeight() != h) {
            bitmap = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888);
            pixels = new int[w * h]; scratch = new int[w * h]; dirty = true;
        }
        if (!dirty) return bitmap;
        dirty = false;
        // Erase every update, so transparency cannot accumulate into ghost trails.
        bitmap.eraseColor(background);
        source.getLocationInWindow(sourcePosition); target.getLocationInWindow(targetPosition);
        Canvas canvas = new Canvas(bitmap);
        canvas.scale((float) w / target.getWidth(), (float) h / target.getHeight());
        canvas.translate(sourcePosition[0] - targetPosition[0], sourcePosition[1] - targetPosition[1]);
        source.draw(canvas);
        bitmap.getPixels(pixels, 0, w, 0, 0, w, h);
        blur(pixels, scratch, w, h);
        bitmap.setPixels(pixels, 0, w, 0, 0, w, h);
        return bitmap;
    }
    static void blur(int[] pixels, int[] scratch, int w, int h) {
        // Two separable, edge-clamped box passes on a 1/6-resolution snapshot (~10dp frost).
        for (int pass = 0; pass < 2; pass++) {
            for (int y = 0; y < h; y++) for (int x = 0; x < w; x++) {
                int r = 0, g = 0, b = 0;
                for (int d = -2; d <= 2; d++) {
                    int c = pixels[y * w + Math.max(0, Math.min(w - 1, x + d))];
                    r += (c >> 16) & 255; g += (c >> 8) & 255; b += c & 255;
                }
                scratch[y * w + x] = 0xff000000 | ((r / 5) << 16) | ((g / 5) << 8) | (b / 5);
            }
            for (int y = 0; y < h; y++) for (int x = 0; x < w; x++) {
                int r = 0, g = 0, b = 0;
                for (int d = -2; d <= 2; d++) {
                    int c = scratch[Math.max(0, Math.min(h - 1, y + d)) * w + x];
                    r += (c >> 16) & 255; g += (c >> 8) & 255; b += c & 255;
                }
                pixels[y * w + x] = 0xff000000 | ((r / 5) << 16) | ((g / 5) << 8) | (b / 5);
            }
        }
    }
}
