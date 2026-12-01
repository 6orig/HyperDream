package io.github.hyperdream.module;

/** Bounded convex texture warp, independently implemented. No previous-frame sampling. */
final class GlassLensMesh {
    static final int COLUMNS=96, ROWS=24;
    static final int FLOAT_COUNT=(COLUMNS+1)*(ROWS+1)*2;
    static void fill(float[] vertices,float width,float height,float cx,float cy,float rx,float ry,float strength){
        if(vertices.length!=FLOAT_COUNT || width<=0 || height<=0 || rx<=0 || ry<=0
                || !Float.isFinite(width+height+cx+cy+rx+ry+strength))throw new IllegalArgumentException("Invalid mesh geometry");
        strength=Math.max(0,Math.min(.34f,strength));
        int i=0;
        for(int y=0;y<=ROWS;y++)for(int x=0;x<=COLUMNS;x++){
            float px=width*x/COLUMNS,py=height*y/ROWS;
            float dx=px-cx,dy=py-cy;
            float r2=dx*dx/(rx*rx)+dy*dy/(ry*ry);
            // Expanding source vertices enlarges the actual live icon/label texture at the center.
            // Falloff and its derivative are zero at the rim, avoiding a discontinuous seam/fold.
            float edge=Math.max(0,1-r2);
            float magnify=1+strength*edge*edge;
            vertices[i++]=cx+dx*magnify;vertices[i++]=cy+dy*magnify;
        }
    }
    static float clampCenter(float x,float width,float radius){
        float inset=Math.min(width/2,Math.max(0,radius+2));
        return Math.max(inset,Math.min(width-inset,x));
    }
    private GlassLensMesh(){}
}
