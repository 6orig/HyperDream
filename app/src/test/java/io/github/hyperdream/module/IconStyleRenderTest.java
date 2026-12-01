package io.github.hyperdream.module;
import static org.junit.Assert.*;
import android.graphics.*;import org.junit.*;import org.junit.runner.RunWith;import org.robolectric.RobolectricTestRunner;import org.robolectric.annotation.*;
@RunWith(RobolectricTestRunner.class) @Config(sdk=35) @GraphicsMode(GraphicsMode.Mode.NATIVE)
public final class IconStyleRenderTest {
    @Test public void masksAndSizingChangeActualShortcutPixels(){
        Bitmap source=Bitmap.createBitmap(192,192,Bitmap.Config.ARGB_8888);source.eraseColor(Color.RED);
        for(String shape:new String[]{"circle","rounded","squircle","diamond","hexagon"}){Bitmap output=IconStyle.render(source,shape,100);assertEquals(0,Color.alpha(output.getPixel(0,0)));assertEquals(Color.RED,output.getPixel(96,96));}
        Bitmap small=IconStyle.render(source,"original",50);assertEquals(0,Color.alpha(small.getPixel(30,96)));assertEquals(Color.RED,small.getPixel(96,96));assertEquals(Color.RED,source.getPixel(0,0));
    }
}
