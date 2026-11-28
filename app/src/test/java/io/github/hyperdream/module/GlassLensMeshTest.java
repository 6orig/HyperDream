package io.github.hyperdream.module;
import static org.junit.Assert.*;
import org.junit.Test;
public final class GlassLensMeshTest {
    @Test public void convexMeshEnlargesCenterAndLeavesOutsideUntouched(){
        float[] mesh=new float[GlassLensMesh.FLOAT_COUNT];
        GlassLensMesh.fill(mesh,384,96,192,48,48,42,.32f);
        int center=(12*(GlassLensMesh.COLUMNS+1)+48)*2;
        assertEquals(192,mesh[center],.001f);assertEquals(48,mesh[center+1],.001f);
        int near=(12*(GlassLensMesh.COLUMNS+1)+51)*2;
        assertTrue(mesh[near]>204); // source at 204 expands further from the center
        assertEquals(0,mesh[0],.001f);assertEquals(0,mesh[1],.001f);
        assertEquals(384,mesh[mesh.length-2],.001f);assertEquals(96,mesh[mesh.length-1],.001f);
        for(float f:mesh)assertTrue(Float.isFinite(f));
    }
    @Test public void strongerConvexWarpNeverFoldsHorizontally(){
        float[] mesh=new float[GlassLensMesh.FLOAT_COUNT];
        for(float cx:new float[]{43,192,341}){
            GlassLensMesh.fill(mesh,384,96,cx,48,46,42,99);
            for(int y=0;y<=GlassLensMesh.ROWS;y++)for(int x=1;x<=GlassLensMesh.COLUMNS;x++){
                int i=(y*(GlassLensMesh.COLUMNS+1)+x)*2;assertTrue(mesh[i]>mesh[i-2]);
            }
        }
    }
    @Test public void centerStaysInsideNarrowAndWideBars(){
        assertEquals(46,GlassLensMesh.clampCenter(-100,384,44),0);
        assertEquals(338,GlassLensMesh.clampCenter(1000,384,44),0);
        assertEquals(20,GlassLensMesh.clampCenter(1000,40,44),0);
    }
    @Test(expected=IllegalArgumentException.class)public void rejectNonFiniteGeometry(){GlassLensMesh.fill(new float[GlassLensMesh.FLOAT_COUNT],384,96,Float.NaN,48,48,42,.3f);}
}
