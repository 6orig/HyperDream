package io.github.hyperdream.module;
import static org.junit.Assert.*;
import android.content.*;
import android.graphics.*;
import android.view.*;
import android.widget.*;
import com.google.android.material.slider.Slider;
import org.junit.*;
import org.junit.runner.RunWith;
import org.robolectric.*;
import org.robolectric.annotation.*;
@RunWith(RobolectricTestRunner.class) @Config(sdk=35)
public final class MotionLabTest {
    @Test public void durationRangePersistsAndRestoresWithoutForcingQuickPreset(){
        try(var controller=Robolectric.buildActivity(MainActivity.class).setup()){
            MainActivity a=controller.get();SettingsStore.write(a,new AnimationSettings(true,7.345f,"cubic_out",false));controller.recreate();a=controller.get();
            assertEquals(7.345f,((Slider)a.findViewById(R.id.duration_slider)).getValue(),.001f);
            assertEquals(-1,((RadioGroup)a.findViewById(R.id.duration_presets)).getCheckedRadioButtonId());
            assertEquals(10000,NativeDurationConfig.permille(new AnimationSettings(true,10)));
            assertEquals(100,NativeDurationConfig.permille(new AnimationSettings(true,.1f)));
        }
    }
    @Test public void graphKeyboardEditsCustomCurveAndNativeConfigDoesNotReceiveIt(){
        try(var controller=Robolectric.buildActivity(MainActivity.class).setup()){
            MainActivity a=controller.get();CurveEditorView graph=a.findViewById(R.id.curve_graph);
            graph.onKeyDown(KeyEvent.KEYCODE_DPAD_RIGHT,new KeyEvent(KeyEvent.ACTION_DOWN,KeyEvent.KEYCODE_DPAD_RIGHT));
            assertTrue(BezierCurve.validCustom(SettingsStore.read(a).curve));
            assertFalse(NativeDurationConfig.command(true,1000).contains("bezier"));
            assertEquals(R.id.curve_custom,((RadioGroup)a.findViewById(R.id.curve_presets)).getCheckedRadioButtonId());
        }
    }
    @Test public void iconSectionIsIndependentFromDeviceAndShapeSettingsPersist(){
        try(var controller=Robolectric.buildActivity(MainActivity.class).setup()){
            MainActivity a=controller.get();StudioNavigationView nav=a.findViewById(R.id.studio_navigation);nav.selectTab(StudioNavigationView.ICONS,false);
            assertEquals(View.VISIBLE,a.findViewById(R.id.page_icons).getVisibility());assertEquals(View.GONE,a.findViewById(R.id.page_setup).getVisibility());
            assertEquals(5,nav.getMenu().size());IconStyle.save(a,"circle",75);assertEquals("circle",IconStyle.shape(a));assertEquals(75,IconStyle.size(a));
        }
    }
    @Test public void eatosFamiliesPrioritizedWithoutPretendingPublisherVerification(){assertTrue(IconPackCatalog.eatosFamily("com.eatos.one3d"));assertTrue(IconPackCatalog.eatosFamily("com.dtaf.alonso.icon5"));assertFalse(IconPackCatalog.eatosFamily("evil.com.eatos.pack"));}
    @Test public void bezierProtocolRejectsBadCoordinatesAndRoundTrips(){
        String custom=BezierCurve.encode(.1f,.2f,.7f,.9f);assertTrue(BezierCurve.validCustom(custom));
        for(String bad:new String[]{"bezier:NaN,0,1,1","bezier:0,0,2,1","bezier:0,0,1","bezier:Infinity,0,1,1"})assertFalse(BezierCurve.validCustom(bad));
        assertEquals(0,BezierCurve.coordinate(0,.3f,.7f),0);assertEquals(1,BezierCurve.coordinate(1,.3f,.7f),0);
        assertNotNull(MotionCurves.create(custom));assertNotNull(MotionCurves.create("cubic_in"));assertNotNull(MotionCurves.create("cubic_out"));
    }
    @Test public void widerDurationBoundsAreFiniteAndZeroStillStaysZero(){
        assertEquals(.1f,AnimationSettings.sanitizeScale(.1f),0);assertEquals(10,AnimationSettings.sanitizeScale(10),0);assertEquals(.6f,AnimationSettings.sanitizeScale(.6f),0);
        assertEquals(1,AnimationSettings.sanitizeScale(Float.NaN),0);assertEquals(1,AnimationSettings.sanitizeScale(10.001f),0);
        assertEquals(0,new AnimationSettings(true,10).scaleDuration(0));assertEquals(3000,new AnimationSettings(true,10).scaleDuration(300));
    }
}
