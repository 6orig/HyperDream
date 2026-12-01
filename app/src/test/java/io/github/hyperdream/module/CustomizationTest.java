package io.github.hyperdream.module;

import static org.junit.Assert.*;
import android.content.*;
import android.util.Xml;
import android.widget.*;
import org.junit.*;
import org.junit.runner.RunWith;
import org.robolectric.*;
import org.robolectric.annotation.Config;
import org.xmlpull.v1.XmlPullParser;
import java.io.StringReader;
import java.util.*;

@RunWith(RobolectricTestRunner.class)
@Config(sdk=35)
public final class CustomizationTest {
    private Context context;
    @Before public void setup(){context=RuntimeEnvironment.getApplication();for(String name:new String[]{"studio_theme","studio_appearance","motion_profiles","animation_settings","icon_shortcuts"})context.getSharedPreferences(name,0).edit().clear().commit();}
    @After public void cleanup(){setup();}
    @Test public void profilesRoundTripWithoutEnablingNativeOrSilentlyLoading(){
        MotionProfiles profile=new MotionProfiles("My motion",new AnimationSettings(true,.75f,"smooth",true),new SpringSettings(true,.9f,.8f));
        try{MotionProfiles parsed=MotionProfiles.parse(profile.json());assertEquals(profile.name,parsed.name);assertEquals(.75f,parsed.animation.durationScale,0);assertTrue(parsed.spring.enabled);
            MotionProfiles.write(context,Arrays.asList(parsed));assertEquals(1,MotionProfiles.read(context).size());assertFalse(SettingsStore.read(context).enabled);
        }catch(Exception e){throw new AssertionError(e);}
    }
    @Test public void profileImportRejectsWrongTypesRangesUnknownSchemaAndOversize(){
        String good=MotionProfiles.builtins().get(1).json();
        for(String bad:new String[]{good.replace("\"schema\":1","\"schema\":2"),good.replace("0.75","99"),good.replace("\"enabled\":true","\"enabled\":\"true\"")," ".repeat(4097),"{}"}){
            try{MotionProfiles.parse(bad);fail("Accepted invalid profile "+bad.substring(0,Math.min(70,bad.length())));}catch(Exception expected){}
        }
    }
    @Test public void profilesRejectOffStepSpringValuesAndEnforceLibraryLimit() throws Exception {
        org.json.JSONObject profile=new org.json.JSONObject(MotionProfiles.builtins().get(0).json());profile.put("response",.511);
        try{MotionProfiles.parse(profile.toString());fail("Off-step slider value admitted");}catch(org.json.JSONException expected){}
        List<MotionProfiles> tooMany=new ArrayList<>();for(int i=0;i<21;i++)tooMany.add(MotionProfiles.builtins().get(0));
        try{MotionProfiles.write(context,tooMany);fail("Library overflow admitted");}catch(IllegalArgumentException expected){}
        assertTrue(MotionProfiles.read(context).isEmpty());
    }
    @Test public void iconPackMappingLimitStopsUnboundedParsers() throws Exception {
        StringBuilder xml=new StringBuilder("<resources>");for(int i=0;i<30001;i++)xml.append("<item component='ComponentInfo{p"+i+"/.Main}' drawable='icon'/>");xml.append("</resources>");
        XmlPullParser parser=Xml.newPullParser();parser.setInput(new StringReader(xml.toString()));
        try{IconPackCatalog.parse(parser);fail("Unbounded mapping admitted");}catch(java.io.IOException expected){}
    }
    @Test public void iconPackParserOnlyAdmitsExactStaticSafeMappings() throws Exception {
        XmlPullParser parser=Xml.newPullParser();parser.setInput(new StringReader("<resources><item component='ComponentInfo{com.example/.Main}' drawable='main_icon'/><item component='ComponentInfo{com.example/com.example.Main}' drawable='ignored_duplicate'/><item component='bad' drawable='bad'/><item component='ComponentInfo{com.other/.Main}' drawable='../unsafe'/><calendar prefix='dynamic'/></resources>"));
        Map<String,String> result=IconPackCatalog.parse(parser);assertEquals(1,result.size());assertEquals("main_icon",result.get("com.example/com.example.Main"));
        assertNull(IconPackCatalog.normalize("intent:#Intent;end"));assertNull(IconPackCatalog.normalize(null));
        assertEquals("pack:com.example/com.example.Main",IconPackCatalog.shortcutId(new ComponentName("com.example","com.example.Main")));
    }
    @Test public void manifestUsesNarrowVisibilityAndNoBroadPackageOrShortcutPermissions(){
        assertEquals(android.content.pm.PackageManager.PERMISSION_DENIED,context.checkSelfPermission("android.permission.QUERY_ALL_PACKAGES"));
        assertEquals(android.content.pm.PackageManager.PERMISSION_DENIED,context.checkSelfPermission("com.android.launcher.permission.INSTALL_SHORTCUT"));
    }
    @Test public void appleThemeChangesStructureControlGeometryAndSegmentedLayout(){
        StudioThemes.select(context,StudioThemes.GLASS);
        try(var controller=Robolectric.buildActivity(MainActivity.class).setup()){
            MainActivity a=controller.get();assertEquals(android.view.View.GONE,a.findViewById(R.id.studio_logo).getVisibility());
            assertEquals(LinearLayout.HORIZONTAL,((RadioGroup)a.findViewById(R.id.duration_presets)).getOrientation());
            assertEquals("0.5×",((RadioButton)a.findViewById(R.id.duration_fast)).getText().toString());
            assertFalse(((StudioNavigationView)a.findViewById(R.id.studio_navigation)).isItemActiveIndicatorEnabled());
            assertEquals(0,((com.google.android.material.card.MaterialCardView)a.findViewById(R.id.page_setup)).getCardBackgroundColor().getDefaultColor());
        }
    }
    @Test public void colorosUsesGroupedCardsAndDifferentButtonGeometry(){
        StudioThemes.select(context,StudioThemes.COLOROS);
        try(var controller=Robolectric.buildActivity(MainActivity.class).setup()){
            MainActivity a=controller.get();float density=a.getResources().getDisplayMetrics().density;
            assertEquals(Math.round(28*density),((com.google.android.material.button.MaterialButton)a.findViewById(R.id.choose_theme)).getCornerRadius());
            assertEquals(LinearLayout.VERTICAL,((RadioGroup)a.findViewById(R.id.duration_presets)).getOrientation());
            assertEquals(android.view.View.VISIBLE,a.findViewById(R.id.studio_logo).getVisibility());
        }
    }
    @Test public void reducedInterfaceMotionIsStoredAndRespected(){
        context.getSharedPreferences("studio_appearance",0).edit().putBoolean("reduce_motion",true).putInt("size",999).putInt("density",-9).commit();
        assertFalse(StudioAppearance.motion(context));assertEquals(2,StudioAppearance.size(context));assertEquals(0,StudioAppearance.density(context));
    }
    @Test public void untrustedShortcutIdCannotLaunchAnActivity(){
        try(var controller=Robolectric.buildActivity(IconLaunchActivity.class,new Intent(context,IconLaunchActivity.class).putExtra("shortcut_id","intent:malicious")).create()){
            assertTrue(controller.get().isFinishing());assertNull(org.robolectric.Shadows.shadowOf(controller.get()).getNextStartedActivity());
        }
    }
}
