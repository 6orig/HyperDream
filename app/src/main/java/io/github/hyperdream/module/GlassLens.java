package io.github.hyperdream.module;

import android.graphics.*;
import androidx.core.graphics.ColorUtils;

/** Live bar texture lens with convex magnification, edge reflection and inner shade. */
final class GlassLens {
    private final Paint paint=new Paint(Paint.ANTI_ALIAS_FLAG|Paint.FILTER_BITMAP_FLAG);
    private final Path clip=new Path();
    private final RectF lens=new RectF(),rim=new RectF();
    private final float[] vertices=new float[GlassLensMesh.FLOAT_COUNT];
    void draw(Canvas canvas,Bitmap scene,float center,float stretch,float press,float density,int surface,int accent){
        float h=scene.getHeight(),w=scene.getWidth();
        float ry=h*(.43f+.025f*press),rx=ry*(1.04f+Math.min(.24f,Math.max(0,stretch)));
        center=GlassLensMesh.clampCenter(center,w,rx);
        float cy=h/2;
        lens.set(center-rx,cy-ry,center+rx,cy+ry);
        // Detached lower rim/shade makes the lens read as a raised optical object, not a flat pill.
        paint.setShader(new RadialGradient(center,cy+ry*.36f,rx*1.08f,new int[]{0x00000000,0x00000000,0x33000000},new float[]{0,.76f,1},Shader.TileMode.CLAMP));
        paint.setStyle(Paint.Style.FILL);canvas.drawOval(lens,paint);paint.setShader(null);
        clip.reset();clip.addOval(lens,Path.Direction.CW);int save=canvas.save();canvas.clipPath(clip);
        GlassLensMesh.fill(vertices,w,h,center,cy,rx,ry,.29f+.04f*press);
        canvas.drawBitmapMesh(scene,GlassLensMesh.COLUMNS,GlassLensMesh.ROWS,vertices,0,null,0,paint);
        // A low-opacity body tint keeps underlying words/icons legible through the lens.
        paint.setColor(ColorUtils.setAlphaComponent(accent,9));canvas.drawOval(lens,paint);
        paint.setShader(new RadialGradient(center-rx*.12f,cy-ry*.16f,rx*1.2f,
                new int[]{0x00ffffff,0x00ffffff,0x17000000,ColorUtils.setAlphaComponent(surface,100)},new float[]{0,.62f,.87f,1},Shader.TileMode.CLAMP));
        canvas.drawOval(lens,paint);
        // Soft reflection across the shoulder, not a solid white filled circle.
        paint.setShader(new LinearGradient(lens.left,lens.top,lens.right,lens.bottom,
                new int[]{0x48ffffff,0x03ffffff,0x00000000,0x18ffffff},new float[]{0,.24f,.65f,1},Shader.TileMode.CLAMP));
        canvas.drawOval(lens,paint);paint.setShader(null);canvas.restoreToCount(save);
        rim.set(lens);rim.inset(density*.65f,density*.65f);
        paint.setStyle(Paint.Style.STROKE);paint.setStrokeWidth(density*1.15f);
        paint.setShader(new SweepGradient(center,cy,new int[]{0x12ffffff,0x72d8edff,0x17ffffff,0x9affffff,0x12ffffff},new float[]{0,.20f,.45f,.68f,1}));
        canvas.drawOval(rim,paint);paint.setShader(null);
        rim.inset(density*1.7f,density*1.7f);paint.setStrokeWidth(density*.8f);paint.setColor(0x23ffffff);canvas.drawArc(rim,205,90,false,paint);
        paint.setStyle(Paint.Style.FILL);paint.setColor(Color.WHITE);
    }
}
