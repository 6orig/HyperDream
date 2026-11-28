package io.github.hyperdream.module;
import android.content.Context;
import android.util.AttributeSet;
import android.graphics.*;
import com.google.android.material.slider.Slider;
import com.google.android.material.color.MaterialColors;
/** Standard accessible Slider interaction with a live optical thumb, not a fake preview control. */
public final class GlassDurationSlider extends Slider {
    private final GlassLens lens=new GlassLens();
    private final Paint paint=new Paint(Paint.ANTI_ALIAS_FLAG|Paint.FILTER_BITMAP_FLAG);
    private Bitmap scene;private Canvas buffer;
    public GlassDurationSlider(Context c,AttributeSet a){super(c,a);setTickVisible(false);setTrackHeight(Math.round(12*getResources().getDisplayMetrics().density));}
    @Override protected void onDraw(Canvas canvas){
        if(StudioThemes.opaque(getContext())||getWidth()<=0||getHeight()<=0){super.onDraw(canvas);return;}
        if(scene==null||scene.getWidth()!=getWidth()||scene.getHeight()!=getHeight()){scene=Bitmap.createBitmap(getWidth(),getHeight(),Bitmap.Config.ARGB_8888);buffer=new Canvas(scene);}
        scene.eraseColor(Color.TRANSPARENT);super.onDraw(buffer);canvas.drawBitmap(scene,0,0,paint);
        float fraction=(getValue()-getValueFrom())/(getValueTo()-getValueFrom());if(getLayoutDirection()==LAYOUT_DIRECTION_RTL)fraction=1-fraction;
        float side=getTrackSidePadding();float center=side+(getWidth()-side*2)*fraction;
        lens.draw(canvas,scene,center,0,isPressed()?1:0,getResources().getDisplayMetrics().density,
            MaterialColors.getColor(this,com.google.android.material.R.attr.colorSurfaceContainer),MaterialColors.getColor(this,com.google.android.material.R.attr.colorPrimary));
    }
    @Override protected void onSizeChanged(int w,int h,int ow,int oh){super.onSizeChanged(w,h,ow,oh);scene=null;buffer=null;}
    @Override protected void onDetachedFromWindow(){scene=null;buffer=null;super.onDetachedFromWindow();}
}
