package io.github.hyperdream.module;
import java.util.Locale;
/** Bounded cubic Bezier protocol, shared by the graph, stored profiles and Java adapter. */
final class BezierCurve {
    static float clamp(float value){return Math.max(0,Math.min(1,value));}
    static boolean validCustom(String value){return decode(value)!=null;}
    static float[] decode(String value){
        if(value==null||value.length()>80||!value.startsWith("bezier:"))return null;
        String[] parts=value.substring(7).split(",",-1);if(parts.length!=4)return null;
        float[] result=new float[4];
        try{for(int i=0;i<4;i++){result[i]=Float.parseFloat(parts[i]);if(!Float.isFinite(result[i])||result[i]<0||result[i]>1)return null;}}catch(NumberFormatException bad){return null;}
        return result;
    }
    static String encode(float x1,float y1,float x2,float y2){return String.format(Locale.ROOT,"bezier:%.3f,%.3f,%.3f,%.3f",clamp(x1),clamp(y1),clamp(x2),clamp(y2));}
    static float[] points(String value){
        float[] custom=decode(value);if(custom!=null)return custom;
        if("cubic_in".equals(value))return new float[]{.32f,0,.67f,0};
        if("cubic_out".equals(value))return new float[]{.33f,1,.68f,1};
        if("cubic_in_out".equals(value))return new float[]{.65f,0,.35f,1};
        if("smooth".equals(value))return new float[]{.4f,0,.2f,1};
        if("emphasized".equals(value)||"system".equals(value))return new float[]{.16f,1,.3f,1};
        return new float[]{0,0,1,1};
    }
    static float coordinate(float t,float a,float b){float u=1-t;return 3*u*u*t*a+3*u*t*t*b+t*t*t;}
    private BezierCurve(){}
}
