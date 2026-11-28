package io.github.hyperdream.module;
import static org.junit.Assert.*;
import android.content.Context;
import android.graphics.*;
import android.os.Looper;
import android.view.*;
import java.time.Duration;
import org.junit.*;
import org.junit.runner.RunWith;
import org.robolectric.*;
import org.robolectric.annotation.*;

@RunWith(RobolectricTestRunner.class)
@Config(sdk=35)
public final class GlassLensNavigationTest {
    private Context context;
    @Before public void setup(){context=RuntimeEnvironment.getApplication();context.getSharedPreferences("studio_theme",0).edit().clear().commit();context.getSharedPreferences("studio_appearance",0).edit().clear().commit();StudioThemes.select(context,StudioThemes.GLASS);}
    @After public void clear(){context.getSharedPreferences("studio_theme",0).edit().clear().commit();context.getSharedPreferences("studio_appearance",0).edit().clear().commit();}
    private static void layout(MainActivity a){View root=a.findViewById(R.id.screen_root);root.measure(View.MeasureSpec.makeMeasureSpec(400,View.MeasureSpec.EXACTLY),View.MeasureSpec.makeMeasureSpec(850,View.MeasureSpec.EXACTLY));root.layout(0,0,400,850);}
    private static void draw(View view){view.draw(new Canvas(Bitmap.createBitmap(view.getWidth(),view.getHeight(),Bitmap.Config.ARGB_8888)));}
    @Test public void dragSelectsTabButCancellationDoesNotCommit(){
        try(var controller=Robolectric.buildActivity(MainActivity.class).setup()){
            MainActivity a=controller.get();layout(a);StudioNavigationView nav=a.findViewById(R.id.studio_navigation);draw(nav);
            long now=android.os.SystemClock.uptimeMillis();float y=nav.getHeight()/2f;
            send(nav,now,MotionEvent.ACTION_DOWN,nav.getWidth()*.125f,y);send(nav,now+16,MotionEvent.ACTION_MOVE,nav.getWidth()*.875f,y);send(nav,now+32,MotionEvent.ACTION_CANCEL,nav.getWidth()*.875f,y);
            assertEquals(StudioNavigationView.HOME,nav.getSelectedTab());
            send(nav,now+40,MotionEvent.ACTION_DOWN,nav.getWidth()*.125f,y);send(nav,now+56,MotionEvent.ACTION_MOVE,nav.getWidth()*.875f,y);send(nav,now+72,MotionEvent.ACTION_UP,nav.getWidth()*.875f,y);
            assertEquals(StudioNavigationView.DEVICE,nav.getSelectedTab());draw(nav);
            Shadows.shadowOf(Looper.getMainLooper()).idleFor(Duration.ofMillis(500));draw(nav);
            assertEquals(View.VISIBLE,a.findViewById(R.id.page_setup).getVisibility());
        }
    }
    @Test @Config(sdk=31) public void api31ReducedMotionAndOpaqueFallbackStillNavigate(){
        context.getSharedPreferences("studio_appearance",0).edit().putBoolean("reduce_motion",true).commit();
        for(boolean opaque:new boolean[]{false,true}){
            StudioThemes.opaque(context,opaque);
            try(var controller=Robolectric.buildActivity(MainActivity.class).setup()){
                MainActivity a=controller.get();layout(a);StudioNavigationView nav=a.findViewById(R.id.studio_navigation);draw(nav);
                nav.selectTab(StudioNavigationView.ANIMATOR,false);draw(nav);assertEquals(StudioNavigationView.ANIMATOR,nav.getSelectedTab());
            }
        }
    }
    private static void send(View nav,long time,int action,float x,float y){MotionEvent event=MotionEvent.obtain(time,time,action,x,y,0);nav.dispatchTouchEvent(event);event.recycle();}
}
