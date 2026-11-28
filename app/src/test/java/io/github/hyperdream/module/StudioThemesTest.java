package io.github.hyperdream.module;

import static org.junit.Assert.*;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.*;
import org.robolectric.annotation.Config;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.view.View;
import android.content.Context;

@RunWith(RobolectricTestRunner.class)
@Config(sdk = 35)
public final class StudioThemesTest {
    @Test public void preservesMaterialUntilExplicitChoiceAndSanitizesUnknownValues() {
        Context context = RuntimeEnvironment.getApplication();
        assertEquals(StudioThemes.MATERIAL, StudioThemes.read(context));
        assertFalse(StudioThemes.chosen(context));
        assertEquals(StudioThemes.MATERIAL, StudioThemes.sanitize("unknown"));
        for (String theme : StudioThemes.IDS) {
            StudioThemes.select(context, theme);
            assertEquals(theme, StudioThemes.read(context));
            assertTrue(StudioThemes.chosen(context));
        }
    }
    @Test public void opacityIsIndependentFromThemeChoice() {
        Context context = RuntimeEnvironment.getApplication();
        StudioThemes.opaque(context, true);
        assertTrue(StudioThemes.opaque(context));
        assertFalse(StudioThemes.chosen(context));
    }
    @Test public void allThemesInflateWithFloatingNavigationAndRetainedControls() {
        Context context = RuntimeEnvironment.getApplication();
        for (String theme : StudioThemes.IDS) {
            StudioThemes.select(context, theme);
            try (org.robolectric.android.controller.ActivityController<MainActivity> controller =
                         Robolectric.buildActivity(MainActivity.class).setup()) {
                MainActivity activity = controller.get();
                View root = activity.findViewById(R.id.screen_root);
                root.measure(View.MeasureSpec.makeMeasureSpec(360, View.MeasureSpec.EXACTLY),
                        View.MeasureSpec.makeMeasureSpec(800, View.MeasureSpec.EXACTLY));
                root.layout(0, 0, 360, 800);
                View nav = activity.findViewById(R.id.studio_navigation);
                android.widget.FrameLayout.LayoutParams params = (android.widget.FrameLayout.LayoutParams) nav.getLayoutParams();
                assertTrue(params.leftMargin > 0 && params.bottomMargin > 0);
                assertTrue(nav.getWidth() < root.getWidth());
                assertTrue(nav.getHeight() >= 48 * activity.getResources().getDisplayMetrics().density);
                assertNotNull(activity.findViewById(R.id.choose_theme));
                assertNotNull(activity.findViewById(R.id.export_launcher));
                assertNotNull(activity.findViewById(R.id.hook_report_button));
                root.draw(new Canvas(Bitmap.createBitmap(360, 800, Bitmap.Config.ARGB_8888)));
            }
        }
    }
    @Test public void chooserHasNoPreselectedNewThemeAndCancelDoesNotWrite() {
        try (org.robolectric.android.controller.ActivityController<MainActivity> controller =
                     Robolectric.buildActivity(MainActivity.class).setup()) {
            MainActivity activity = controller.get();
            activity.findViewById(R.id.choose_theme).performClick();
            androidx.appcompat.app.AlertDialog dialog = (androidx.appcompat.app.AlertDialog)
                    org.robolectric.shadows.ShadowDialog.getLatestDialog();
            assertEquals(4, dialog.getListView().getCount());
            assertEquals(-1, dialog.getListView().getCheckedItemPosition());
            assertFalse(dialog.getButton(-1).isEnabled());
            dialog.getButton(-2).performClick();
            Shadows.shadowOf(android.os.Looper.getMainLooper()).idle();
            assertFalse(StudioThemes.chosen(activity));
        }
    }
    @Test public void tappingAThemeOnlyStagesItUntilApplyAndCancelDiscardsIt() {
        try (org.robolectric.android.controller.ActivityController<MainActivity> controller =
                     Robolectric.buildActivity(MainActivity.class).setup()) {
            MainActivity activity = controller.get();
            activity.findViewById(R.id.choose_theme).performClick();
            androidx.appcompat.app.AlertDialog dialog = (androidx.appcompat.app.AlertDialog)
                    org.robolectric.shadows.ShadowDialog.getLatestDialog();
            android.widget.ListView list = dialog.getListView();
            list.performItemClick(null, 2, 2);
            assertTrue(dialog.getButton(-1).isEnabled());
            assertFalse(StudioThemes.chosen(activity));
            dialog.getButton(-2).performClick();
            Shadows.shadowOf(android.os.Looper.getMainLooper()).idle();
            assertEquals(StudioThemes.MATERIAL, StudioThemes.read(activity));
            assertFalse(StudioThemes.chosen(activity));
        }
    }
    @Test public void blurKeepsUniformImageStableAndSpreadsSingleBrightPixel() {
        int[] uniform = new int[25]; java.util.Arrays.fill(uniform, 0xff808080);
        GlassBackdrop.blur(uniform, new int[25], 5, 5);
        for (int color : uniform) assertEquals(0xff808080, color);
        int[] pixels = new int[25]; java.util.Arrays.fill(pixels, 0xff000000); pixels[12] = 0xffffffff;
        GlassBackdrop.blur(pixels, new int[25], 5, 5);
        assertNotEquals(0xffffffff, pixels[12]); assertNotEquals(0xff000000, pixels[11]);
    }
}
