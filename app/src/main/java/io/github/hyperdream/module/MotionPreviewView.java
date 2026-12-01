package io.github.hyperdream.module;

import android.animation.*;
import android.content.Context;
import android.graphics.*;
import android.graphics.drawable.Drawable;
import android.util.AttributeSet;
import android.view.View;
import android.view.animation.PathInterpolator;
import com.google.android.material.color.MaterialColors;
import androidx.core.graphics.ColorUtils;

/** Local portrait-phone simulation, never a recording or proof of an injected launcher effect. */
public final class MotionPreviewView extends View {
    private final Paint paint=new Paint(Paint.ANTI_ALIAS_FLAG|Paint.FILTER_BITMAP_FLAG);
    private final RectF phone=new RectF(),screen=new RectF(),window=new RectF();
    private final Path clip=new Path();
    private final Bitmap[] icons=new Bitmap[4];
    private AnimatorSet playback;private float progress;
    public MotionPreviewView(Context context,AttributeSet attrs){
        super(context,attrs);
        int[] resources={R.mipmap.ic_launcher,android.R.drawable.ic_menu_camera,android.R.drawable.ic_menu_gallery,android.R.drawable.ic_menu_agenda};
        for(int i=0;i<4;i++){Drawable icon=context.getDrawable(resources[i]);icons[i]=Bitmap.createBitmap(96,96,Bitmap.Config.ARGB_8888);icon.setBounds(0,0,96,96);icon.draw(new Canvas(icons[i]));}
    }
    public void play(float durationScale,String curve,boolean scaleDelays){
        stop();if(!ValueAnimator.areAnimatorsEnabled()){progress=1;invalidate();announceForAccessibility(getContext().getString(R.string.preview_reduced_motion));return;}
        AnimationSettings settings=new AnimationSettings(true,durationScale,curve,scaleDelays);TimeInterpolator easing=MotionCurves.create(settings.curve);
        ValueAnimator opening=ValueAnimator.ofFloat(0,1);opening.setDuration(settings.scaleDuration(480));opening.setInterpolator(easing!=null?easing:new PathInterpolator(.16f,1,.3f,1));opening.addUpdateListener(a->{progress=(float)a.getAnimatedValue();invalidate();});
        ValueAnimator closing=ValueAnimator.ofFloat(1,0);closing.setDuration(settings.scaleDuration(360));closing.setStartDelay(settings.scaleStartDelay(600));closing.setInterpolator(easing!=null?easing:new PathInterpolator(.4f,0,.8f,1));closing.addUpdateListener(a->{progress=(float)a.getAnimatedValue();invalidate();});
        playback=new AnimatorSet();playback.playSequentially(opening,closing);playback.start();
    }
    public void stop(){if(playback!=null){playback.cancel();playback=null;}progress=0;invalidate();}
    @Override protected void onDetachedFromWindow(){stop();super.onDetachedFromWindow();}
    @Override protected void onDraw(Canvas canvas){
        super.onDraw(canvas);if(getWidth()==0||getHeight()==0)return;
        float h=Math.min(getHeight()-12,getWidth()*1.9f),w=h*.47f,left=(getWidth()-w)/2,top=(getHeight()-h)/2;
        phone.set(left,top,left+w,top+h);screen.set(phone);screen.inset(w*.025f,w*.025f);
        paint.setColor(0xff101115);canvas.drawRoundRect(phone,w*.12f,w*.12f,paint);
        int save=canvas.save();clip.reset();clip.addRoundRect(screen,w*.10f,w*.10f,Path.Direction.CW);canvas.clipPath(clip);
        int primary=MaterialColors.getColor(this,com.google.android.material.R.attr.colorPrimary);
        paint.setShader(new LinearGradient(left,top,left+w,top+h,new int[]{0xff153953,primary,0xff151626},null,Shader.TileMode.CLAMP));canvas.drawRect(screen,paint);paint.setShader(null);
        paint.setColor(Color.WHITE);paint.setTextAlign(Paint.Align.LEFT);paint.setTextSize(w*.055f);canvas.drawText("9:41",screen.left+w*.07f,screen.top+h*.055f,paint);
        paint.setTextSize(w*.16f);canvas.drawText("9:41",screen.left+w*.09f,screen.top+h*.22f,paint);paint.setTextSize(w*.045f);canvas.drawText("Make it yours",screen.left+w*.10f,screen.top+h*.27f,paint);
        float s=w*.135f;float iconX=screen.left+w*.08f,iconY=screen.bottom-h*.17f;
        float homeScale=1-progress*.06f;int home=canvas.save();canvas.scale(homeScale,homeScale,screen.centerX(),screen.centerY());
        for(int row=0;row<2;row++)for(int col=0;col<4;col++){
            float x=screen.left+w*(.08f+col*.225f),y=screen.top+h*(.36f+row*.13f);
            paint.setAlpha(Math.round(255*(1-progress*.8f)));canvas.drawBitmap(icons[(row+col)%4],null,new RectF(x,y,x+s,y+s),paint);
        }
        paint.setAlpha(255);paint.setColor(0x44ffffff);canvas.drawRoundRect(screen.left+w*.04f,iconY-w*.04f,screen.right-w*.04f,iconY+s+w*.04f,w*.10f,w*.10f,paint);
        for(int col=0;col<4;col++){float x=iconX+col*w*.225f;if(col!=0||progress==0)canvas.drawBitmap(icons[col],null,new RectF(x,iconY,x+s,iconY+s),paint);}canvas.restoreToCount(home);
        if(progress>0){
            float p=progress;window.set(mix(iconX,screen.left,p),mix(iconY,screen.top,p),mix(iconX+s,screen.right,p),mix(iconY+s,screen.bottom,p));
            int app=canvas.save();clip.reset();clip.addRoundRect(window,mix(w*.035f,w*.10f,p),mix(w*.035f,w*.10f,p),Path.Direction.CW);canvas.clipPath(clip);
            paint.setColor(MaterialColors.getColor(this,com.google.android.material.R.attr.colorSurface));canvas.drawRect(window,paint);
            paint.setAlpha(Math.round(255*(1-p)));canvas.drawBitmap(icons[0],null,window,paint);paint.setAlpha(255);
            if(p>.35f){paint.setAlpha(Math.round(255*(p-.35f)/.65f));float pad=w*.08f;
                canvas.drawBitmap(icons[0],null,new RectF(window.left+pad,window.top+h*.10f,window.left+pad+w*.15f,window.top+h*.10f+w*.15f),paint);
                paint.setColor(MaterialColors.getColor(this,com.google.android.material.R.attr.colorOnSurface));paint.setTextSize(w*.08f);canvas.drawText("HyperDream",window.left+pad,window.top+h*.25f,paint);
                for(int row=0;row<3;row++){paint.setColor(ColorUtils.setAlphaComponent(primary,70));float y=window.top+h*(.31f+row*.15f);canvas.drawRoundRect(window.left+pad,y,window.right-pad,y+h*.11f,w*.035f,w*.035f,paint);}
                paint.setAlpha(255);
            }
            canvas.restoreToCount(app);
        }
        paint.setColor(0xff101115);canvas.drawRoundRect(screen.centerX()-w*.12f,screen.top+h*.018f,screen.centerX()+w*.12f,screen.top+h*.045f,w*.03f,w*.03f,paint);
        paint.setColor(0xffdddddd);canvas.drawRoundRect(screen.centerX()-w*.16f,screen.bottom-h*.025f,screen.centerX()+w*.16f,screen.bottom-h*.018f,w*.02f,w*.02f,paint);
        canvas.restoreToCount(save);
    }
    private static float mix(float a,float b,float t){return a+(b-a)*t;}
}
