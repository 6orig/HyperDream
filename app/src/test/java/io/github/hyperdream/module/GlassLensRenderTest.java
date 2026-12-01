package io.github.hyperdream.module;
import static org.junit.Assert.*;
import android.graphics.*;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.*;
@RunWith(RobolectricTestRunner.class)
@Config(sdk=35)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
public final class GlassLensRenderTest {
    @Test public void lensActuallyRefractsTextureAndNeverPaintsOutsideItsBounds(){
        Bitmap scene=Bitmap.createBitmap(384,96,Bitmap.Config.ARGB_8888);Canvas content=new Canvas(scene);content.drawColor(0xff202630);
        Paint paint=new Paint();paint.setColor(Color.WHITE);for(int x=0;x<384;x+=8)content.drawRect(x,0,x+2,96,paint);
        Bitmap output=scene.copy(Bitmap.Config.ARGB_8888,true);Canvas canvas=new Canvas(output);
        new GlassLens().draw(canvas,scene,192,0,0,1,0xff202630,0xff007aff);
        assertEquals(scene.getPixel(20,48),output.getPixel(20,48));
        assertEquals(scene.getPixel(192,0),output.getPixel(192,0));
        assertTrue("A dark source stripe becomes bright where convex lensing moves a white stripe",
                Color.red(output.getPixel(220,48)) > Color.red(scene.getPixel(220,48)) + 100);
        int changed=0;for(int y=20;y<76;y++)for(int x=160;x<224;x++)if(scene.getPixel(x,y)!=output.getPixel(x,y))changed++;
        assertTrue("Live texture should be warped, not a transparent/no-op overlay",changed>300);
        // Rendering identical source/state twice must be deterministic: no accumulated ghost frame.
        Bitmap again=scene.copy(Bitmap.Config.ARGB_8888,true);new GlassLens().draw(new Canvas(again),scene,192,0,0,1,0xff202630,0xff007aff);
        assertTrue(output.sameAs(again));
    }
}
