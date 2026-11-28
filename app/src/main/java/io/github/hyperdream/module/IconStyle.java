package io.github.hyperdream.module;
import android.content.Context;
import android.graphics.*;
final class IconStyle {
    static final String[] SHAPES={"original","circle","rounded","squircle","diamond","hexagon"};
    static String shape(Context c){String s=c.getSharedPreferences("icon_style",0).getString("shape","original");for(String id:SHAPES)if(id.equals(s))return s;return "original";}
    static int size(Context c){return Math.max(50,Math.min(120,c.getSharedPreferences("icon_style",0).getInt("size",100)));}
    static void save(Context c,String shape,int size){c.getSharedPreferences("icon_style",0).edit().putString("shape",shape).putInt("size",Math.max(50,Math.min(120,size))).apply();}
    static Bitmap render(Bitmap original,String shape,int percent){
        int n=192;Bitmap result=Bitmap.createBitmap(n,n,Bitmap.Config.ARGB_8888);Canvas canvas=new Canvas(result);Path mask=new Path();RectF bounds=new RectF(0,0,n,n);
        if("circle".equals(shape))mask.addCircle(n/2f,n/2f,n/2f,Path.Direction.CW);
        else if("rounded".equals(shape))mask.addRoundRect(bounds,n*.23f,n*.23f,Path.Direction.CW);
        else if("squircle".equals(shape)){mask.moveTo(n/2f,0);mask.cubicTo(n,0,n,0,n,n/2f);mask.cubicTo(n,n,n,n,n/2f,n);mask.cubicTo(0,n,0,n,0,n/2f);mask.cubicTo(0,0,0,0,n/2f,0);mask.close();}
        else if("diamond".equals(shape)){mask.moveTo(n/2f,0);mask.lineTo(n,n/2f);mask.lineTo(n/2f,n);mask.lineTo(0,n/2f);mask.close();}
        else if("hexagon".equals(shape)){for(int i=0;i<6;i++){double angle=Math.PI/3*i;float x=n/2f+(float)Math.cos(angle)*n/2f,y=n/2f+(float)Math.sin(angle)*n/2f;if(i==0)mask.moveTo(x,y);else mask.lineTo(x,y);}mask.close();}
        else mask.addRect(bounds,Path.Direction.CW);
        canvas.clipPath(mask);float width=n*Math.max(50,Math.min(120,percent))/100f;float inset=(n-width)/2;
        Paint paint=new Paint(Paint.ANTI_ALIAS_FLAG|Paint.FILTER_BITMAP_FLAG);canvas.drawBitmap(original,null,new RectF(inset,inset,inset+width,inset+width),paint);return result;
    }
    private IconStyle(){}
}
