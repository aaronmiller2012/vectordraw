package com.vectordraw.app;

import android.graphics.*;
import com.vectordraw.core.Document.Contour;
import com.vectordraw.core.Geometry.*;
import java.util.Locale;

/** A screen-space, noninteractive detail view of the selected contour, not a raster screenshot. Drawn offset from the touch so the edited point stays visible. */
final class NodeLoupe {
    private final Paint paint=new Paint(Paint.ANTI_ALIAS_FLAG);
    private static final int INK=0xff347d91;
    void draw(Canvas c, Contour contour, V offset, V focus, float screenX, float screenY,
              double scale, double angle, float density, int width, int height) {
        float size=Math.min(132*density,Math.min(width,height)*.40f), pad=8*density;
        if(size<52*density)return;
        // Offset loupe: centred above the edited point and clear of the finger or pen tip; flips below near the top edge.
        float clear=56*density;
        float left=Math.max(pad,Math.min(width-size-pad,screenX-size/2));
        float top=screenY-clear-size;
        if(top<pad)top=Math.min(height-size-pad,screenY+clear);
        float cx=left+size/2,cy=top+size/2;
        paint.setStyle(Paint.Style.FILL);paint.setColor(0xfffafafa);c.drawRoundRect(left,top,left+size,top+size,8*density,8*density,paint);
        int saved=c.save();c.clipRect(left+2*density,top+2*density,left+size-2*density,top+size-2*density);
        c.rotate((float)angle,cx,cy); double z=scale*2.5;
        Path path=new Path(); V a=contour.curves.get(0).a;
        path.moveTo(map(a.x+offset.x,focus.x,cx,z),map(a.y+offset.y,focus.y,cy,z));
        for(Cubic b:contour.curves)path.cubicTo(map(b.b.x+offset.x,focus.x,cx,z),map(b.b.y+offset.y,focus.y,cy,z),map(b.c.x+offset.x,focus.x,cx,z),map(b.c.y+offset.y,focus.y,cy,z),map(b.d.x+offset.x,focus.x,cx,z),map(b.d.y+offset.y,focus.y,cy,z));
        if(contour.closed)path.close();
        paint.setStyle(Paint.Style.STROKE);paint.setStrokeWidth(1.5f*density);paint.setColor(INK);c.drawPath(path,paint);
        paint.setColor(0xff8faeb5);paint.setStrokeWidth(density);
        for(Cubic b:contour.curves){line(c,b.a,b.b,offset,focus,cx,cy,z);line(c,b.d,b.c,offset,focus,cx,cy,z);}
        c.restoreToCount(saved);
        paint.setStyle(Paint.Style.STROKE);paint.setColor(INK);paint.setStrokeWidth(density);c.drawRoundRect(left,top,left+size,top+size,8*density,8*density,paint);
        c.drawLine(cx-7*density,cy,cx+7*density,cy,paint);c.drawLine(cx,cy-7*density,cx,cy+7*density,paint);
        paint.setStyle(Paint.Style.FILL);paint.setColor(0xeeffffff);c.drawRect(left+2*density,top+size-22*density,left+size-2*density,top+size-2*density,paint);
        paint.setColor(0xff222222);paint.setTextSize(9*density);paint.setTextAlign(Paint.Align.CENTER);
        c.drawText(String.format(Locale.US,"%.3f, %.3f mm",focus.x,focus.y),cx,top+size-8*density,paint);
        paint.setTextAlign(Paint.Align.LEFT);
    }
    private static float map(double v,double focus,float center,double z){return (float)((v-focus)*z+center);}
    private void line(Canvas c,V a,V b,V o,V f,float x,float y,double z){c.drawLine(map(a.x+o.x,f.x,x,z),map(a.y+o.y,f.y,y,z),map(b.x+o.x,f.x,x,z),map(b.y+o.y,f.y,y,z),paint);}
}
