package io.github.hyperdream.module;
import android.content.Context;
import android.util.AttributeSet;
import android.view.View;
import android.graphics.*;
import android.graphics.drawable.Drawable;
public final class IconStylePreviewView extends View {
    private Bitmap original,styled;private final Paint paint=new Paint(Paint.ANTI_ALIAS_FLAG|Paint.FILTER_BITMAP_FLAG);
    public IconStylePreviewView(Context c,AttributeSet a){super(c,a);Drawable d=c.getDrawable(R.mipmap.ic_launcher);original=Bitmap.createBitmap(192,192,Bitmap.Config.ARGB_8888);d.setBounds(0,0,192,192);d.draw(new Canvas(original));refresh();}
    void refresh(){styled=IconStyle.render(original,IconStyle.shape(getContext()),IconStyle.size(getContext()));invalidate();}
    @Override protected void onDraw(Canvas c){super.onDraw(c);float side=Math.min(getWidth(),getHeight())*.8f;c.drawBitmap(styled,null,new RectF((getWidth()-side)/2,(getHeight()-side)/2,(getWidth()+side)/2,(getHeight()+side)/2),paint);}
}
