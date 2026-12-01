package io.github.hyperdream.module;
import android.content.Context;
import android.graphics.*;
import android.util.AttributeSet;
import android.view.*;
import android.os.Bundle;
import android.view.accessibility.AccessibilityNodeInfo;
import com.google.android.material.color.MaterialColors;
/** Two draggable control points. Keyboard and accessibility actions are also supported. */
public final class CurveEditorView extends View {
    interface Listener{void changed(String curve);}
    private Listener listener;
    private final Paint paint=new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Path path=new Path();
    private float[] points=BezierCurve.points("emphasized");
    private final RectF plot=new RectF();
    private int active;
    private boolean dragging;
    public CurveEditorView(Context context,AttributeSet attrs){super(context,attrs);setFocusable(true);setClickable(true);describe();}
    void setListener(Listener listener){this.listener=listener;}
    void setCurve(String curve){points=BezierCurve.points(curve);describe();invalidate();}
    String curve(){return BezierCurve.encode(points[0],points[1],points[2],points[3]);}
    private void describe(){setContentDescription(getContext().getString(R.string.curve_graph_access,active+1,points[0],points[1],points[2],points[3]));}
    @Override protected void onDraw(Canvas c){
        super.onDraw(c);float d=getResources().getDisplayMetrics().density;plot.set(32*d,24*d,getWidth()-28*d,getHeight()-32*d);
        int primary=MaterialColors.getColor(this,com.google.android.material.R.attr.colorPrimary),text=MaterialColors.getColor(this,com.google.android.material.R.attr.colorOnSurface);
        paint.setStyle(Paint.Style.STROKE);paint.setStrokeWidth(d);paint.setColor(MaterialColors.getColor(this,com.google.android.material.R.attr.colorOutlineVariant));
        for(int i=0;i<=4;i++){float f=i/4f;c.drawLine(x(f),plot.top,x(f),plot.bottom,paint);c.drawLine(plot.left,y(f),plot.right,y(f),paint);}
        paint.setColor(text);paint.setAlpha(110);c.drawLine(x(0),y(0),x(points[0]),y(points[1]),paint);c.drawLine(x(1),y(1),x(points[2]),y(points[3]),paint);paint.setAlpha(255);
        paint.setColor(primary);paint.setStrokeWidth(3*d);path.reset();path.moveTo(x(0),y(0));path.cubicTo(x(points[0]),y(points[1]),x(points[2]),y(points[3]),x(1),y(1));c.drawPath(path,paint);
        paint.setStyle(Paint.Style.FILL);
        for(int i=0;i<2;i++){paint.setColor(primary);c.drawCircle(x(points[i*2]),y(points[i*2+1]),(i==active?11:9)*d,paint);paint.setColor(Color.WHITE);paint.setTextSize(11*d);paint.setTextAlign(Paint.Align.CENTER);c.drawText(""+(i+1),x(points[i*2]),y(points[i*2+1])+4*d,paint);}
        paint.setColor(text);paint.setTextSize(11*d);paint.setTextAlign(Paint.Align.LEFT);c.drawText("0",plot.left,plot.bottom+20*d,paint);paint.setTextAlign(Paint.Align.RIGHT);c.drawText(getContext().getString(R.string.curve_time),plot.right,plot.bottom+20*d,paint);
    }
    private float x(float v){return plot.left+plot.width()*v;}private float y(float v){return plot.bottom-plot.height()*v;}
    @Override public boolean onTouchEvent(MotionEvent e){
        if(plot.width()<=0)return false;
        if(e.getActionMasked()==MotionEvent.ACTION_DOWN){float best=Float.MAX_VALUE;for(int i=0;i<2;i++){float distance=(float)Math.hypot(e.getX()-x(points[i*2]),e.getY()-y(points[i*2+1]));if(distance<best){best=distance;active=i;}}if(best>40*getResources().getDisplayMetrics().density)return false;dragging=true;getParent().requestDisallowInterceptTouchEvent(true);describe();invalidate();return true;}
        if(e.getActionMasked()==MotionEvent.ACTION_MOVE&&dragging){points[active*2]=BezierCurve.clamp((e.getX()-plot.left)/plot.width());points[active*2+1]=BezierCurve.clamp((plot.bottom-e.getY())/plot.height());changed();return true;}
        if(e.getActionMasked()==MotionEvent.ACTION_UP||e.getActionMasked()==MotionEvent.ACTION_CANCEL){if(!dragging)return false;dragging=false;getParent().requestDisallowInterceptTouchEvent(false);if(e.getActionMasked()==MotionEvent.ACTION_UP)performClick();return true;}return dragging;
    }
    private void changed(){describe();invalidate();if(listener!=null)listener.changed(curve());}
    @Override public boolean performClick(){super.performClick();return true;}
    @Override public boolean onKeyDown(int code,KeyEvent event){
        if(code==KeyEvent.KEYCODE_SPACE||code==KeyEvent.KEYCODE_ENTER){active=1-active;describe();invalidate();return true;}
        float dx=code==KeyEvent.KEYCODE_DPAD_RIGHT?.02f:code==KeyEvent.KEYCODE_DPAD_LEFT?-.02f:0;
        float dy=code==KeyEvent.KEYCODE_DPAD_UP?.02f:code==KeyEvent.KEYCODE_DPAD_DOWN?-.02f:0;
        if(dx!=0||dy!=0){points[active*2]=BezierCurve.clamp(points[active*2]+dx);points[active*2+1]=BezierCurve.clamp(points[active*2+1]+dy);changed();return true;}return super.onKeyDown(code,event);
    }
    @Override public void onInitializeAccessibilityNodeInfo(AccessibilityNodeInfo info){super.onInitializeAccessibilityNodeInfo(info);info.addAction(AccessibilityNodeInfo.AccessibilityAction.ACTION_SCROLL_FORWARD);info.addAction(AccessibilityNodeInfo.AccessibilityAction.ACTION_SCROLL_BACKWARD);info.addAction(AccessibilityNodeInfo.AccessibilityAction.ACTION_CLICK);}
    @Override public boolean performAccessibilityAction(int action,Bundle args){if(action==AccessibilityNodeInfo.ACTION_CLICK){active=1-active;describe();invalidate();return true;}if(action==AccessibilityNodeInfo.ACTION_SCROLL_FORWARD||action==AccessibilityNodeInfo.ACTION_SCROLL_BACKWARD){points[active*2+1]=BezierCurve.clamp(points[active*2+1]+(action==AccessibilityNodeInfo.ACTION_SCROLL_FORWARD?.05f:-.05f));changed();return true;}return super.performAccessibilityAction(action,args);}
}
